package rw.ac.rp.schooltrack;

import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/** Driver: send a delay or SOS, read school announcements, and see the alerts they sent. */
public class DriverAlertsActivity extends BaseActivity {
    private int tab = 0; // 0 send, 1 announcements, 2 my alerts
    private int reason = 0;
    private final String[] reasons = {"Traffic", "Breakdown", "Weather"};

    @Override protected String title() { return "Alerts"; }
    @Override protected String kicker() { return "Driver app"; }
    @Override protected int navTab() { return 2; }
    @Override protected boolean syncOnResume() { return true; }
    @Override protected boolean rebuildOnResume() { return tab != 0; } // keep typed text on the send form

    @Override
    protected void build() {
        chips(new String[]{"Send alert", "Announcements", "My alerts"}, tab, i -> { tab = i; rebuild(); });
        if (tab == 0) sendForm();
        else if (tab == 1) announcements();
        else myAlerts();
    }

    private void sendForm() {
        add(muted("Tell parents and the school"));
        LinearLayout c = card();
        addTo(c, label("Delay reason"));
        final TextView[] cs = new TextView[3];
        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            cs[i] = chip(reasons[i], i == reason);
            cs[i].setGravity(Gravity.CENTER);
            cs[i].setOnClickListener(v -> {
                reason = idx;
                for (int k = 0; k < 3; k++) {
                    cs[k].setBackgroundResource(k == reason ? R.drawable.bg_chip : R.drawable.bg_chip_off);
                    cs[k].setTextColor(color(k == reason ? R.color.green : R.color.muted));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            row.addView(cs[i], lp);
        }
        addTo(c, row);
        final EditText note = field(c, "Note (optional)", "e.g. Traffic near Ngoma. About 5 minutes late.", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, 90);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(12);
        c.addView(button("Send delay alert", 0, v -> {
            String n = note.getText().toString().trim();
            TripManager.alert(this, "delay", reasons[reason] + (n.isEmpty() ? "" : ": " + n));
            note.setText("");
            toast(Net.isOnline(this) ? "Alert sent to parents" : "Saved. Parents are told when you are online.");
        }), bp);

        addTo(content, muted("Offline-ready · changes sync automatically"));
        addButton("SOS emergency", 3, v -> go(SosConfirmActivity.class));
        if (TripManager.active(this)) {
            addButton("End trip", 1, v -> {
                TripManager.end(this, Snap.arr(Snap.get(this), "students").length());
                go(TripCompleteActivity.class);
            });
        }
    }

    private void announcements() {
        JSONArray list = Snap.arr(Snap.get(this), "announcements");
        if (list.length() == 0) { addTo(card(), muted("No announcements from the school yet.")); return; }
        for (int i = 0; i < list.length(); i++) {
            JSONObject a = list.optJSONObject(i);
            LinearLayout c = card();
            c.addView(label(a.optString("created_at").length() >= 10 ? a.optString("created_at").substring(0, 10) + " · " + Fmt.hm12(a.optString("created_at")) : ""));
            addTo(c, heading(a.optString("title")));
            addTo(c, muted(a.optString("body")));
        }
    }

    private void myAlerts() {
        boolean any = false;
        // alerts still waiting on this phone (offline)
        List<Db.Row> pending = Db.get(this).pending(200);
        for (Db.Row r : pending) {
            if (!"alert".equals(r.kind)) continue;
            any = true;
            alertRow(r.payload.optString("type"), r.payload.optString("message"), r.payload.optString("at"), pill("Waiting to sync", 1));
        }
        JSONArray sent = Snap.arr(Snap.get(this), "alerts");
        for (int i = 0; i < sent.length(); i++) {
            JSONObject a = sent.optJSONObject(i);
            any = true;
            boolean ack = "acknowledged".equals(a.optString("status"));
            alertRow(a.optString("type"), a.optString("message"), a.optString("created_at"), pill(ack ? "Acknowledged by school" : "Sent", ack ? 3 : 0));
        }
        if (!any) addTo(card(), muted("You have not sent any alerts."));
    }

    private void alertRow(String type, String message, String at, TextView status) {
        LinearLayout c = card();
        row(c, "sos".equals(type) ? "SOS" : "!", message, Fmt.hm12(at), status);
    }
}
