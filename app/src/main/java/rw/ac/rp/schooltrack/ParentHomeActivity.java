package rw.ac.rp.schooltrack;

import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

public class ParentHomeActivity extends BaseActivity {
    @Override protected String title() { return Fmt.greeting(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) + ", " + Fmt.firstName(Session.name(this)); }
    @Override protected String kicker() { return "Parent app"; }
    @Override protected int navTab() { return 0; }
    @Override protected boolean syncOnResume() { return true; }

    @Override
    protected void build() {
        JSONObject snap = Snap.get(this);
        JSONObject child = Snap.firstChild(snap);
        if (child == null) {
            LinearLayout c = card();
            addTo(c, heading("No child linked yet"));
            addTo(c, muted("Ask the school office to link your child to your account. Connect to the internet once to download your data."));
            return;
        }
        JSONObject route = Snap.routeFor(snap, child);
        boolean active = route != null && route.optJSONObject("trip") != null;
        add(muted(active ? Fmt.firstName(child.optString("full_name")) + "’s bus is on the way" : "The bus has not started yet"));

        if (route != null) {
            JSONArray stops = Snap.arr(route, "stops");
            JSONObject loc = route.optJSONObject("last_location");
            MapHelper mh = new MapHelper(this, false);
            mh.showRoute(Snap.points(stops), Snap.names(stops), Snap.stopIndex(stops, child.optInt("stop_id")));
            loadRoadRoute(mh, route.optInt("id"));
            if (loc != null) mh.setBus(loc.optDouble("lat"), loc.optDouble("lng"));
            track(mh);
            android.widget.FrameLayout box = new android.widget.FrameLayout(this);
            box.addView(mh.view(), new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            android.view.View tap = new android.view.View(this); // tapping the preview opens the full map
            tap.setOnClickListener(v -> go(ParentMapActivity.class));
            box.addView(tap, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(170));
            lp.bottomMargin = dp(12);
            content.addView(box, lp);
        }

        LinearLayout kid = card();
        row(kid, Fmt.initials(child.optString("full_name")), child.optString("full_name"),
                route == null ? "No route yet" : route.optString("name") + " · Bus " + route.optString("plate"), pill(active ? "On the way" : "Waiting", active ? 0 : 3));

        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"Route", "Driver", "Absence"};
        Class<?>[] to = {RouteDetailsActivity.class, DriverDetailsActivity.class, AbsenceActivity.class};
        for (int i = 0; i < 3; i++) {
            final Class<?> target = to[i];
            TextView t = text(names[i], 14, R.color.green, true);
            t.setGravity(Gravity.CENTER);
            t.setBackgroundResource(R.drawable.bg_card);
            t.setOnClickListener(v -> go(target));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(72), 1f);
            lp.setMargins(dp(4), 0, dp(4), 0);
            tiles.addView(t, lp);
        }
        add(tiles);

        LinearLayout up = card();
        addTo(up, label("Updates"));
        addTo(up, heading("Today’s journey"));
        JSONArray ups = Snap.arr(snap, "updates");
        if (ups.length() == 0) addTo(up, muted("No updates yet today."));
        for (int i = 0; i < Math.min(2, ups.length()); i++) {
            JSONObject u = ups.optJSONObject(i);
            row(up, "alert".equals(u.optString("kind")) ? "!" : "✓", u.optString("title"), Fmt.hm12(u.optString("at")) + " · " + u.optString("sub"), null);
        }
        TextView more = text("See all updates", 14, R.color.green, true);
        more.setOnClickListener(v -> go(ParentUpdatesActivity.class));
        addTo(up, more);
    }
}
