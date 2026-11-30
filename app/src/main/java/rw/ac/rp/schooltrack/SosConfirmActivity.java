package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.net.Uri;
import android.widget.LinearLayout;

import org.json.JSONObject;

public class SosConfirmActivity extends BaseActivity {
    @Override protected String title() { return "Emergency assistance"; }
    @Override protected boolean showBack() { return true; }

    @Override
    protected void build() {
        JSONObject route = Snap.get(this).optJSONObject("route");
        final String plate = route == null ? "-" : route.optString("plate");
        final String where = Double.isNaN(TripManager.lastLat) ? "not available yet"
                : String.format(java.util.Locale.US, "%.5f, %.5f", TripManager.lastLat, TripManager.lastLng);
        final int onBoard = TripManager.boardedCount(this);

        add(heading("Send an SOS alert?"));
        add(muted("Use only for a safety emergency. This alerts the school transport team with your last recorded location."));
        LinearLayout c = card();
        addTo(c, pill(Net.isOnline(this) ? "Ready to send" : "Offline: will send when connected", Net.isOnline(this) ? 2 : 1));
        kv(c, "Driver", Session.name(this));
        kv(c, "Route / bus", (route == null ? "-" : route.optString("name")) + " · " + plate);
        kv(c, "Last location", where);
        kv(c, "Students on board", String.valueOf(onBoard));
        add(muted("Stop in a safe place. For immediate danger, call local emergency services first."));
        addButton("Call emergency services (112)", 1, v -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))));
        addButton("Confirm & send SOS", 4, v -> {
            TripManager.alert(this, "sos", "SOS from " + Session.name(this) + " · bus " + plate + " · location " + where + " · " + onBoard + " students on board");
            toast(Net.isOnline(this) ? "SOS sent to the school" : "SOS saved. It is sent the moment you are online.");
            finish();
        });
        addButton("Cancel · return to route", 1, v -> finish());
    }
}
