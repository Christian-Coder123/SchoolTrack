package rw.ac.rp.schooltrack;

/** Plain Java maths for the map and arrival times (no Android code, so it can be unit tested). */
public final class Geo {
    private Geo() {}

    public static double km(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1), dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Minutes to cover a distance at about 20 km/h (a school bus in town). At least 1. */
    public static int etaMinutes(double km) {
        return (int) Math.max(1, Math.round(km / 0.33));
    }

    /** Scale the routing service's full-route time estimate to a remaining road distance. */
    public static int etaMinutes(double remainingKm, double fullRouteKm, double fullRouteSeconds) {
        if (fullRouteKm <= 0 || fullRouteSeconds <= 0) return etaMinutes(remainingKm);
        return (int) Math.max(1, Math.round((remainingKm / fullRouteKm) * fullRouteSeconds / 60.0));
    }

    /** Index of the stop closest to the bus. pts[i] = {lat, lng}. Returns -1 if there are no stops. */
    public static int nearest(double[][] pts, double lat, double lng) {
        int best = -1;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < pts.length; i++) {
            double d = km(lat, lng, pts[i][0], pts[i][1]);
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }

    /** Approximate road distance between the nearest points on an ordered routing polyline. */
    public static double distanceAlong(double[][] path, double lat1, double lng1, double lat2, double lng2) {
        if (path == null || path.length < 2) return km(lat1, lng1, lat2, lng2);
        int a = nearest(path, lat1, lng1), b = nearest(path, lat2, lng2);
        if (a < 0 || b < 0) return km(lat1, lng1, lat2, lng2);
        double distance = 0;
        for (int i = Math.min(a, b); i < Math.max(a, b); i++)
            distance += km(path[i][0], path[i][1], path[i + 1][0], path[i + 1][1]);
        return distance;
    }

    /** Distance from a GPS point to the nearest segment of an ordered route polyline. */
    public static double distanceToPathKm(double[][] path, double lat, double lng) {
        if (path == null || path.length < 2) return Double.POSITIVE_INFINITY;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < path.length - 1; i++) {
            double meanLat = Math.toRadians((path[i][0] + path[i + 1][0] + lat) / 3.0);
            double cos = Math.cos(meanLat);
            double ax = (path[i][1] - lng) * cos, ay = path[i][0] - lat;
            double bx = (path[i + 1][1] - lng) * cos, by = path[i + 1][0] - lat;
            double dx = bx - ax, dy = by - ay;
            double denom = dx * dx + dy * dy;
            double t = denom == 0 ? 0 : Math.max(0, Math.min(1, -(ax * dx + ay * dy) / denom));
            double nearLat = lat + ay + t * dy;
            double nearLng = lng + (ax + t * dx) / cos;
            best = Math.min(best, km(lat, lng, nearLat, nearLng));
        }
        return best;
    }

    /** Point along the route: t from 0 (first stop) to 1 (last stop). Used by the demo GPS. */
    public static double[] along(double[][] pts, double t) {
        if (pts.length == 0) return new double[]{0, 0};
        if (pts.length == 1 || t <= 0) return pts[0];
        if (t >= 1) return pts[pts.length - 1];
        double pos = t * (pts.length - 1);
        int i = (int) Math.floor(pos);
        double f = pos - i;
        return new double[]{pts[i][0] + (pts[i + 1][0] - pts[i][0]) * f, pts[i][1] + (pts[i + 1][1] - pts[i][1]) * f};
    }

    /** Interpolate by travelled distance so demo movement is steady along a routed polyline. */
    public static double[] alongDistance(double[][] pts, double t) {
        if (pts.length < 2 || t <= 0) return pts.length == 0 ? new double[]{0, 0} : pts[0];
        if (t >= 1) return pts[pts.length - 1];
        double total = 0;
        for (int i = 0; i < pts.length - 1; i++) total += km(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1]);
        if (total <= 0) return pts[0];
        double wanted = total * t, passed = 0;
        for (int i = 0; i < pts.length - 1; i++) {
            double segment = km(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1]);
            if (passed + segment >= wanted && segment > 0) {
                double f = (wanted - passed) / segment;
                return new double[]{pts[i][0] + (pts[i + 1][0] - pts[i][0]) * f,
                        pts[i][1] + (pts[i + 1][1] - pts[i][1]) * f};
            }
            passed += segment;
        }
        return pts[pts.length - 1];
    }
}
