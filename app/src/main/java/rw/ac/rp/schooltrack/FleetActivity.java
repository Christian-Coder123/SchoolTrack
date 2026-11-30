package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

public class FleetActivity extends AdminBase {
    private int filter = 0;
    private String query = "";

    @Override protected String title() { return "Fleet"; }
    @Override protected boolean showBack() { return true; }

    @Override
    protected void build() {
        load("buses.php?q=" + android.net.Uri.encode(query), r -> {
            add(muted(r.optInt("total") + " buses · " + r.optInt("in_service") + " in service · " + r.optInt("at_depot") + " at depot"));
            LinearLayout box = card();
            EditText search = field(box, "Find a bus", "Search plate or route", InputType.TYPE_CLASS_TEXT);
            search.setText(query);
            search.setSingleLine(true);
            search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            search.setOnEditorActionListener((v, a, e) -> { query = v.getText().toString().trim(); rebuild(); return true; });
            chips(new String[]{"All", "In service", "At depot"}, filter, i -> { filter = i; rebuild(); });

            JSONArray list = r.optJSONArray("buses");
            int shown = 0;
            for (int i = 0; list != null && i < list.length(); i++) {
                final JSONObject b = list.optJSONObject(i);
                String st = b.optString("status");
                boolean inService = st.equals("in_service") || st.equals("delayed");
                if (filter == 1 && !inService) continue;
                if (filter == 2 && inService) continue;
                LinearLayout c = card();
                String sub = b.isNull("route_name") ? "Depot · Unassigned · " + b.optInt("capacity") + " seats"
                        : b.optString("route_name") + " · " + b.optString("driver_name").replace("null", "No driver");
                row(c, "BUS", b.optString("plate"), sub, statusPill(st))
                        .setOnClickListener(v -> startActivity(new Intent(this, BusDetailsActivity.class).putExtra("id", b.optInt("id"))));
                shown++;
            }
            if (shown == 0) addTo(card(), muted("No buses to show."));
            addButton("+ Add bus", 0, v -> go(BusFormActivity.class));
        });
    }
}
