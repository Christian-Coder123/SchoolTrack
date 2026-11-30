package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.widget.LinearLayout;

import org.json.JSONObject;

public class BusDetailsActivity extends AdminBase {
    @Override protected String title() { return "Bus details"; }
    @Override protected boolean showBack() { return true; }

    @Override
    protected void build() {
        load("buses.php?id=" + getIntent().getIntExtra("id", 0), r -> {
            final JSONObject b = r.optJSONObject("bus");
            if (b == null) { addTo(card(), muted("Bus not found.")); return; }
            LinearLayout h = card();
            row(h, "BUS", b.optString("plate"), b.optString("model"), statusPill(b.optString("status")));
            kv(h, "Student capacity", b.optInt("capacity") + " seats");
            kv(h, "Current occupancy", b.optInt("on_board") + " of " + b.optInt("capacity"));

            LinearLayout a = card();
            addTo(a, label("Assignment"));
            kv(a, "Route", b.isNull("route_name") ? "Not assigned" : b.optString("route_name"));
            kv(a, "Driver", b.isNull("driver_name") ? "-" : b.optString("driver_name"));
            kv(a, "School", b.isNull("school") ? "-" : b.optString("school"));

            LinearLayout m = card();
            addTo(m, label("Maintenance"));
            kv(m, "Inspection valid until", dash(b.optString("inspection_until")));
            kv(m, "Last service", dash(b.optString("last_service")));
            kv(m, "Next service", dash(b.optString("next_service")));

            addButton("Edit bus details", 0, v -> startActivity(new Intent(this, BusFormActivity.class).putExtra("item", b.toString())));
            addButton("Delete bus", 3, v -> confirm("Delete bus " + b.optString("plate") + "?", () -> {
                try { send("buses.php", new JSONObject().put("action", "delete").put("id", b.optInt("id")), res -> { toast("Bus deleted"); finish(); }); }
                catch (Exception e) { toast(e.getMessage()); }
            }));
            add(muted("Do not change an assignment during an active trip."));
        });
    }

    private String dash(String s) { return s == null || s.isEmpty() || s.equals("null") ? "-" : s; }
}
