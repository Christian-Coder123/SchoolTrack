package rw.ac.rp.schooltrack;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import org.json.JSONException;
import org.json.JSONObject;

public class ForgotPasswordActivity extends AppCompatActivity {
    private EditText email, code, password, confirmPassword;
    private TextView status;
    private MaterialButton action;
    private View requestStage, resetStage;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        email = findViewById(R.id.etResetEmail);
        code = findViewById(R.id.etResetCode);
        password = findViewById(R.id.etNewPassword);
        confirmPassword = findViewById(R.id.etConfirmPassword);
        PasswordToggle.attach(password);
        PasswordToggle.attach(confirmPassword);
        status = findViewById(R.id.tvResetStatus);
        action = findViewById(R.id.btnResetAction);
        findViewById(R.id.tvResendCode).setOnClickListener(v -> requestCode());
        requestStage = findViewById(R.id.resetRequestStage);
        resetStage = findViewById(R.id.resetCodeStage);

        String initialEmail = getIntent().getStringExtra("email");
        if (initialEmail != null) email.setText(initialEmail);
        action.setOnClickListener(v -> {
            if (resetStage.getVisibility() == View.VISIBLE) resetPassword();
            else requestCode();
        });
    }

    private void requestCode() {
        String address = email.getText().toString().trim();
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
            status("Enter the email address registered to your SchoolTrack account.");
            return;
        }
        setLoading(true, "Sending code...");
        try {
            Api.post(this, "forgot.php", new JSONObject().put("email", address), new Api.Callback() {
                @Override public void ok(JSONObject response) {
                    requestStage.setVisibility(View.GONE);
                    resetStage.setVisibility(View.VISIBLE);
                    action.setText("Reset password");
                    setLoading(false, "If an account uses that email, a verification code has been sent. Check your inbox, including spam.");
                }
                @Override public void fail(String message, boolean offline) {
                    setLoading(false, "Could not request a code. " + message);
                }
            });
        } catch (JSONException ignored) {
            setLoading(false, "Could not prepare the request. Try again.");
        }
    }

    private void resetPassword() {
        String address = email.getText().toString().trim();
        String enteredCode = code.getText().toString().trim();
        String newPassword = password.getText().toString();
        if (!enteredCode.matches("\\d{6}")) { status("Enter the 6-digit code from the email."); return; }
        if (newPassword.length() < 8) { status("Use a password with at least 8 characters."); return; }
        if (!newPassword.equals(confirmPassword.getText().toString())) { status("The passwords do not match."); return; }

        setLoading(true, "Changing password...");
        try {
            JSONObject body = new JSONObject().put("email", address).put("code", enteredCode).put("password", newPassword);
            Api.post(this, "reset_password.php", body, new Api.Callback() {
                @Override public void ok(JSONObject response) {
                    Toast.makeText(ForgotPasswordActivity.this, response.optString("message", "Password changed. You can now log in."), Toast.LENGTH_LONG).show();
                    finish();
                }
                @Override public void fail(String message, boolean offline) { setLoading(false, message); }
            });
        } catch (JSONException ignored) {
            setLoading(false, "Could not prepare the request. Try again.");
        }
    }

    private void status(String message) { status.setText(message); status.setVisibility(View.VISIBLE); }

    private void setLoading(boolean loading, String message) {
        status(message);
        action.setEnabled(!loading);
        if (loading) action.setText(message);
        else action.setText(resetStage.getVisibility() == View.VISIBLE ? "Reset password" : "Send verification code");
    }
}
