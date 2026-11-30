package rw.ac.rp.schooltrack;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.app.ActivityCompat;

import org.json.JSONArray;
import org.json.JSONObject;

public class DriverRouteActivity extends BaseActivity {
    @Override protected String title() {
        JSONObject r = Snap.get(this).optJSONObject("route");
        return r == null ? "Route" : r.optString("name");
    }
    @Override protected String kicker() { return "Driver app"; }
    @Override protected int navTab() { return 0; }
    @Override protected boolean syncOnResume() { return true; }

    @Override
    protected void build() {
        JSONObject snap = Snap.get(this);
        JSONObject route = snap.optJSONObject("route");
        if (route == null) {
            LinearLayout c = card();
            addTo(c, heading("No route assigned"));
            addTo(c, muted("Ask the school office to assign you a route, then connect to the internet to download it."));
            return;
        }
        JSONArray stops = Snap.arr(route, "stops");
        JSONArray students = Snap.arr(snap, "students");
        add(muted(route.optString("school") + " · " + Fmt.today()));

        if (!TripManager.active(this)) {
            LinearLayout c = card();
            addTo(c, label("Today"));
            addTo(c, heading(route.optString("name")));
            kv(c, "Bus", route.optString("plate"));
            kv(c, "Stops", String.valueOf(stops.length()));
            kv(c, "Students", String.valueOf(students.length()));
            addMap(c, stops, Double.NaN, Double.NaN);
            addButton("Start trip", 0, v -> startTrip());
            add(muted("Works offline: check-ins and GPS are saved on this phone and sent later."));
            return;
        }

        int idx = Math.max(0, Math.min(TripManager.stopIndex(this), stops.length() - 1));
        JSONObject stop = stops.optJSONObject(idx);
        int stopId = stop.optInt("id");
        int here = 0;
        for (int i = 0; i < students.length(); i++) if (students.optJSONObject(i).optInt("stop_id") == stopId) here++;

        LinearLayout dark = card(R.drawable.bg_dark_card);
        TextView k = text("NEXT STOP", 12, R.color.green_soft, true);
        dark.addView(k);
        addTo(dark, text(stop.optString("name"), 24, R.color.white, true));
        addTo(dark, text(here + " students · scheduled " + Fmt.hm12(stop.optString("scheduled_time")), 14, R.color.green_soft, false));
        addMap(dark, stops, TripManager.lastLat, TripManager.lastLng);

        LinearLayout stats = new LinearLayout(this);
        String[][] st = {{"Next stop", Fmt.hm12(stop.optString("scheduled_time"))}, {"Stops left", String.valueOf(stops.length() - idx - 1)}, {"On board", String.valueOf(TripManager.boardedCount(this))}};
        for (String[] s : st) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.addView(text(s[0], 12, R.color.green_soft, false));
            cell.addView(text(s[1], 16, R.color.white, true));
            stats.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        addTo(dark, stats);

        int pending = Db.get(this).pendingCount();
        LinearLayout box = card();
        LinearLayout head = new LinearLayout(this);
        head.addView(text("Stop " + (idx + 1) + " of " + stops.length() + " · Student check-in", 15, R.color.ink, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(pill(pending == 0 ? "Synced" : "Saved offline", pending == 0 ? 0 : 1));
        box.addView(head);
        if (here == 0) addTo(box, muted("No students at this stop."));
        for (int i = 0; i < students.length(); i++) {
            JSONObject s = students.optJSONObject(i);
            if (s.optInt("stop_id") != stopId) continue;
            addCheckRow(box, s);
        }
        final boolean last = idx >= stops.length() - 1;
        addButton(last ? "Finish trip" : "Arrived · go to next stop", 0, v -> {
            if (last) { TripManager.end(this, students.length()); go(TripCompleteActivity.class); }
            else TripManager.advanceStop(this);
            rebuild();
        });
        addButton("Report delay or emergency", 1, v -> { go(DriverAlertsActivity.class); finish(); });
    }

    /** A student with a tick box. Used here and on the Riders screen. */
    void addCheckRow(LinearLayout parent, JSONObject s) {
        final int id = s.optInt("id");
        boolean on = TripManager.isBoarded(this, id);
        TextView tick = text(on ? "✓" : "", 18, R.color.white, true);
        tick.setGravity(android.view.Gravity.CENTER);
        tick.setBackgroundResource(on ? R.drawable.bg_dark_card : R.drawable.bg_field);
        tick.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        tick.setOnClickListener(v -> { TripManager.toggleBoarded(this, id); rebuild(); });
        row(parent, Fmt.initials(s.optString("full_name")), s.optString("full_name"), on ? "Boarded" : "Waiting at this stop", tick);
    }

    private MapHelper routeMap;
    private String drawnRoadGeometry;

    private void addMap(LinearLayout parent, JSONArray stops, double lat, double lng) {
        routeMap = new MapHelper(this, true);
        routeMap.showRoute(Snap.points(stops), Snap.names(stops), -1);
        loadRoadRoute(routeMap, Snap.get(this).optJSONObject("route").optInt("id"));
        routeMap.setBus(lat, lng);
        track(routeMap);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(170));
        lp.topMargin = dp(10);
        parent.addView(routeMap.view(), lp);
    }

    private final android.os.Handler busHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable busTask = new Runnable() {
        @Override public void run() {
            if (routeMap != null && TripManager.active(DriverRouteActivity.this)) {
                routeMap.setBus(TripManager.lastLat, TripManager.lastLng);
                JSONArray coordinates = TripManager.roadCoordinates();
                if (coordinates != null && !coordinates.toString().equals(drawnRoadGeometry)) {
                    if (routeMap.showRoadRoute(coordinates)) drawnRoadGeometry = coordinates.toString();
                }
            }
            busHandler.postDelayed(this, 3000);
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        busHandler.postDelayed(busTask, 2000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        busHandler.removeCallbacks(busTask);
    }

    private void startTrip() {
        if (TripManager.demo(this) || TripManager.hasLocationPermission(this)) { TripManager.start(this); rebuild(); return; }
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 7);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == 7) {
            if (results.length == 0 || results[0] != PackageManager.PERMISSION_GRANTED)
                toast("Location is off. The trip starts, but the bus position will not be shared.");
            TripManager.start(this);
            rebuild();
        }
    }
}
