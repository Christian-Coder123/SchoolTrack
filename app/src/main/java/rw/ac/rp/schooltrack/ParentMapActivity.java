package rw.ac.rp.schooltrack;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class ParentMapActivity extends BaseActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable poll;
    private MapHelper maps;
    private TextView tvStatus, tvStop, tvEta, tvTime, tvAway;
    private View fill, rest;
    private JSONObject route, child;
    private JSONArray stops;
    private double busLat = Double.NaN, busLng = Double.NaN;
    private boolean active;
    private double[][] roadPath;
    private double roadDistanceM, roadDurationS;
    private String roadUpdatedAt;

    @Override protected String title() { return "Live map"; }
    @Override protected String kicker() { return "Parent app"; }
    @Override protected int navTab() { return 1; }
    @Override protected boolean syncOnResume() { return true; }

    @Override
    protected void build() {
        JSONObject snap = Snap.get(this);
        child = Snap.firstChild(snap);
        route = Snap.routeFor(snap, child);
        if (route == null) { addTo(card(), muted("No bus is linked to your child yet.")); return; }
        stops = Snap.arr(route, "stops");
        active = route.optJSONObject("trip") != null;
        JSONObject loc = route.optJSONObject("last_location");
        if (loc != null) { busLat = loc.optDouble("lat"); busLng = loc.optDouble("lng"); }

        maps = new MapHelper(this, true);
        maps.showRoute(Snap.points(stops), Snap.names(stops), Snap.stopIndex(stops, child.optInt("stop_id")));
        Api.get(this, "route_geometry.php?route_id=" + route.optInt("id"), new Api.Callback() {
            @Override public void ok(JSONObject response) {
                if (isFinishing() || maps == null) return;
                if (maps.showRoadRoute(response.optJSONArray("coordinates"))) {
                    roadPath = maps.roadPath();
                    roadDistanceM = response.optDouble("distance_m");
                    roadDurationS = response.optDouble("duration_s");
                    roadUpdatedAt = response.optString("updated_at", "");
                    update();
                }
            }
            @Override public void fail(String message, boolean offline) { }
        });
        if (!Double.isNaN(busLat)) maps.setBus(busLat, busLng);
        track(maps);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(340));
        lp.bottomMargin = dp(12);
        content.addView(maps.view(), lp);

        LinearLayout sheet = card();
        tvStatus = pill("", 0); sheet.addView(tvStatus);
        tvStop = label(""); addTo(sheet, tvStop);
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(android.view.Gravity.BOTTOM);
        tvEta = big("--"); tvTime = text("", 16, R.color.muted, true);
        tvTime.setPadding(dp(14), 0, 0, dp(6));
        line.addView(tvEta); line.addView(tvTime);
        addTo(sheet, line);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        fill = new View(this); fill.setBackgroundColor(color(R.color.lime));
        rest = new View(this); rest.setBackgroundColor(color(R.color.line));
        bar.addView(fill, new LinearLayout.LayoutParams(0, dp(10), 0.01f));
        bar.addView(rest, new LinearLayout.LayoutParams(0, dp(10), 0.99f));
        addTo(sheet, bar);
        tvAway = muted(""); addTo(sheet, tvAway);
        update();
    }

    /** Works out time, distance and stops away from the bus position and the child's stop. */
    private void update() {
        if (route == null || maps == null) return;
        double[][] pts = Snap.points(stops);
        int mine = Snap.stopIndex(stops, child.optInt("stop_id"));
        if (active && !Double.isNaN(busLat)) maps.setBus(busLat, busLng);
        String stopName = mine >= 0 ? stops.optJSONObject(mine).optString("name") : "your stop";
        tvStop.setText(("Arriving at " + stopName).toUpperCase());

        boolean hasBus = active && !Double.isNaN(busLat) && mine >= 0;
        if (!hasBus) {
            tvStatus.setText(active ? "Waiting for GPS" : "Trip not started");
            tvEta.setText("--"); tvTime.setText(""); tvAway.setText("We’ll show the bus here once the trip starts.");
            setProgress(0);
            return;
        }
        int busIdx = Geo.nearest(pts, busLat, busLng);
        double km = roadPath == null
                ? Geo.km(busLat, busLng, pts[mine][0], pts[mine][1])
                : Geo.distanceAlong(roadPath, busLat, busLng, pts[mine][0], pts[mine][1]);
        if (busIdx > mine || (busIdx == mine && km < 0.1)) {
            tvStatus.setText("Arrived"); tvEta.setText("Here"); tvTime.setText(""); tvAway.setText("The bus is at or past your stop.");
            setProgress(1);
            return;
        }
        int min = roadPath == null ? Geo.etaMinutes(km)
                : Geo.etaMinutes(km, roadDistanceM / 1000.0, roadDurationS);
        tvStatus.setText("En route");
        tvEta.setText(min + " min");
        tvTime.setText(Fmt.nowPlus(min));
        tvAway.setText(Math.max(0, mine - busIdx) + " stops away · " + String.format(java.util.Locale.US, "%.1f km", km));
        setProgress(mine == 0 ? 1 : Math.min(1.0, busIdx / (double) mine));
    }

    private void setProgress(double f) {
        f = Math.max(0.02, Math.min(1, f));
        ((LinearLayout.LayoutParams) fill.getLayoutParams()).weight = (float) f;
        ((LinearLayout.LayoutParams) rest.getLayoutParams()).weight = (float) (1 - f);
        fill.requestLayout();
    }

    @Override
    protected void onResume() {
        super.onResume();
        poll = new Runnable() {
            @Override public void run() {
                if (route != null && Net.isOnline(ParentMapActivity.this)) {
                    Api.get(ParentMapActivity.this, "live.php?route_id=" + route.optInt("id"), new Api.Callback() {
                        @Override public void ok(JSONObject r) {
                            active = r.optBoolean("active");
                            JSONObject l = r.optJSONObject("location");
                            if (l != null) { busLat = l.optDouble("lat"); busLng = l.optDouble("lng"); }
                            JSONObject road = r.optJSONObject("road_route");
                            if (road != null) {
                                String updated = road.optString("updated_at", "");
                                if (!updated.isEmpty() && !updated.equals(roadUpdatedAt)
                                        && maps.showRoadRoute(road.optJSONArray("coordinates"))) {
                                    roadUpdatedAt = updated;
                                    roadPath = maps.roadPath();
                                    roadDistanceM = road.optDouble("distance_m");
                                    roadDurationS = road.optDouble("duration_s");
                                }
                            }
                            update();
                        }
                        @Override public void fail(String m, boolean offline) { }
                    });
                }
                handler.postDelayed(this, 3000);
            }
        };
        handler.postDelayed(poll, 1500);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (poll != null) handler.removeCallbacks(poll);
    }
}
