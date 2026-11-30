package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.net.Uri;
import android.widget.LinearLayout;

import org.json.JSONObject;

public class DriverDetailsActivity extends BaseActivity {
    @Override protected String title() { return "Your driver"; }
    @Override protected boolean showBack() { return true; }

    @Override
    protected void build() {
        JSONObject snap = Snap.get(this);
        JSONObject route = Snap.routeFor(snap, Snap.firstChild(snap));
        if (route == null) { addTo(card(), muted("No driver assigned yet.")); return; }
        LinearLayout d = card();
        row(d, Fmt.initials(route.optString("driver_name")), route.optString("driver_name"), "School-approved driver · " + route.optString("name"), null);
        kv(d, "School", route.optString("school"));
        kv(d, "Journey", "Morning pick-up");

        LinearLayout bus = card();
        addTo(bus, label("Assigned bus"));
        row(bus, "BUS", route.optString("plate"), route.optString("model") + " · " + route.optInt("capacity") + " seats", null);

        LinearLayout safe = card();
        addTo(safe, label("Contact safely"));
        addTo(safe, muted("For trip questions, contact the school transport office. Drivers do not answer calls while driving."));
        addButton("Call school office", 0, v -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Config.OFFICE_PHONE))));
    }
}
