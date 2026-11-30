package rw.ac.rp.schooltrack;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.UUID;

/**
 * The driver's trip, kept on the phone. Everything is saved locally first (outbox)
 * and sent when there is internet, so the trip works with no signal.
 */
public final class TripManager {
    private TripManager() {}

    private static LocationListener listener;
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static Runnable demoTask;
    private static double demoT = 0;
    private static double[][] demoRoadPath;
    private static JSONObject currentRoadRoute;
    private static double[][] currentRoadPath;
    private static int offRouteReadings;
    private static long lastRerouteAt;
    private static boolean reroutePending;
    private static long lastSyncTry = 0;
    public static double lastLat = Double.NaN, lastLng = Double.NaN;

    private static SharedPreferences p(Context c) { return c.getApplicationContext().getSharedPreferences("trip", Context.MODE_PRIVATE); }

    // ---- state ----
    public static boolean active(Context c) { return p(c).getString("uuid", null) != null; }
    public static String uuid(Context c) { return p(c).getString("uuid", null); }
    public static String startedAt(Context c) { return p(c).getString("started_at", ""); }
    public static int stopIndex(Context c) { return p(c).getInt("stop", 0); }
    public static JSONArray roadCoordinates() { return currentRoadRoute == null ? null : currentRoadRoute.optJSONArray("coordinates"); }

    /** Save the active planned path for off-route checks and the driver's map. */
    public static void setRoadRoute(JSONObject route) {
        JSONArray coords = route == null ? null : route.optJSONArray("coordinates");
        if (coords == null || coords.length() < 2) return;
        double[][] path = new double[coords.length()][2];
        for (int i = 0; i < coords.length(); i++) {
            JSONArray point = coords.optJSONArray(i);
            if (point == null || point.length() < 2) return;
            path[i][0] = point.optDouble(1, Double.NaN);
            path[i][1] = point.optDouble(0, Double.NaN);
            if (Double.isNaN(path[i][0]) || Double.isNaN(path[i][1])) return;
        }
        currentRoadRoute = route;
        currentRoadPath = path;
    }
    public static boolean demo(Context c) { return p(c).getBoolean("demo", false); }
    public static boolean hasLocationPermission(Context c) {
        return ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public static void setDemo(Context c, boolean on) {
        p(c).edit().putBoolean("demo", on).apply();
        if (active(c)) startLocation(c);
    }

    public static void start(Context c) {
        String id = UUID.randomUUID().toString();
        String now = Db.now();
        currentRoadRoute = null;
        currentRoadPath = null;
        offRouteReadings = 0;
        lastRerouteAt = 0;
        reroutePending = false;
        p(c).edit().putString("uuid", id).putString("started_at", now).putInt("stop", 0).putString("boarded", "[]").apply();
        try {
            JSONObject t = new JSONObject().put("uuid", id).put("started_at", now);
            Db.get(c).enqueue("trip", t);
        } catch (Exception ignored) { }
        startLocation(c);
        trySync(c, true);
    }

    /** Ends the trip, keeps a small summary for the "Trip complete" screen. */
    public static void end(Context c, int studentsTotal) {
        String id = uuid(c);
        if (id == null) return;
        String now = Db.now();
        p(c).edit().putString("last_start", startedAt(c)).putString("last_end", now)
                .putInt("last_boarded", boardedCount(c)).putInt("last_total", studentsTotal)
                .putInt("last_stops", stopIndex(c) + 1).apply();
        try {
            JSONObject t = new JSONObject().put("uuid", id).put("started_at", startedAt(c)).put("ended_at", now);
            Db.get(c).enqueue("trip", t);
        } catch (Exception ignored) { }
        p(c).edit().remove("uuid").remove("boarded").remove("stop").apply();
        stopLocation(c);
        trySync(c, true);
    }

    public static SharedPreferences summary(Context c) { return p(c); }

    public static void advanceStop(Context c) { p(c).edit().putInt("stop", stopIndex(c) + 1).apply(); }

    // ---- students on board ----
    private static JSONArray boarded(Context c) {
        try { return new JSONArray(p(c).getString("boarded", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    public static boolean isBoarded(Context c, int studentId) {
        JSONArray a = boarded(c);
        for (int i = 0; i < a.length(); i++) if (a.optInt(i) == studentId) return true;
        return false;
    }
    public static int boardedCount(Context c) { return boarded(c).length(); }

    public static void toggleBoarded(Context c, int studentId) {
        if (!active(c)) return;
        boolean now = !isBoarded(c, studentId);
        JSONArray old = boarded(c), neu = new JSONArray();
        for (int i = 0; i < old.length(); i++) if (old.optInt(i) != studentId) neu.put(old.optInt(i));
        if (now) neu.put(studentId);
        p(c).edit().putString("boarded", neu.toString()).apply();
        try {
            JSONObject b = new JSONObject().put("trip_uuid", uuid(c)).put("student_id", studentId).put("boarded", now ? 1 : 0).put("at", Db.now());
            Db.get(c).enqueue("boarding", b);
        } catch (Exception ignored) { }
        trySync(c, true);
    }

    // ---- alerts (delay, sos) ----
    public static void alert(Context c, String type, String message) {
        try {
            JSONObject a = new JSONObject().put("trip_uuid", uuid(c) == null ? "" : uuid(c)).put("type", type).put("message", message).put("at", Db.now());
            Db.get(c).enqueue("alert", a);
        } catch (Exception ignored) { }
        trySync(c, true);
    }

    // ---- GPS ----
    private static void record(Context c, double lat, double lng) {
        lastLat = lat; lastLng = lng;
        if (!active(c)) return;
        try {
            JSONObject l = new JSONObject().put("trip_uuid", uuid(c)).put("lat", lat).put("lng", lng).put("recorded_at", Db.now());
            Db.get(c).enqueue("location", l);
        } catch (Exception ignored) { }
        trySync(c, false);
        checkForAutomaticReroute(c, lat, lng);
    }

    private static void checkForAutomaticReroute(Context c, double lat, double lng) {
        if (!active(c) || currentRoadPath == null || reroutePending) return;
        if (Geo.distanceToPathKm(currentRoadPath, lat, lng) <= 0.1) {
            offRouteReadings = 0;
            return;
        }
        if (++offRouteReadings < 3) return;
        long now = System.currentTimeMillis();
        if (now - lastRerouteAt < 60000) { offRouteReadings = 0; return; }
        JSONObject assigned = Snap.get(c).optJSONObject("route");
        if (assigned == null || assigned.optInt("id") <= 0) return;
        try {
            JSONObject body = new JSONObject().put("route_id", assigned.optInt("id"))
                    .put("lat", lat).put("lng", lng).put("next_seq", stopIndex(c) + 1);
            reroutePending = true;
            offRouteReadings = 0;
            lastRerouteAt = now;
            Api.post(c, "reroute.php", body, new Api.Callback() {
                @Override public void ok(JSONObject response) {
                    reroutePending = false;
                    if (active(c)) setRoadRoute(response);
                }
                @Override public void fail(String message, boolean offline) { reroutePending = false; }
            });
        } catch (Exception ignored) { reroutePending = false; }
    }

    /** Sends demo positions at the simulation rate; real GPS sync remains rate limited. */
    private static void trySync(Context c, boolean force) {
        long now = System.currentTimeMillis();
        long interval = demo(c) ? 2500 : 15000;
        if (!force && now - lastSyncTry < interval) return;
        lastSyncTry = now;
        SyncManager.sync(c, null);
    }

    public static void startLocation(final Context ctx) {
        final Context c = ctx.getApplicationContext();
        stopLocation(c);
        if (demo(c)) { startDemo(c); return; }
        if (!hasLocationPermission(c)) return;
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return;
        listener = new LocationListener() {
            @Override public void onLocationChanged(Location l) { record(c, l.getLatitude(), l.getLongitude()); }
            @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
            @Override public void onProviderEnabled(String provider) { }
            @Override public void onProviderDisabled(String provider) { }
        };
        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER))
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 5, listener);
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000, 5, listener);
        } catch (SecurityException ignored) { }
    }

    /** Pretend GPS for testing without driving: moves the bus along the saved stops every 3 seconds. */
    private static void startDemo(final Context c) {
        demoT = 0;
        demoRoadPath = null;
        JSONObject assignedRoute = Snap.get(c).optJSONObject("route");
        int routeId = assignedRoute == null ? 0 : assignedRoute.optInt("id");
        if (routeId > 0) {
            Api.get(c, "route_geometry.php?route_id=" + routeId, new Api.Callback() {
                @Override public void ok(JSONObject response) {
                    JSONArray coordinates = response.optJSONArray("coordinates");
                    if (coordinates == null) return;
                    double[][] path = new double[coordinates.length()][2];
                    for (int i = 0; i < coordinates.length(); i++) {
                        JSONArray point = coordinates.optJSONArray(i);
                        if (point == null || point.length() < 2) return;
                        path[i][0] = point.optDouble(1, Double.NaN);
                        path[i][1] = point.optDouble(0, Double.NaN);
                    }
                    if (path.length >= 2) demoRoadPath = path;
                }
                @Override public void fail(String message, boolean offline) { }
            });
        }
        demoTask = new Runnable() {
            @Override public void run() {
                if (!active(c)) return;
                JSONObject route = Snap.get(c).optJSONObject("route");
                double[][] pts = Snap.points(Snap.arr(route, "stops"));
                if (pts.length > 0) {
                    double[] pos = demoRoadPath != null
                            ? Geo.alongDistance(demoRoadPath, Math.min(1, demoT))
                            : Geo.along(pts, Math.min(1, demoT));
                    record(c, pos[0], pos[1]);
                    demoT += 0.03;
                }
                handler.postDelayed(this, 3000);
            }
        };
        handler.post(demoTask);
    }

    public static void stopLocation(Context c) {
        if (demoTask != null) { handler.removeCallbacks(demoTask); demoTask = null; }
        if (listener != null) {
            LocationManager lm = (LocationManager) c.getApplicationContext().getSystemService(Context.LOCATION_SERVICE);
            if (lm != null) { try { lm.removeUpdates(listener); } catch (SecurityException ignored) { } }
            listener = null;
        }
    }

    public static void stopAll(Context c) {
        stopLocation(c);
        p(c).edit().clear().apply();
    }
}
