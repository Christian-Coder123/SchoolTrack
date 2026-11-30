package rw.ac.rp.schooltrack;

import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class StudentFormActivity extends AdminBase {
    private JSONObject item;
    private JSONArray stopsAll;
    private final List<Integer> routeIds = new ArrayList<>(), stopIds = new ArrayList<>(), parentIds = new ArrayList<>();
    private Spinner spStop;
    private int wantStop = 0;

    @Override protected String title() { return getIntent().hasExtra("item") ? "Edit student" : "Add student"; }
    @Override protected boolean showBack() { return true; }
    @Override protected boolean rebuildOnResume() { return false; }

    @Override
    protected void build() {
        try { item = getIntent().hasExtra("item") ? new JSONObject(getIntent().getStringExtra("item")) : null; } catch (Exception e) { item = null; }
        load("routes.php?lookups=1", r -> {
            stopsAll = r.optJSONArray("stops");
            LinearLayout f = card();
            final EditText name = textField(f, "Full name", "e.g. Ineza Grace");
            final EditText cls = textField(f, "Class", "e.g. P4");
            List<String> pn = new ArrayList<>(); pn.add("No parent yet"); parentIds.add(0);
            JSONArray ps = r.optJSONArray("parents");
            for (int i = 0; i < ps.length(); i++) { pn.add(ps.optJSONObject(i).optString("full_name") + " · " + ps.optJSONObject(i).optString("phone")); parentIds.add(ps.optJSONObject(i).optInt("id")); }
            final Spinner spParent = spinner(f, "Parent", pn);
            List<String> rn = new ArrayList<>(); rn.add("No route yet"); routeIds.add(0);
            JSONArray rs = r.optJSONArray("routes");
            for (int i = 0; i < rs.length(); i++) { rn.add(rs.optJSONObject(i).optString("name")); routeIds.add(rs.optJSONObject(i).optInt("id")); }
            final Spinner spRoute = spinner(f, "Route", rn);
            spStop = spinner(f, "Pick-up stop", new ArrayList<String>());
            spRoute.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { fillStops(routeIds.get(pos)); }
                @Override public void onNothingSelected(AdapterView<?> p) { }
            });
            if (item != null) {
                name.setText(item.optString("full_name")); cls.setText(item.optString("class_name"));
                spParent.setSelection(Math.max(0, parentIds.indexOf(item.optInt("parent_id"))));
                wantStop = item.optInt("stop_id");
                spRoute.setSelection(Math.max(0, routeIds.indexOf(item.optInt("route_id"))));
            }
            addTo(f, muted("The linked parent will see this child after the school saves the assignment."));
            addButton("Save student", 0, v -> {
                if (name.getText().toString().trim().isEmpty()) { toast("Enter the student’s name"); return; }
                try {
                    JSONObject b = new JSONObject();
                    b.put("action", item == null ? "create" : "update");
                    if (item != null) b.put("id", item.optInt("id"));
                    b.put("full_name", name.getText().toString().trim());
                    b.put("class_name", cls.getText().toString().trim());
                    b.put("parent_id", parentIds.get(spParent.getSelectedItemPosition()));
                    b.put("route_id", routeIds.get(spRoute.getSelectedItemPosition()));
                    int sp = spStop.getSelectedItemPosition();
                    b.put("stop_id", sp >= 0 && sp < stopIds.size() ? stopIds.get(sp) : 0);
                    send("students.php", b, res -> { toast("Student saved"); finish(); });
                } catch (Exception e) { toast(e.getMessage()); }
            });
            addButton("Cancel", 1, v -> finish());
        });
    }

    private void fillStops(int routeId) {
        List<String> names = new ArrayList<>();
        stopIds.clear();
        names.add("No stop yet"); stopIds.add(0);
        for (int i = 0; i < stopsAll.length(); i++) {
            JSONObject s = stopsAll.optJSONObject(i);
            if (s.optInt("route_id") == routeId) { names.add(s.optString("name")); stopIds.add(s.optInt("id")); }
        }
        spStop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        if (wantStop > 0) { spStop.setSelection(Math.max(0, stopIds.indexOf(wantStop))); wantStop = 0; }
    }
}
