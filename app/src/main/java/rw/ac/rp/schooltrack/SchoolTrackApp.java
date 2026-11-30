package rw.ac.rp.schooltrack;

import android.app.Application;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Handler;
import android.os.Looper;

import org.osmdroid.config.Configuration;

import java.io.File;

/** Starts a sync by itself whenever the phone gets internet back. */
public class SchoolTrackApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // OpenStreetMap needs a user agent; keep its tile cache inside the app (no storage permission)
        Configuration.getInstance().setUserAgentValue(getPackageName());
        File base = new File(getFilesDir(), "osmdroid");
        Configuration.getInstance().setOsmdroidBasePath(base);
        Configuration.getInstance().setOsmdroidTileCache(new File(base, "tiles"));
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm == null) return;
        cm.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (Session.isLoggedIn(SchoolTrackApp.this)) SyncManager.sync(SchoolTrackApp.this, null);
                });
            }
        });
    }
}
