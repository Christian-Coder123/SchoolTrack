package rw.ac.rp.schooltrack;

import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class AnnouncementActivity extends AdminBase {
    private int audience = 2; // parents, drivers, both
    private final String[] keys = {"parents", "drivers", "both"}, names = {"Parents", "Drivers", "Both"};
    private final List<Integer> routeIds = new ArrayList<>();

    @Override protected String title() { return "Send announcement"; }
    @Override protected boolean showBack() { return true; }
    @Override protected boolean rebuildOnResume() { return false; }

    @Override
    protected void build() {
        load("routes.php?lookups=1", r -> {
            LinearLayout f = card();
            addTo(f, label("Recipients"));
            final TextView[] cs = new TextView[3];
            LinearLayout row = new LinearLayout(this);
            for (int i = 0; i < 3; i++) {
                final int idx = i;
                cs[i] = chip(names[i], i == audience);
                cs[i].setGravity(Gravity.CENTER);
                cs[i].setOnClickListener(v -> {
                    audience = idx;
                    for (int k = 0; k < 3; k++) {
                        cs[k].setBackgroundResource(k == audience ? R.drawable.bg_chip : R.drawable.bg_chip_off);
                        cs[k].setTextColor(color(k == audience ? R.color.green : R.color.muted));
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(dp(3), 0, dp(3), 0);
                row.addView(cs[i], lp);
            }
            addTo(f, row);
            List<String> rn = new ArrayList<>(); rn.add("All routes"); routeIds.add(0);
            JSONArray rs = r.optJSONArray("routes");
            for (int i = 0; i < rs.length(); i++) { rn.add(rs.optJSONObject(i).optString("name")); routeIds.add(rs.optJSONObject(i).optInt("id")); }
            final Spinner sp = spinner(f, "Route audience", rn);
            final EditText subject = textField(f, "Subject", "e.g. Afternoon pick-up reminder");
            final EditText msg = field(f, "Message", "Write the message", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, 120);
            addTo(f, muted("Sent as an app notification and saved in Updates."));
            addButton("Send", 0, v -> {
                if (subject.getText().toString().trim().isEmpty() || msg.getText().toString().trim().isEmpty()) { toast("Enter a subject and a message"); return; }
                try {
                    JSONObject b = new JSONObject();
                    b.put("title", subject.getText().toString().trim());
                    b.put("message", msg.getText().toString().trim());
                    b.put("audience", keys[audience]);
                    b.put("route_id", routeIds.get(sp.getSelectedItemPosition()));
                    send("announcements.php", b, res -> { toast("Sent to " + res.optInt("recipients") + " recipients"); finish(); });
                } catch (Exception e) { toast(e.getMessage()); }
            });
            addButton("Cancel", 1, v -> finish());
        });
    }
}
