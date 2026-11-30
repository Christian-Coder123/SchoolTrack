package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

public class AdminRoutesActivity extends AdminBase {
    private int filter = 0;
    private final String[] keys = {"", "on_time", "late", "at_school"};

    @Override protected String title() { return "Live route control"; }
    @Override protected int navTab() { return 1; }

    @Override
    protected void build() {
        load("routes.php", r -> {
            add(muted(Fmt.dateLong(Fmt.today()) + " · " + r.optInt("buses_in_service") + " of " + r.optInt("buses_total") + " buses in service"));
            final MapHelper fleet = new MapHelper(this, true);
            track(fleet);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(190));
            mp.bottomMargin = dp(12);
            content.addView(fleet.view(), mp);
            Api.get(this, "fleet.php", new Api.Callback() {
                @Override public void ok(JSONObject fr) {
                    JSONArray bs = fr.optJSONArray("buses");
                    for (int i = 0; bs != null && i < bs.length(); i++) {
                        JSONObject b = bs.optJSONObject(i);
                        fleet.addBus(b.optString("plate") + " · " + b.optString("route_name"), b.optDouble("lat", Double.NaN), b.optDouble("lng", Double.NaN), "late".equals(b.optString("status")));
                    }
                    fleet.fit();
                }
                @Override public void fail(String m, boolean offline) { }
            });
            chips(new String[]{"All", "On time", "Late", "At school"}, filter, i -> { filter = i; rebuild(); });
            LinearLayout c = card();
            addTo(c, label("Active routes"));
            JSONArray list = r.optJSONArray("routes");
            int shown = 0;
            for (int i = 0; list != null && i < list.length(); i++) {
                final JSONObject o = list.optJSONObject(i);
                if (!keys[filter].isEmpty() && !keys[filter].equals(o.optString("status"))) continue;
                row(c, Fmt.initials(o.optString("name")), o.optString("name"),
                        o.optString("driver_name", "No driver").replace("null", "No driver") + " · " + o.optInt("student_count") + " students", statusPill(o.optString("status")))
                        .setOnClickListener(v -> startActivity(new Intent(this, RouteFormActivity.class).putExtra("route_id", o.optInt("id"))));
                shown++;
            }
            if (shown == 0) addTo(c, muted("No routes to show."));
            addButton("Manage fleet", 1, v -> go(FleetActivity.class));
            addButton("+ Add route", 0, v -> go(RouteFormActivity.class));
        });
    }
}
