package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

public class AdminAlertsActivity extends AdminBase {
    private int filter = 0; // 0 open, 1 all

    @Override protected String title() { return "Alerts"; }
    @Override protected int navTab() { return 3; }

    @Override
    protected void build() {
        load("alerts.php?status=" + (filter == 0 ? "open" : "all"), r -> {
            chips(new String[]{"Open", "All"}, filter, i -> { filter = i; rebuild(); });
            JSONArray list = r.optJSONArray("alerts");
            if (list == null || list.length() == 0) addTo(card(), muted(filter == 0 ? "No open alerts. All clear." : "No alerts yet."));
            for (int i = 0; list != null && i < list.length(); i++) {
                final JSONObject a = list.optJSONObject(i);
                LinearLayout c = card();
                row(c, "sos".equals(a.optString("type")) ? "SOS" : "!", a.optString("message"),
                        a.optString("route_name").replace("null", "") + " · " + Fmt.hm12(a.optString("created_at")), statusPill(a.optString("status")))
                        .setOnClickListener(v -> startActivity(new Intent(this, AlertDetailActivity.class).putExtra("id", a.optInt("id"))));
            }
        });
    }
}
