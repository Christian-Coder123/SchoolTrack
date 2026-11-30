package rw.ac.rp.schooltrack;

import android.widget.LinearLayout;

import org.json.JSONObject;

public class ParentProfileActivity extends BaseActivity {
    @Override protected String title() { return "Profile"; }
    @Override protected String kicker() { return "Parent app"; }
    @Override protected int navTab() { return 3; }

    @Override
    protected void build() {
        JSONObject snap = Snap.get(this);
        JSONObject user = snap.optJSONObject("user");
        LinearLayout me = card();
        row(me, Fmt.initials(Session.name(this)), Session.name(this), user == null ? "" : user.optString("email"), null);
        if (user != null) kv(me, "Phone", user.optString("phone"));

        if (Session.mustChangePassword(this)) {
            LinearLayout security = card();
            addTo(security, label("Security reminder"));
            addTo(security, muted("Your account is still using the temporary password provided by the school."));
        }
        addButton("Change password", 1, v -> go(ChangePasswordActivity.class));

        JSONObject child = Snap.firstChild(snap);
        LinearLayout kid = card();
        addTo(kid, label("My child"));
        if (child == null) addTo(kid, muted("No child linked yet."));
        else {
            JSONObject route = Snap.routeFor(snap, child);
            row(kid, Fmt.initials(child.optString("full_name")), child.optString("full_name"), "Class " + child.optString("class_name"), null);
            kv(kid, "Route / stop", (route == null ? "-" : route.optString("name")) + " · " + child.optString("stop_name"));
            kv(kid, "Assigned bus", route == null ? "-" : route.optString("plate"));
        }
        LinearLayout pref = card();
        addTo(pref, label("Preferences"));
        kv(pref, "Trip notifications", "On");
        kv(pref, "Saved on this phone", Db.get(this).cacheSavedAt("snapshot") == null ? "Not yet" : Db.get(this).cacheSavedAt("snapshot"));
        kv(pref, "Changes waiting to sync", String.valueOf(Db.get(this).pendingCount()));
        addButton("Sync now", 1, v -> SyncManager.sync(this, (ok, m) -> { toast(ok ? "Synced" : m); rebuild(); }));
        addButton("Sign out", 1, v -> confirmLogout());
    }
}
