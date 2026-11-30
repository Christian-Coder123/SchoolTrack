package rw.ac.rp.schooltrack;

import android.widget.LinearLayout;

import org.json.JSONObject;

public class AdminProfileActivity extends AdminBase {
    @Override protected String title() { return "Profile"; }
    @Override protected int navTab() { return 4; }

    @Override
    protected void build() {
        load("me.php", r -> {
            JSONObject u = r.optJSONObject("user");
            LinearLayout me = card();
            row(me, Fmt.initials(Session.name(this)), Session.name(this), "School administrator", null);
            if (u != null) {
                kv(me, "Phone", u.optString("phone").replace("null", "-"));
                kv(me, "Email", u.optString("email").replace("null", "-"));
            }
            LinearLayout acc = card();
            addTo(acc, label("Account"));
            kv(acc, "Role", "Admin");
            kv(acc, "Access", "Online only");
            addTo(acc, muted("Admin screens need a connection so changes are never in conflict."));
            if (Session.mustChangePassword(this)) {
                LinearLayout security = card();
                addTo(security, label("Security reminder"));
                addTo(security, muted("Your account is still using the temporary password provided by the school."));
            }
            addButton("Change password", 1, v -> go(ChangePasswordActivity.class));
            addButton("Sign out", 1, v -> confirmLogout());
        });
    }
}
