package rw.ac.rp.schooltrack;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

/** Reads the saved snapshot (works with no internet). */
public final class Snap {
    private Snap() {}

    public static JSONObject get(Context c) {
        String j = Db.get(c).getCache("snapshot");
        try { return j == null ? new JSONObject() : new JSONObject(j); }
        catch (Exception e) { return new JSONObject(); }
    }

    public static JSONArray arr(JSONObject o, String k) {
        JSONArray a = o == null ? null : o.optJSONArray(k);
        return a == null ? new JSONArray() : a;
    }

    public static JSONObject firstChild(JSONObject snap) { return arr(snap, "children").optJSONObject(0); }

    public static JSONObject routeFor(JSONObject snap, JSONObject child) {
        if (child == null) return null;
        JSONArray rs = arr(snap, "routes");
        for (int i = 0; i < rs.length(); i++)
            if (rs.optJSONObject(i).optInt("id") == child.optInt("route_id")) return rs.optJSONObject(i);
        return null;
    }

    public static double[][] points(JSONArray stops) {
        double[][] p = new double[stops.length()][];
        for (int i = 0; i < p.length; i++)
            p[i] = new double[]{stops.optJSONObject(i).optDouble("lat"), stops.optJSONObject(i).optDouble("lng")};
        return p;
    }

    public static String[] names(JSONArray stops) {
        String[] n = new String[stops.length()];
        for (int i = 0; i < n.length; i++) n[i] = stops.optJSONObject(i).optString("name");
        return n;
    }

    public static int stopIndex(JSONArray stops, int stopId) {
        for (int i = 0; i < stops.length(); i++) if (stops.optJSONObject(i).optInt("id") == stopId) return i;
        return -1;
    }
}
