package rw.ac.rp.schooltrack;

import android.content.SharedPreferences;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

public class TripCompleteActivity extends BaseActivity {
    @Override protected String title() { return "Trip complete"; }
    @Override protected boolean showBack() { return true; }

    @Override
    protected void build() {
        SharedPreferences p = TripManager.summary(this);
        JSONObject route = Snap.get(this).optJSONObject("route");
        TextView tick = text("⚑", 36, R.color.green, true);
        tick.setGravity(Gravity.CENTER);
        tick.setBackgroundResource(R.drawable.bg_avatar);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(84), dp(84));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(12);
        content.addView(tick, lp);
        TextView h = heading("Safely at " + (route == null ? "school" : route.optString("school")));
        h.setGravity(Gravity.CENTER);
        add(h);

        String s = p.getString("last_start", ""), e = p.getString("last_end", "");
        LinearLayout c = card();
        kv(c, "Trip time", Fmt.hm12(s) + " – " + Fmt.hm12(e));
        kv(c, "Duration", Fmt.minutesBetween(s, e) + " min");
        kv(c, "Stops completed", String.valueOf(p.getInt("last_stops", 0)));
        kv(c, "Students on board", p.getInt("last_boarded", 0) + " of " + p.getInt("last_total", 0));

        int pending = Db.get(this).pendingCount();
        LinearLayout sync = card();
        sync.addView(pill(pending == 0 ? "All changes synced" : pending + " change(s) waiting to sync", pending == 0 ? 0 : 1));
        addTo(sync, muted("Attendance, GPS points and alerts are sent to the school as soon as you are online."));
        addButton("Return to route", 0, v -> { go(DriverRouteActivity.class); finish(); });
        addButton("View attendance", 1, v -> go(DriverRidersActivity.class));
    }
}
