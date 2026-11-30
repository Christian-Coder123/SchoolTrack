package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

public class AbsenceActivity extends BaseActivity {
    private int session = 0;
    private final String[] keys = {"morning", "afternoon", "both"};
    private final String[] names = {"Morning", "Afternoon", "Both"};

    @Override protected String title() { return "Report absence"; }
    @Override protected boolean showBack() { return true; }
    @Override protected boolean rebuildOnResume() { return false; }

    @Override
    protected void build() throws Exception {
        final JSONObject snap = Snap.get(this);
        final JSONObject child = Snap.firstChild(snap);
        if (child == null) { addTo(card(), muted("No child linked yet.")); return; }
        JSONObject route = Snap.routeFor(snap, child);
        LinearLayout kid = card();
        row(kid, Fmt.initials(child.optString("full_name")), child.optString("full_name"),
                (route == null ? "" : route.optString("name") + " · ") + child.optString("stop_name"), null);

        LinearLayout form = card();
        final EditText date = field(form, "Date", "yyyy-mm-dd", InputType.TYPE_CLASS_TEXT);
        date.setText(Fmt.today());
        pickDate(date);

        addTo(form, label("Journey"));
        final TextView[] cs = new TextView[3];
        LinearLayout pick = new LinearLayout(this);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            cs[i] = chip(names[i], i == session);
            cs[i].setGravity(android.view.Gravity.CENTER);
            cs[i].setOnClickListener(v -> {
                session = idx;
                for (int k = 0; k < 3; k++) {
                    cs[k].setBackgroundResource(k == session ? R.drawable.bg_chip : R.drawable.bg_chip_off);
                    cs[k].setTextColor(color(k == session ? R.color.green : R.color.muted));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            pick.addView(cs[i], lp);
        }
        addTo(form, pick);
        final EditText reason = field(form, "Reason (optional)", "e.g. clinic visit", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, 90);
        addTo(form, muted("The driver and school will see this before the selected journey."));

        addButton("Submit absence", 0, v -> {
            try {
                JSONObject a = new JSONObject();
                a.put("student_id", child.optInt("id"));
                a.put("date", date.getText().toString().trim());
                a.put("session", keys[session]);
                a.put("reason", reason.getText().toString().trim());
                a.put("at", Db.now());
                Db.get(this).enqueue("absence", a); // saved on the phone first
                boolean online = Net.isOnline(this);
                SyncManager.sync(this, null);
                Intent in = new Intent(this, AbsenceDoneActivity.class);
                in.putExtra("student", child.optString("full_name"));
                in.putExtra("date", a.getString("date"));
                in.putExtra("session", names[session]);
                in.putExtra("reason", a.getString("reason"));
                in.putExtra("route", route == null ? "" : route.optString("name") + " / " + child.optString("stop_name"));
                in.putExtra("online", online);
                startActivity(in);
                finish();
            } catch (Exception e) { toast("Could not save: " + e.getMessage()); }
        });
    }
}
