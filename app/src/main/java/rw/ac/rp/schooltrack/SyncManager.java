package rw.ac.rp.schooltrack;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Offline-first sync for Parent and Driver:
 *   1. push everything waiting in the outbox (sync.php)
 *   2. pull a fresh snapshot (snapshot.php) and save it in the local cache
 * Safe to call many times: the server ignores items it already has.
 */
public final class SyncManager {
    private SyncManager() {}

    public interface Done { void run(boolean ok, String message); }

    private static boolean busy = false;

    private static synchronized boolean begin() {
        if (busy) return false;
        busy = true;
        return true;
    }

    private static synchronized void end() { busy = false; }

    private static void finish(Done d, boolean ok, String msg) { if (d != null) d.run(ok, msg); }

    public static void sync(Context ctx, final Done done) {
        final Context c = ctx.getApplicationContext();
        String role = Session.role(c);
        if (role == null || "admin".equals(role)) { finish(done, false, "Admin works online only"); return; }
        if (!Net.isOnline(c)) { finish(done, false, "Offline. Your changes will sync when you reconnect."); return; }
        if (!begin()) { finish(done, false, "Sync already running"); return; }

        final List<Db.Row> rows = Db.get(c).pending(400);
        if (rows.isEmpty()) { pull(c, done); return; }

        JSONObject body = new JSONObject();
        final List<Long> ids = new ArrayList<>();
        try {
            for (Db.Row r : rows) {
                String key = r.kind + "s"; // trip -> trips, boarding -> boardings ...
                JSONArray arr = body.optJSONArray(key);
                if (arr == null) { arr = new JSONArray(); body.put(key, arr); }
                arr.put(r.payload);
                ids.add(r.id);
            }
        } catch (JSONException e) { end(); finish(done, false, "Could not prepare the data"); return; }

        Api.post(c, "sync.php", body, new Api.Callback() {
            @Override public void ok(JSONObject r) {
                Db.get(c).deleteRows(ids);   // the server has them now
                pull(c, done);
            }
            @Override public void fail(String message, boolean offline) {
                end();
                finish(done, false, offline ? "Offline. Your changes will sync when you reconnect." : message);
            }
        });
    }

    private static void pull(final Context c, final Done done) {
        Api.get(c, "snapshot.php", new Api.Callback() {
            @Override public void ok(JSONObject r) {
                Db.get(c).putCache("snapshot", r.toString());
                JSONObject user = r.optJSONObject("user");
                if (user != null && user.has("must_change_password"))
                    Session.setMustChangePassword(c, user.optBoolean("must_change_password"));
                end();
                finish(done, true, "Synced");
            }
            @Override public void fail(String message, boolean offline) {
                end();
                finish(done, false, message);
            }
        });
    }
}
