package inc.fun.joyride.skydive;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;

// Runs in the instrumentation APK's process, without the target APK's Kotlin runtime.
public final class LegacyEditorActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        EditText field = new EditText(this);
        field.setHint("Test editor");
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setShowSoftInputOnFocus(false);
        field.setImportantForAutofill(EditText.IMPORTANT_FOR_AUTOFILL_NO);
        setContentView(field);
        field.requestFocus();
    }
}
