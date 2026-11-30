package rw.ac.rp.schooltrack;

import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONObject;

public class ChangePasswordActivity extends BaseActivity {
    @Override protected String title() { return "Change password"; }
    @Override protected String kicker() { return "Account security"; }
    @Override protected boolean showBack() { return true; }

    @Override
    protected void build() {
        LinearLayout form = card();
        if (Session.mustChangePassword(this)) {
            addTo(form, text("You are still using the temporary password issued by the school. Change it now to protect your account.", 14, R.color.red_text, true));
        } else {
            addTo(form, muted("Use a private password with at least 8 characters."));
        }
        int passwordType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
        EditText current = field(form, "Current password", "Enter your current password", passwordType);
        EditText next = field(form, "New password", "At least 8 characters", passwordType);
        EditText confirm = field(form, "Confirm new password", "Enter it again", passwordType);
        PasswordToggle.attach(current);
        PasswordToggle.attach(next);
        PasswordToggle.attach(confirm);
        addButton("Save new password", 0, v -> submit(current, next, confirm));
    }

    private void submit(EditText current, EditText next, EditText confirm) {
        String oldPassword = current.getText().toString();
        String newPassword = next.getText().toString();
        String confirmation = confirm.getText().toString();
        if (oldPassword.isEmpty() || newPassword.isEmpty() || confirmation.isEmpty()) {
            toast("Fill in all password fields"); return;
        }
        if (newPassword.length() < 8) { toast("Use at least 8 characters"); return; }
        if (!newPassword.equals(confirmation)) { toast("The new passwords do not match"); return; }
        try {
            JSONObject body = new JSONObject().put("current_password", oldPassword)
                    .put("new_password", newPassword).put("confirm_password", confirmation);
            Api.post(this, "change_password.php", body, new Api.Callback() {
                @Override public void ok(JSONObject response) {
                    Session.setMustChangePassword(ChangePasswordActivity.this, false);
                    toast(response.optString("message", "Password changed successfully"));
                    finish();
                }
                @Override public void fail(String message, boolean offline) {
                    toast(offline ? "You need an internet connection to change your password." : message);
                }
            });
        } catch (Exception e) { toast("Could not prepare the password change"); }
    }
}
