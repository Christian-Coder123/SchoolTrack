package rw.ac.rp.schooltrack;

import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

public class ParentUpdatesActivity extends BaseActivity {
    private int filter = 0; // 0 all, 1 trip, 2 alerts

    @Override protected String title() { return "Updates"; }
    @Override protected String kicker() { return "Parent app"; }
    @Override protected int navTab() { return 2; }
    @Override protected boolean syncOnResume() { return true; }

    @Override
    protected void build() {
        chips(new String[]{"All", "Trip", "Alerts"}, filter, i -> { filter = i; rebuild(); });
        JSONArray ups = Snap.arr(Snap.get(this), "updates");
        int shown = 0;
        for (int i = 0; i < ups.length(); i++) {
            JSONObject u = ups.optJSONObject(i);
            String kind = u.optString("kind");
            if (filter == 1 && !"trip".equals(kind)) continue;
            if (filter == 2 && !"alert".equals(kind)) continue;
            LinearLayout c = card();
            row(c, "alert".equals(kind) ? "!" : "✓", u.optString("title"), Fmt.hm12(u.optString("at")) + " · " + u.optString("sub"), null);
            shown++;
        }
        if (shown == 0) addTo(card(), muted("No updates here yet. Trip and safety updates appear automatically."));
    }
}
