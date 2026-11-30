package rw.ac.rp.schooltrack;

import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class DriverRidersActivity extends BaseActivity {
    private int filter = 0; // 0 all, 1 boarded, 2 waiting
    private String query = "";
    private LinearLayout list;

    @Override protected String title() { return "Riders"; }
    @Override protected String kicker() { return "Driver app"; }
    @Override protected int navTab() { return 1; }
    @Override protected boolean syncOnResume() { return true; }

    @Override
    protected void build() {
        JSONArray students = Snap.arr(Snap.get(this), "students");
        boolean active = TripManager.active(this);
        add(muted(active ? TripManager.boardedCount(this) + " on board · " + (students.length() - TripManager.boardedCount(this)) + " waiting"
                : "Start the trip on the Route tab to check riders in."));
        final EditText search = field(content, "Search", "Search student", InputType.TYPE_CLASS_TEXT);
        search.setText(query);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { query = s.toString().trim().toLowerCase(); renderList(); }
        });
        chips(new String[]{"All", "Boarded", "Waiting"}, filter, i -> { filter = i; rebuild(); });
        list = card();
        renderList();
    }

    private void renderList() {
        if (list == null) return;
        list.removeAllViews();
        JSONArray students = Snap.arr(Snap.get(this), "students");
        int shown = 0;
        for (int i = 0; i < students.length(); i++) {
            JSONObject s = students.optJSONObject(i);
            final int id = s.optInt("id");
            boolean on = TripManager.isBoarded(this, id);
            if (filter == 1 && !on) continue;
            if (filter == 2 && on) continue;
            if (!query.isEmpty() && !s.optString("full_name").toLowerCase().contains(query)) continue;
            TextView tick = text(on ? "✓" : "", 18, R.color.white, true);
            tick.setGravity(Gravity.CENTER);
            tick.setBackgroundResource(on ? R.drawable.bg_dark_card : R.drawable.bg_field);
            tick.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
            tick.setOnClickListener(v -> {
                if (!TripManager.active(this)) { toast("Start the trip first"); return; }
                TripManager.toggleBoarded(this, id);
                rebuild();
            });
            row(list, Fmt.initials(s.optString("full_name")), s.optString("full_name"),
                    (on ? "Boarded" : "Waiting") + " · " + s.optString("stop_name"), tick);
            shown++;
        }
        if (shown == 0) list.addView(muted("No students to show."));
    }
}
