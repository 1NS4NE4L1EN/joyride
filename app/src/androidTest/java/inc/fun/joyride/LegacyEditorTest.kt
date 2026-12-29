package inc.`fun`.joyride.skydive

import android.app.UiAutomation
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in for a clean Android emulator only. Does not require an account or screen capture. */
class LegacyEditorTest {
    @Test fun editsThroughAccessibility() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("legacyEditor") == "true")
        val driver = InstrumentationRegistry.getInstrumentation()
        val ui = driver.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        val fixture = driver.context.packageName
        val component = "$fixture/${LegacyEditorActivity::class.java.name}"
        fun shell(cmd: String) = ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(cmd))
            .bufferedReader().use { it.readText() }
        check(shell("getprop ro.kernel.qemu").trim() == "1") { "Run only on a test emulator" }
        val packageName = driver.targetContext.packageName
        check(packageName == "inc.fun.joyride.debug")
        val services = "enabled_accessibility_services"
        val initial = shell("settings get secure $services").trim()
        check(initial == "null" || initial.isEmpty()) { "Use a fresh emulator" }

        // On a fresh installation the package can be visible before Accessibility
        // has registered its service. Wait for that service, not a fixed delay.
        val manager = driver.targetContext.getSystemService(AccessibilityManager::class.java)!!
        fun awaitReady(step: String, ready: () -> Boolean) {
            val deadline = SystemClock.uptimeMillis() + 15_000
            while (!ready()) {
                if (SystemClock.uptimeMillis() >= deadline) fail("Timed out waiting for $step")
                SystemClock.sleep(50)
            }
        }
        awaitReady("the debug service to appear in Accessibility") {
            manager.installedAccessibilityServiceList.any {
                val service = it.resolveInfo.serviceInfo
                service.packageName == packageName && service.name == SkydiveWindows::class.java.name
            }
        }

        fun expect(text: String, start: Int, end: Int = start) {
            val until = SystemClock.uptimeMillis() + 5000
            var actual = "waiting for Joyride Controls (Dev)"
            do {
                var matches = false
                driver.runOnMainSync {
                    actual = "the fixture is not the active window"
                    val target = SkydiveWindows.instance?.target() ?: return@runOnMainSync
                    if (target.app != fixture) return@runOnMainSync
                    actual = "the fixture has no focused editor"
                    val editor = target.editor ?: return@runOnMainSync
                    val value = if (editor.isShowingHintText) "" else editor.text?.toString().orEmpty()
                    actual = "length ${value.length}, selection ${editor.textSelectionStart}..${editor.textSelectionEnd}"
                    matches = value == text && (editor.isShowingHintText && text.isEmpty() ||
                        editor.textSelectionStart == start && editor.textSelectionEnd == end)
                }
                if (matches) return
                SystemClock.sleep(50)
            } while (SystemClock.uptimeMillis() < until)
            fail("Expected '$text' with selection $start..$end, got $actual")
        }
        fun edit(text: String? = null, key: String? = null, replace: Boolean = false, accepted: Boolean = true) {
            driver.runOnMainSync {
                val service = checkNotNull(SkydiveWindows.instance)
                val target = checkNotNull(service.target())
                check(target.app == fixture && target.editor != null)
                val params = JSONObject().put("key", key).put("require_selection", replace)
                assertEquals(key ?: "type", accepted, SkydiveEditor.apply(service, target, params, text))
            }
        }
        try {
            // Instrumentation restarts the app. Bind only after that restart.
            shell("settings put secure $services $packageName/${SkydiveWindows::class.java.name}")
            awaitReady("Joyride Controls (Dev) to connect") {
                var connected = false
                driver.runOnMainSync { connected = SkydiveWindows.instance != null }
                connected
            }
            val launch = shell("am start -W -n $component")
            assertTrue(launch, launch.contains("Status: ok"))
            expect("", 0)
            edit("abc")
            expect("abc", 3)
            edit("unsafe", replace = true, accepted = false)
            expect("abc", 3)
            edit(key = "ctrl+a")
            expect("abc", 0, 3)
            edit("a😀b", replace = true)
            expect("a😀b", 4)
            // Android 13+ uses the regular IME. The remaining assertions cover API 31–32 only.
            if (Build.VERSION.SDK_INT >= 33) return
            edit(key = "shift+left")
            expect("a😀b", 3, 4)
            edit(key = "shift+left", accepted = false)
            expect("a😀b", 3, 4)
            edit("c")
            expect("a😀c", 4)
            edit(key = "backspace")
            expect("a😀", 3)
            edit(key = "left")
            expect("a😀", 1)
            edit(key = "delete")
            expect("a", 1)
            edit(key = "home")
            expect("a", 0)
            edit(key = "Z")
            expect("Za", 1)
            edit(key = "ctrl+a")
            expect("Za", 0, 2)
            edit(key = "backspace", replace = true)
            expect("", 0)
            edit("again")
            expect("again", 5)
            edit(key = "tab")
            expect("", 0)
            edit("next")
            expect("next", 4)
            // The following field is a password. Refuse to move focus into it.
            edit(key = "tab", accepted = false)
            expect("next", 4)
        } finally {
            if (initial == "null") shell("settings delete secure $services")
            else shell("settings put secure $services ''")
            shell("input keyevent HOME")
        }
    }
}
