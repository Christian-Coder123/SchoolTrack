package rw.ac.rp.schooltrack;

import android.Manifest;
import android.widget.LinearLayout;

import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.ActivityCompat;

import org.json.JSONObject;

public class DriverProfileActivity extends BaseActivity {
    @Override protected String title() { return "Profile"; }
    @Override protected String kicker() { return "Driver app"; }
    @Override protected int navTab() { return 3; }

    @Override
    protected void build() {
        JSONObject snap = Snap.get(this);
        JSONObject user = snap.optJSONObject("user");
        JSONObject route = snap.optJSONObject("route");

        LinearLayout me = card();
        row(me, Fmt.initials(Session.name(this)), Session.name(this), "Driver" + (route == null ? "" : " · " + route.optString("school")), null);
        if (user != null) kv(me, "Phone", user.optString("phone"));

        if (Session.mustChangePassword(this)) {
            LinearLayout security = card();
            addTo(security, label("Security reminder"));
            addTo(security, muted("Your account is still using the temporary password provided by the school."));
        }
        addButton("Change password", 1, v -> go(ChangePasswordActivity.class));

        LinearLayout a = card();
        addTo(a, label("Today’s assignment"));
        kv(a, "Route", route == null ? "-" : route.optString("name"));
        kv(a, "Bus", route == null ? "-" : route.optString("plate") + " · " + route.optInt("capacity") + " seats");
        kv(a, "School", route == null ? "-" : route.optString("school"));
        kv(a, "Departure", route == null ? "-" : Fmt.hm12(route.optString("departure")));

        LinearLayout d = card();
        addTo(d, label("Device & sync"));
        kv(d, "GPS permission", TripManager.hasLocationPermission(this) ? "Enabled" : "Not allowed");
        kv(d, "Trip location sharing", TripManager.active(this) ? "Active" : "Off");
        kv(d, "Last synced", Db.get(this).cacheSavedAt("snapshot") == null ? "never" : Db.get(this).cacheSavedAt("snapshot"));
        kv(d, "Changes waiting", String.valueOf(Db.get(this).pendingCount()));
        SwitchCompat demo = new SwitchCompat(this);
        demo.setChecked(TripManager.demo(this));
        demo.setOnCheckedChangeListener((b, on) -> TripManager.setDemo(this, on));
        row(d, "GPS", "Demo GPS", "Moves the bus along the route for testing", demo);

        if (!TripManager.hasLocationPermission(this))
            addButton("Allow location", 1, v -> ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 8));
        addButton("Sync now", 1, v -> SyncManager.sync(this, (ok, m) -> { toast(ok ? "Synced" : m); rebuild(); }));
        addButton("Sign out", 1, v -> confirmLogout());
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        rebuild();
    }
}
