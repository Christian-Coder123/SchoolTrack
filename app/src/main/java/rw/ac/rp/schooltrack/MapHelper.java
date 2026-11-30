package rw.ac.rp.schooltrack;

import android.content.Context;
import android.animation.ValueAnimator;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewOutlineProvider;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/**
 * A real OpenStreetMap (osmdroid). Draws the route line, the stops and the bus.
 * Without internet the street tiles are blank (or cached), but the route and bus still show.
 */
public class MapHelper {
    private final Context ctx;
    private final MapView map;
    private final List<GeoPoint> fitPoints = new ArrayList<>();
    private Marker bus;
    private Polyline routeLine;
    private ValueAnimator busAnimator;
    private List<GeoPoint> roadPoints = new ArrayList<>();
    private double targetLat = Double.NaN, targetLng = Double.NaN;
    private boolean busCounted = false;

    public MapHelper(Context c, boolean interactive) {
        ctx = c;
        map = new MapView(c);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(interactive);
        map.getZoomController().setVisibility(interactive
                ? CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT : CustomZoomButtonsController.Visibility.NEVER);
        if (interactive) {
            // let the map move under the finger instead of the page scrolling
            map.setOnTouchListener((v, e) -> { v.getParent().requestDisallowInterceptTouchEvent(true); return false; });
        }
        final float radius = dp(16);
        map.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius); }
        });
        map.setClipToOutline(true);
        map.getController().setZoom(14.0);
        map.getController().setCenter(new GeoPoint(-2.5967, 29.739)); // Huye, until we have points
    }

    public View view() { return map; }
    public void resume() { map.onResume(); }
    public void pause() { map.onPause(); }
    public void detach() { map.onDetach(); }

    private float dp(float v) { return v * ctx.getResources().getDisplayMetrics().density; }
    private int col(int res) { return ctx.getResources().getColor(res); }

    private Marker dot(GeoPoint p, String title, int fill, int stroke, int sizeDp) {
        Marker m = new Marker(map);
        m.setPosition(p);
        m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        g.setStroke((int) dp(3), stroke);
        g.setSize((int) dp(sizeDp), (int) dp(sizeDp));
        m.setIcon(g);
        if (title != null) m.setTitle(title);
        return m;
    }

    private static boolean valid(double lat, double lng) {
        return !Double.isNaN(lat) && !Double.isNaN(lng) && !(lat == 0 && lng == 0);
    }

    /** Draw the route line and its stops. mine = index of the parent's stop (or -1). */
    public void showRoute(double[][] pts, String[] names, int mine) {
        List<GeoPoint> line = new ArrayList<>();
        for (double[] p : pts) if (valid(p[0], p[1])) line.add(new GeoPoint(p[0], p[1]));
        if (line.size() >= 2) {
            routeLine = new Polyline();
            routeLine.setPoints(line);
            routeLine.getOutlinePaint().setColor(col(R.color.green));
            routeLine.getOutlinePaint().setStrokeWidth(dp(5));
            map.getOverlays().add(routeLine);
        }
        for (int i = 0; i < pts.length; i++) {
            if (!valid(pts[i][0], pts[i][1])) continue;
            boolean me = i == mine;
            Marker m = dot(new GeoPoint(pts[i][0], pts[i][1]), i < names.length ? names[i] : null,
                    me ? col(R.color.lime) : 0xFFFFFFFF, col(R.color.green), me ? 20 : 14);
            map.getOverlays().add(m);
        }
        fitPoints.addAll(line);
        fit();
    }

    /** Replace the stop-to-stop sketch with road geometry returned by the routing API. */
    public boolean showRoadRoute(JSONArray coordinates) {
        if (coordinates == null || coordinates.length() < 2 || routeLine == null) return false;
        List<GeoPoint> points = new ArrayList<>();
        for (int i = 0; i < coordinates.length(); i++) {
            JSONArray c = coordinates.optJSONArray(i);
            if (c == null || c.length() < 2) continue;
            double lng = c.optDouble(0, Double.NaN), lat = c.optDouble(1, Double.NaN);
            if (valid(lat, lng)) points.add(new GeoPoint(lat, lng));
        }
        if (points.size() < 2) return false;
        roadPoints = points;
        // osmdroid's Polyline cannot reliably be given a second point list on this version.
        // Replace the overlay instead of calling setPoints() again (which crashes on-device).
        map.getOverlays().remove(routeLine);
        routeLine = new Polyline();
        routeLine.setPoints(points);
        routeLine.getOutlinePaint().setColor(col(R.color.green));
        routeLine.getOutlinePaint().setStrokeWidth(dp(5));
        map.getOverlays().add(routeLine);
        fitPoints.addAll(points);
        fit();
        map.invalidate();
        return true;
    }

    public double[][] roadPath() {
        double[][] out = new double[roadPoints.size()][2];
        for (int i = 0; i < roadPoints.size(); i++) {
            out[i][0] = roadPoints.get(i).getLatitude();
            out[i][1] = roadPoints.get(i).getLongitude();
        }
        return out;
    }

    /** Move (or create) the bus marker. */
    public void setBus(double lat, double lng) {
        if (!valid(lat, lng)) return;
        GeoPoint p = new GeoPoint(lat, lng);
        if (bus == null) {
            bus = new Marker(map);
            bus.setPosition(p);
            bus.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            bus.setIcon(ctx.getDrawable(R.drawable.ic_car_marker));
            bus.setTitle("Bus");
            map.getOverlays().add(bus);
            targetLat = lat; targetLng = lng;
        } else {
            if (!Double.isNaN(targetLat) && Geo.km(targetLat, targetLng, lat, lng) < 0.001) return;
            GeoPoint from = bus.getPosition();
            if (busAnimator != null) busAnimator.cancel();
            targetLat = lat; targetLng = lng;
            if (from == null || Geo.km(from.getLatitude(), from.getLongitude(), lat, lng) > 2.0) {
                bus.setPosition(p);
            } else if (Geo.km(from.getLatitude(), from.getLongitude(), lat, lng) > 0.001) {
                float bearing = (float) Math.toDegrees(Math.atan2(lng - from.getLongitude(), lat - from.getLatitude()));
                bus.setRotation(bearing);
                busAnimator = ValueAnimator.ofFloat(0f, 1f);
                busAnimator.setDuration(2800);
                busAnimator.addUpdateListener(a -> {
                    float t = (float) a.getAnimatedValue();
                    bus.setPosition(new GeoPoint(from.getLatitude() + (lat - from.getLatitude()) * t,
                            from.getLongitude() + (lng - from.getLongitude()) * t));
                    map.invalidate();
                });
                busAnimator.start();
            }
        }
        if (!busCounted) { busCounted = true; fitPoints.add(p); fit(); }
        map.invalidate();
    }

    /** Admin fleet map: one marker per bus on a trip. */
    public void addBus(String label, double lat, double lng, boolean late) {
        if (!valid(lat, lng)) return;
        GeoPoint p = new GeoPoint(lat, lng);
        map.getOverlays().add(dot(p, label, col(late ? R.color.amber : R.color.lime), col(R.color.green), 26));
        fitPoints.add(p);
        map.invalidate();
    }

    public void fit() {
        if (fitPoints.isEmpty()) return;
        final BoundingBox box = BoundingBox.fromGeoPoints(fitPoints);
        if (fitPoints.size() == 1 || (box.getLatitudeSpan() < 1e-4 && box.getLongitudeSpan() < 1e-4)) {
            map.getController().setZoom(16.0);
            map.getController().setCenter(fitPoints.get(0));
            return;
        }
        final int pad = (int) dp(40);
        if (map.getWidth() > 0) map.zoomToBoundingBox(box, false, pad);
        else map.addOnFirstLayoutListener((v, l, t, r, b) -> map.zoomToBoundingBox(box, false, pad));
    }
}

