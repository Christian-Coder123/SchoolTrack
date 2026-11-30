package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

public class AdminOverviewActivity extends AdminBase {
    @Override protected String title() { return "Overview"; }
    @Override protected int navTab() { return 0; }

    @Override
    protected void build() {
        load("dashboard.php", r -> {
            add(muted(Fmt.dateLong(r.optString("date"))));
            tiles(tile("Buses in service", r.optInt("buses_in_service") + "/" + r.optInt("buses_total"), r.optInt("at_depot") + " at the depot", true),
                    tile("On-time routes", r.isNull("on_time_pct") ? "--" : r.optInt("on_time_pct") + "%", "last 7 days", false));
            tiles(tile("Students onboard", String.valueOf(r.optInt("students_onboard")), "of " + r.optInt("students_expected") + " expected", false),
                    tile("Open alerts", String.valueOf(r.optInt("open_alerts")), "Needs attention", false));

            LinearLayout na = card();
            addTo(na, label("Needs attention"));
            JSONArray list = r.optJSONArray("needs_attention");
            if (list == null || list.length() == 0) addTo(na, muted("Nothing needs attention."));
            for (int i = 0; list != null && i < list.length(); i++) {
                final JSONObject a = list.optJSONObject(i);
                android.view.View v = row(na, "sos".equals(a.optString("type")) ? "SOS" : "!", a.optString("message"),
                        a.optString("route_name") + " · " + Fmt.hm12(a.optString("created_at")), null);
                v.setOnClickListener(x -> startActivity(new Intent(this, AlertDetailActivity.class).putExtra("id", a.optInt("id"))));
            }
            LinearLayout rep = card();
            row(rep, "R", "Reports", "Trips, delays, attendance", null).setOnClickListener(v -> go(ReportsActivity.class));
            LinearLayout ann = card();
            row(ann, "A", "Send announcement", "Notify families and drivers", null).setOnClickListener(v -> go(AnnouncementActivity.class));
        });
    }
}
