package rw.ac.rp.schooltrack;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The phone's own SQLite database (used by Parent and Driver; Admin is online only).
 *  - cache  : the last snapshot from the server, so screens work offline
 *  - outbox : changes made offline (trip, location, boarding, alert, absence) waiting to be synced
 */
public class Db extends SQLiteOpenHelper {
    private static Db instance;

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    private Db(Context c) { super(c, "schooltrack.db", null, 1); }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE cache (k TEXT PRIMARY KEY, json TEXT NOT NULL, saved_at TEXT NOT NULL)");
        db.execSQL("CREATE TABLE outbox (id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, payload TEXT NOT NULL, created_at TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        db.execSQL("DROP TABLE IF EXISTS cache");
        db.execSQL("DROP TABLE IF EXISTS outbox");
        onCreate(db);
    }

    public static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
    }

    // ---- cache ----
    public synchronized void putCache(String key, String json) {
        ContentValues v = new ContentValues();
        v.put("k", key); v.put("json", json); v.put("saved_at", now());
        getWritableDatabase().insertWithOnConflict("cache", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public synchronized String getCache(String key) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT json FROM cache WHERE k = ?", new String[]{key})) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    public synchronized String cacheSavedAt(String key) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT saved_at FROM cache WHERE k = ?", new String[]{key})) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    // ---- outbox ----
    public static class Row {
        public long id;
        public String kind;
        public JSONObject payload;
    }

    /** kind: trip | location | boarding | alert | absence. Adds a "uuid" if the payload has none. */
    public synchronized void enqueue(String kind, JSONObject payload) {
        try {
            if (!payload.has("uuid")) payload.put("uuid", UUID.randomUUID().toString());
        } catch (JSONException ignored) { }
        ContentValues v = new ContentValues();
        v.put("kind", kind); v.put("payload", payload.toString()); v.put("created_at", now());
        getWritableDatabase().insert("outbox", null, v);
    }

    public synchronized List<Row> pending(int limit) {
        List<Row> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id, kind, payload FROM outbox ORDER BY id LIMIT " + limit, null)) {
            while (c.moveToNext()) {
                try {
                    Row r = new Row();
                    r.id = c.getLong(0); r.kind = c.getString(1); r.payload = new JSONObject(c.getString(2));
                    list.add(r);
                } catch (JSONException ignored) { }
            }
        }
        return list;
    }

    public synchronized int pendingCount() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM outbox", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public synchronized void deleteRows(List<Long> ids) {
        SQLiteDatabase db = getWritableDatabase();
        for (long id : ids) db.delete("outbox", "id = ?", new String[]{String.valueOf(id)});
    }

    public synchronized void wipe() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("cache", null, null);
        db.delete("outbox", null, null);
    }
}
