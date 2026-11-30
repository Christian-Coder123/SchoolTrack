package rw.ac.rp.schooltrack;

import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.appcompat.widget.SwitchCompat;

import org.json.JSONObject;

public class BusFormActivity extends AdminBase {
    private JSONObject item;

    @Override protected String title() { return getIntent().hasExtra("item") ? "Edit bus" : "Add bus"; }
    @Override protected boolean showBack() { return true; }
    @Override protected boolean rebuildOnResume() { return false; }

    @Override
    protected void build() {
        try { item = getIntent().hasExtra("item") ? new JSONObject(getIntent().getStringExtra("item")) : null; } catch (Exception e) { item = null; }
        LinearLayout f = card();
        final EditText plate = field(f, "Plate number", "e.g. RAB 525 K", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        final EditText model = textField(f, "Model", "e.g. Toyota Coaster");
        final EditText seats = field(f, "Seats", "24", InputType.TYPE_CLASS_NUMBER);
        final EditText insp = field(f, "Inspection valid until", "yyyy-mm-dd", InputType.TYPE_CLASS_TEXT); pickDate(insp);
        final EditText last = field(f, "Last service", "yyyy-mm-dd", InputType.TYPE_CLASS_TEXT); pickDate(last);
        final EditText next = field(f, "Next service", "yyyy-mm-dd", InputType.TYPE_CLASS_TEXT); pickDate(next);
        final SwitchCompat bay = new SwitchCompat(this);
        row(f, "S", "In service bay", "Not available for routes", bay);
        if (item != null) {
            plate.setText(item.optString("plate")); model.setText(item.optString("model").replace("null", ""));
            seats.setText(String.valueOf(item.optInt("capacity")));
            insp.setText(item.optString("inspection_until").replace("null", ""));
            last.setText(item.optString("last_service").replace("null", ""));
            next.setText(item.optString("next_service").replace("null", ""));
            bay.setChecked(item.optInt("in_bay") == 1);
        }
        addButton("Save bus", 0, v -> {
            if (plate.getText().toString().trim().isEmpty()) { toast("Enter the plate number"); return; }
            try {
                JSONObject b = new JSONObject();
                b.put("action", item == null ? "create" : "update");
                if (item != null) b.put("id", item.optInt("id"));
                b.put("plate", plate.getText().toString().trim());
                b.put("model", model.getText().toString().trim());
                b.put("capacity", seats.getText().toString().trim().isEmpty() ? 24 : Integer.parseInt(seats.getText().toString().trim()));
                b.put("in_bay", bay.isChecked() ? 1 : 0);
                b.put("inspection_until", insp.getText().toString().trim());
                b.put("last_service", last.getText().toString().trim());
                b.put("next_service", next.getText().toString().trim());
                send("buses.php", b, res -> { toast("Bus saved"); finish(); });
            } catch (Exception e) { toast(e.getMessage()); }
        });
        addButton("Cancel", 1, v -> finish());
    }
}
