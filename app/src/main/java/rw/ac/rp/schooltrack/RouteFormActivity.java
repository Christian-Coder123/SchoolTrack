package rw.ac.rp.schooltrack;

import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Add or edit a route with its ordered stops. */
public class RouteFormActivity extends AdminBase {
    private static class StopRow { int id; String name = "", time = "", coord = ""; EditText eName, eTime, eCoord; }

    private final List<StopRow> stops = new ArrayList<>();
    private final List<Integer> driverIds = new ArrayList<>(), busIds = new ArrayList<>();
    private LinearLayout stopsBox;
    private int editId;

    @Override protected String title() { return getIntent().hasExtra("route_id") ? "Edit route" : "Add route"; }
    @Override protected boolean showBack() { return true; }
    @Override protected boolean rebuildOnResume() { return false; }

    @Override
    protected void build() {
        editId = getIntent().getIntExtra("route_id", 0);
        load("routes.php?lookups=1", lookups -> {
            if (editId == 0) { form(lookups, null); return; }
            Api.get(this, "routes.php?id=" + editId, new Api.Callback() {
                @Override public void ok(JSONObject r) { content.removeAllViews(); try { form(lookups, r.optJSONObject("route")); } catch (Exception e) { toast(e.getMessage()); } }
                @Override public void fail(String m, boolean off) { toast(m); }
            });
        });
    }

    private void form(JSONObject lookups, final JSONObject route) {
        LinearLayout f = card();
        final EditText name = textField(f, "Route name", "e.g. Route 25 · Morning");
        final EditText school = textField(f, "School", "e.g. Huye Primary");
        final EditText dep = field(f, "Departure time", "HH:mm e.g. 07:30", InputType.TYPE_CLASS_TEXT);

        List<String> dn = new ArrayList<>(); dn.add("No driver yet"); driverIds.add(0);
        JSONArray ds = lookups.optJSONArray("drivers");
        for (int i = 0; i < ds.length(); i++) {
            JSONObject d = ds.optJSONObject(i);
            boolean mine = route != null && route.optInt("driver_id") == d.optInt("id");
            dn.add(d.optString("full_name") + (d.optInt("available") == 1 || mine ? " · Available" : " · Assigned"));
            driverIds.add(d.optInt("id"));
        }
        final Spinner spD = spinner(f, "Driver", dn);
        List<String> bn = new ArrayList<>(); bn.add("No bus yet"); busIds.add(0);
        JSONArray bs = lookups.optJSONArray("buses");
        for (int i = 0; i < bs.length(); i++) {
            JSONObject b = bs.optJSONObject(i);
            boolean mine = route != null && route.optInt("bus_id") == b.optInt("id");
            bn.add(b.optString("plate") + " · " + b.optInt("capacity") + " seats" + (b.optInt("available") == 1 || mine ? "" : " · Assigned"));
            busIds.add(b.optInt("id"));
        }
        final Spinner spB = spinner(f, "Bus", bn);

        if (route != null) {
            name.setText(route.optString("name")); school.setText(route.optString("school").replace("null", ""));
            String t = route.optString("departure").replace("null", "");
            dep.setText(t.length() >= 5 ? t.substring(0, 5) : t);
            spD.setSelection(Math.max(0, driverIds.indexOf(route.optInt("driver_id"))));
            spB.setSelection(Math.max(0, busIds.indexOf(route.optInt("bus_id"))));
            JSONArray ss = route.optJSONArray("stops");
            for (int i = 0; ss != null && i < ss.length(); i++) {
                JSONObject s = ss.optJSONObject(i);
                StopRow r = new StopRow();
                r.id = s.optInt("id"); r.name = s.optString("name");
                String tm = s.optString("scheduled_time").replace("null", "");
                r.time = tm.length() >= 5 ? tm.substring(0, 5) : tm;
                r.coord = s.optDouble("lat") + ", " + s.optDouble("lng");
                stops.add(r);
            }
        }

        LinearLayout sc = card();
        addTo(sc, label("Ordered stops"));
        stopsBox = new LinearLayout(this);
        stopsBox.setOrientation(LinearLayout.VERTICAL);
        sc.addView(stopsBox);
        addTo(sc, muted("Coordinates are used to draw the map. Format: latitude, longitude."));
        sc.addView(button("+ Add stop", 1, v -> { sync(); stops.add(new StopRow()); render(); }));
        render();

        addButton("Save route", 0, v -> {
            sync();
            if (name.getText().toString().trim().isEmpty()) { toast("Enter the route name"); return; }
            try {
                JSONObject b = new JSONObject();
                b.put("action", editId == 0 ? "create" : "update");
                if (editId != 0) b.put("id", editId);
                b.put("name", name.getText().toString().trim());
                b.put("school", school.getText().toString().trim());
                b.put("departure", dep.getText().toString().trim());
                b.put("driver_id", driverIds.get(spD.getSelectedItemPosition()));
                b.put("bus_id", busIds.get(spB.getSelectedItemPosition()));
                JSONArray arr = new JSONArray();
                for (StopRow s : stops) {
                    if (s.name.trim().isEmpty()) continue;
                    double lat = 0, lng = 0;
                    String[] p = s.coord.split(",");
                    try { if (p.length == 2) { lat = Double.parseDouble(p[0].trim()); lng = Double.parseDouble(p[1].trim()); } } catch (NumberFormatException ignored) { }
                    arr.put(new JSONObject().put("id", s.id).put("name", s.name.trim()).put("scheduled_time", s.time.trim()).put("lat", lat).put("lng", lng));
                }
                b.put("stops", arr);
                send("routes.php", b, res -> { toast("Route saved"); finish(); });
            } catch (Exception e) { toast(e.getMessage()); }
        });
        if (editId != 0) addButton("Delete route", 3, v -> confirm("Delete this route?", () -> {
            try { send("routes.php", new JSONObject().put("action", "delete").put("id", editId), res -> { toast("Route deleted"); finish(); }); }
            catch (Exception e) { toast(e.getMessage()); }
        }));
        addButton("Cancel", 1, v -> finish());
    }

    /** Copy what was typed back into the list (before moving or re-drawing rows). */
    private void sync() {
        for (StopRow s : stops) {
            if (s.eName != null) { s.name = s.eName.getText().toString(); s.time = s.eTime.getText().toString(); s.coord = s.eCoord.getText().toString(); }
        }
    }

    private void render() {
        stopsBox.removeAllViews();
        for (int i = 0; i < stops.size(); i++) {
            final int idx = i;
            final StopRow s = stops.get(i);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackgroundResource(R.drawable.bg_field);
            box.setPadding(dp(12), dp(8), dp(12), dp(10));
            LinearLayout head = new LinearLayout(this);
            TextView t = text("Stop " + (i + 1), 14, R.color.ink, true);
            head.addView(t, new LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            head.addView(link("↑ Up", v -> { sync(); if (idx > 0) { stops.add(idx - 1, stops.remove(idx)); render(); } }));
            head.addView(link("✕ Remove", v -> { sync(); stops.remove(idx); render(); }));
            box.addView(head);
            s.eName = field(box, "Name", "e.g. Ngoma Stop", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS); s.eName.setText(s.name);
            s.eTime = field(box, "Time", "HH:mm", InputType.TYPE_CLASS_TEXT); s.eTime.setText(s.time);
            s.eCoord = field(box, "Coordinates", "-2.6060, 29.7425", InputType.TYPE_CLASS_TEXT); s.eCoord.setText(s.coord);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            stopsBox.addView(box, lp);
        }
    }
}
