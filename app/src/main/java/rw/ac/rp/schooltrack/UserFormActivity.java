package rw.ac.rp.schooltrack;

import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONObject;

/** Add or edit a parent or a driver account. */
public class UserFormActivity extends AdminBase {
    private JSONObject item;
    private String role;

    @Override protected String title() { return (getIntent().hasExtra("item") ? "Edit " : "Add ") + getIntent().getStringExtra("role"); }
    @Override protected boolean showBack() { return true; }
    @Override protected boolean rebuildOnResume() { return false; }

    @Override
    protected void build() {
        role = getIntent().getStringExtra("role");
        try { item = getIntent().hasExtra("item") ? new JSONObject(getIntent().getStringExtra("item")) : null; } catch (Exception e) { item = null; }
        LinearLayout f = card();
        final EditText name = textField(f, "Full name", "e.g. Nadia Grace");
        final EditText phone = field(f, "Phone", "e.g. 0788 345 678", InputType.TYPE_CLASS_PHONE);
        final EditText email = field(f, "Email (optional)", "name@example.com", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS | InputType.TYPE_CLASS_TEXT);
        final EditText pass = field(f, item == null ? "Temporary password" : "New temporary password (leave empty to keep)", "At least 8 characters", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        PasswordToggle.attach(pass);
        if (item != null) {
            name.setText(item.optString("full_name"));
            phone.setText(item.optString("phone").replace("null", ""));
            email.setText(item.optString("email").replace("null", ""));
        }
        addButton("Save " + role, 0, v -> {
            if (name.getText().toString().trim().isEmpty()) { toast("Enter the name"); return; }
            try {
                JSONObject b = new JSONObject();
                b.put("action", item == null ? "create" : "update");
                if (item != null) b.put("id", item.optInt("id"));
                b.put("role", role);
                b.put("full_name", name.getText().toString().trim());
                b.put("phone", phone.getText().toString().trim());
                b.put("email", email.getText().toString().trim());
                b.put("password", pass.getText().toString());
                send("users.php", b, res -> { toast("Saved"); finish(); });
            } catch (Exception e) { toast(e.getMessage()); }
        });
        addButton("Cancel", 1, v -> finish());
    }
}
