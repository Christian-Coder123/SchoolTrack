package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

public class AdminPeopleActivity extends AdminBase {
    private int tab = 0; // 0 students, 1 parents, 2 drivers
    private String query = "";

    @Override protected String title() { return "People"; }
    @Override protected int navTab() { return 2; }

    @Override
    protected void build() {
        String q = android.net.Uri.encode(query);
        String path = tab == 0 ? "students.php?q=" + q : "users.php?role=" + (tab == 1 ? "parent" : "driver") + "&q=" + q;
        load(path, r -> {
            chips(new String[]{"Students", "Parents", "Drivers"}, tab, i -> { tab = i; query = ""; rebuild(); });
            LinearLayout box = card();
            EditText search = field(box, "Search", "Search by name", InputType.TYPE_CLASS_TEXT);
            search.setText(query);
            search.setSingleLine(true);
            search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            search.setOnEditorActionListener((v, a, e) -> { query = v.getText().toString().trim(); rebuild(); return true; });

            JSONArray list = r.optJSONArray(tab == 0 ? "students" : "users");
            LinearLayout c = card();
            addTo(c, label(tab == 0 ? "Student directory" : tab == 1 ? "Parent directory" : "Driver directory"));
            if (list == null || list.length() == 0) addTo(c, muted("Nobody found."));
            for (int i = 0; list != null && i < list.length(); i++) {
                final JSONObject o = list.optJSONObject(i);
                String sub = tab == 0 ? o.optString("route_name", "No route").replace("null", "No route") + " · " + o.optString("stop_name").replace("null", "no stop")
                        : tab == 1 ? o.optString("phone").replace("null", "")
                        : (o.isNull("route_name") ? "Available · no assigned route" : o.optString("route_name") + " · " + o.optString("plate"));
                LinearLayout actions = new LinearLayout(this);
                actions.addView(link("Edit", v -> edit(o)));
                actions.addView(link("Delete", v -> confirm("Delete " + o.optString("full_name") + "?", () -> delete(o))));
                row(c, Fmt.initials(o.optString("full_name")), o.optString("full_name"), sub, actions);
            }
            addTo(content, muted((tab == 0 ? r.optInt("total") + " students in total" : r.optInt("total") + " accounts in total")));
            addButton(tab == 0 ? "+ Add student" : tab == 1 ? "+ Add parent" : "+ Add driver", 0, v -> edit(null));
            if (tab == 2) addButton("Manage route assignments", 1, v -> go(AdminRoutesActivity.class));
        });
    }

    private void edit(JSONObject o) {
        Intent in = new Intent(this, tab == 0 ? StudentFormActivity.class : UserFormActivity.class);
        if (tab != 0) in.putExtra("role", tab == 1 ? "parent" : "driver");
        if (o != null) in.putExtra("item", o.toString());
        startActivity(in);
    }

    private void delete(JSONObject o) {
        try {
            JSONObject b = new JSONObject().put("action", "delete").put("id", o.optInt("id"));
            send(tab == 0 ? "students.php" : "users.php", b, r -> { toast("Deleted"); rebuild(); });
        } catch (Exception e) { toast(e.getMessage()); }
    }
}
