package rw.ac.rp.schooltrack;

import android.view.ViewGroup;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

public class RouteDetailsActivity extends BaseActivity {
    @Override protected String title() { return "Route"; }
    @Override protected boolean showBack() { return true; }

    @Override
    protected void build() {
        JSONObject snap = Snap.get(this);
        JSONObject child = Snap.firstChild(snap);
        JSONObject route = Snap.routeFor(snap, child);
        if (route == null) { addTo(card(), muted("No route yet.")); return; }
        JSONArray stops = Snap.arr(route, "stops");
        JSONObject loc = route.optJSONObject("last_location");
        double lat = loc == null ? Double.NaN : loc.optDouble("lat"), lng = loc == null ? Double.NaN : loc.optDouble("lng");
        int mine = Snap.stopIndex(stops, child.optInt("stop_id"));
        int bus = Double.isNaN(lat) ? -1 : Geo.nearest(Snap.points(stops), lat, lng);

        add(muted(route.optString("school")));
        MapHelper mh = new MapHelper(this, true);
        mh.showRoute(Snap.points(stops), Snap.names(stops), mine);
        loadRoadRoute(mh, route.optInt("id"));
        mh.setBus(lat, lng);
        track(mh);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(190));
        lp.bottomMargin = dp(12);
        content.addView(mh.view(), lp);

        LinearLayout pick = card();
        addTo(pick, label("Aline’s pick-up".replace("Aline", Fmt.firstName(child.optString("full_name")))));
        kv(pick, "Stop", child.optString("stop_name"));
        kv(pick, "Scheduled pick-up", Fmt.hm12(child.optString("scheduled_time")));
        addTo(pick, muted("Please arrive 5 minutes early and wait away from the road."));

        LinearLayout seq = card();
        addTo(seq, label("Stop sequence"));
        for (int i = 0; i < stops.length(); i++) {
            JSONObject s = stops.optJSONObject(i);
            String tag = i == mine ? "Your stop" : i == stops.length() - 1 ? "Final" : (bus >= 0 && i < bus) ? "Passed" : "";
            row(seq, String.valueOf(i + 1), s.optString("name"), Fmt.hm12(s.optString("scheduled_time")), tag.isEmpty() ? null : pill(tag, i == mine ? 0 : 3));
        }
    }
}
