package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import org.json.JSONException;
import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {
    private EditText etLogin, etPassword;
    private TextView tvError;
    private MaterialButton btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Already logged in? Go straight in (this also works with no internet).
        if (Session.isLoggedIn(this)) { openHome(); return; }

        setContentView(R.layout.activity_login);
        etLogin = findViewById(R.id.etLogin);
        etPassword = findViewById(R.id.etPassword);
        PasswordToggle.attach(etPassword);
        tvError = findViewById(R.id.tvError);
        btnLogin = findViewById(R.id.btnLogin);

        btnLogin.setOnClickListener(v -> doLogin());
        findViewById(R.id.tvForgot).setOnClickListener(v -> doForgot());
    }

    private void showError(String msg) {
        tvError.setText(msg);
        tvError.setVisibility(msg == null ? View.GONE : View.VISIBLE);
    }

    private void doLogin() {
        String login = etLogin.getText().toString().trim();
        String pass = etPassword.getText().toString();
        if (login.isEmpty() || pass.isEmpty()) { showError("Enter your phone or email and your password."); return; }
        if (!Net.isOnline(this)) { showError("You need internet for the first login."); return; }

        showError(null);
        btnLogin.setEnabled(false);
        btnLogin.setText("Logging in...");
        JSONObject body = new JSONObject();
        try { body.put("login", login); body.put("password", pass); } catch (JSONException ignored) { }

        Api.post(this, "login.php", body, new Api.Callback() {
            @Override public void ok(JSONObject r) {
                try {
                    JSONObject u = r.getJSONObject("user");
                    Session.save(LoginActivity.this, r.getString("token"), u.getString("role"), u.getString("full_name"), u.getInt("id"), u.optBoolean("must_change_password"));
                    SyncManager.sync(LoginActivity.this, null); // download the first snapshot
                    openHome();
                } catch (JSONException e) {
                    resetButton("Unexpected answer from the server.");
                }
            }
            @Override public void fail(String message, boolean offline) { resetButton(message); }
        });
    }

    private void resetButton(String error) {
        btnLogin.setEnabled(true);
        btnLogin.setText("Log in");
        showError(error);
    }

    private void doForgot() {
        Intent intent = new Intent(this, ForgotPasswordActivity.class);
        intent.putExtra("email", etLogin.getText().toString().trim());
        startActivity(intent);
    }

    private void openHome() {
        String role = Session.role(this);
        Class<?> home = "driver".equals(role) ? DriverRouteActivity.class
                : "admin".equals(role) ? AdminOverviewActivity.class : ParentHomeActivity.class;
        startActivity(new Intent(this, home));
        finish();
    }
}
