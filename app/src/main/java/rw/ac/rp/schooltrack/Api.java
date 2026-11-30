package rw.ac.rp.schooltrack;

import android.content.Context;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** One place for every call to the PHP backend (Volley). Adds the login token automatically. */
public final class Api {
    private Api() {}

    public interface Callback {
        void ok(JSONObject response);
        /** offline = true when the server could not be reached at all */
        void fail(String message, boolean offline);
    }

    private static RequestQueue queue;

    private static synchronized RequestQueue queue(Context c) {
        if (queue == null) queue = Volley.newRequestQueue(c.getApplicationContext());
        return queue;
    }

    public static void get(Context c, String path, Callback cb) { call(c, Request.Method.GET, path, null, cb); }
    public static void post(Context c, String path, JSONObject body, Callback cb) { call(c, Request.Method.POST, path, body, cb); }

    private static void call(final Context c, int method, String path, JSONObject body, final Callback cb) {
        JsonObjectRequest r = new JsonObjectRequest(method, Config.BASE_URL + path, body,
                response -> cb.ok(response),
                error -> {
                    String msg = "No connection to the server";
                    boolean offline = true;
                    if (error.networkResponse != null) {
                        offline = false;
                        msg = "Something went wrong (" + error.networkResponse.statusCode + ")";
                        try {
                            JSONObject j = new JSONObject(new String(error.networkResponse.data, "UTF-8"));
                            msg = j.optString("error", msg);
                        } catch (Exception ignored) { }
                    }
                    cb.fail(msg, offline);
                }) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> h = new HashMap<>();
                String t = Session.token(c);
                if (t != null) h.put("Authorization", "Bearer " + t);
                return h;
            }
        };
        r.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        queue(c).add(r);
    }
}
