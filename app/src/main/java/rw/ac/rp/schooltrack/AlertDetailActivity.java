package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.net.Uri;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

public class AlertDetailActivity extends AdminBase {
    @Override protected String title() { return "Alert detail"; }
    @Override protected boolean showBack() { return true; }

    @Override
    protected void build() {
        load("alerts.php?id=" + getIntent().getIntExtra("id", 0), r -> {
            final JSONObject a = r.optJSONObject("alert");
            if (a == null) { addTo(card(), muted("Alert not found.")); return; }
            LinearLayout c = card();
            c.addView(statusPill(a.optString("status")));
            addTo(c, heading(a.optString("message")));
            kv(c, "Type", "sos".equals(a.optString("type")) ? "SOS emergency" : "Delay");
            kv(c, "Reported by", a.optString("reported_by").replace("null", "-"));
            kv(c, "Reported at", Fmt.hm12(a.optString("created_at")) + " · " + a.optString("created_at").substring(0, 10));
            kv(c, "Route", a.optString("route_name").replace("null", "-"));
            kv(c, "Bus", a.optString("plate").replace("null", "-"));
            kv(c, "Parents notified", a.optInt("parents_notified") + " families");

            if ("open".equals(a.optString("status")))
                addButton("Acknowledge", 0, v -> {
                    try { send("alerts.php", new JSONObject().put("action", "acknowledge").put("id", a.optInt("id")), res -> { toast("Acknowledged"); rebuild(); }); }
                    catch (Exception e) { toast(e.getMessage()); }
                });

            JSONArray also = a.optJSONArray("also");
            if (also != null && also.length() > 0) {
                LinearLayout o = card();
                addTo(o, label("Also needs attention"));
                for (int i = 0; i < also.length(); i++) {
                    final JSONObject x = also.optJSONObject(i);
                    row(o, "!", x.optString("message"), x.optString("route_name").replace("null", ""), null)
                            .setOnClickListener(v -> startActivity(new Intent(this, AlertDetailActivity.class).putExtra("id", x.optInt("id"))));
                }
            }
            addButton("Contact transport team", 1, v -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Config.OFFICE_PHONE))));
            add(muted("Acknowledging records your review. It does not resolve the underlying issue."));
        });
    }
}
