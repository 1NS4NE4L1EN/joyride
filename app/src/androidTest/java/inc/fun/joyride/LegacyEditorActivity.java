package inc.fun.joyride.skydive;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

// Runs in the instrumentation APK's process, without the target APK's Kotlin runtime.
public final class LegacyEditorActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        EditText first = editor("Test editor", InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        form.addView(first);
        form.addView(editor("Next field", InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        form.addView(editor("Password", InputType.TYPE_TEXT_VARIATION_PASSWORD));
        setContentView(form);
        first.requestFocus();
    }

    private EditText editor(String hint, int flags) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(InputType.TYPE_CLASS_TEXT | flags);
        field.setShowSoftInputOnFocus(false);
        field.setImportantForAutofill(EditText.IMPORTANT_FOR_AUTOFILL_NO);
        return field;
    }
}
