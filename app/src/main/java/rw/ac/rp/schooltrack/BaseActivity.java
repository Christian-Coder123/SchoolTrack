package rw.ac.rp.schooltrack;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.List;

/**
 * Every screen extends this. It gives the header, the offline banner, the bottom tab bar
 * and small helpers (card, row, chip, button, field) so screens stay short.
 * A screen only has to override title() and build().
 */
public abstract class BaseActivity extends AppCompatActivity {
    public interface OnPick { void pick(int index); }
    public interface Loaded { void ok(JSONObject response) throws Exception; }

    protected LinearLayout content;
    private TextView tvBanner;
    private boolean first = true;
    private MapHelper tracked;

    // ---- what a screen can override ----
    protected String title() { return ""; }
    protected String kicker() { return null; }
    protected boolean showBack() { return false; }
    protected int navTab() { return -1; }                 // index of the active bottom tab, -1 = no tab bar
    protected boolean rebuildOnResume() { return true; }   // forms return false so typing is not erased
    protected boolean syncOnResume() { return false; }     // parent/driver main screens return true
    protected abstract void build() throws Exception;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!Session.isLoggedIn(this)) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_base);
        content = findViewById(R.id.content);
        tvBanner = findViewById(R.id.tvBanner);
        View back = findViewById(R.id.btnBack);
        back.setVisibility(showBack() ? View.VISIBLE : View.GONE);
        back.setOnClickListener(v -> finish());
        if (kicker() != null) {
            TextView k = findViewById(R.id.tvKicker);
            k.setText(kicker().toUpperCase());
            k.setVisibility(View.VISIBLE);
        }
        ((TextView) findViewById(R.id.tvTitle)).setText(title());
        setupNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (content == null) return;
        updateBanner();
        if (first || rebuildOnResume()) { first = false; rebuild(); }
        maybeShowPasswordReminder();
        if (tracked != null) tracked.resume();
        if (syncOnResume() && !"admin".equals(Session.role(this)) && Net.isOnline(this)) {
            SyncManager.sync(this, (ok, msg) -> {
                if (isFinishing() || content == null) return;
                if (ok && rebuildOnResume()) {
                    rebuild();
                    maybeShowPasswordReminder();
                }
                updateBanner();
            });
        }
    }

    /** Tell the screen about its map so it follows the screen's life (pause/resume/close). */
    protected void track(MapHelper h) { tracked = h; h.resume(); }

    private void maybeShowPasswordReminder() {
        if (!Session.mustChangePassword(this) || Session.passwordReminderShown(this)
                || this instanceof ChangePasswordActivity) return;
        Session.markPasswordReminderShown(this);
        new AlertDialog.Builder(this)
                .setTitle("Change your temporary password")
                .setMessage("Your account is still using the temporary password provided by the school administrator. For your account's safety, change it to a private password now.")
                .setPositiveButton("Change password", (dialog, which) -> startActivity(new Intent(this, ChangePasswordActivity.class)))
                .setNegativeButton("Remind me later", null)
                .show();
    }

    /** Load the road-following path once when a route map opens; the straight stop line remains as fallback. */
    protected void loadRoadRoute(MapHelper map, int routeId) {
        if (routeId <= 0) return;
        Api.get(this, "route_geometry.php?route_id=" + routeId, new Api.Callback() {
            @Override public void ok(JSONObject response) {
                if (isFinishing() || map == null) return;
                map.showRoadRoute(response.optJSONArray("coordinates"));
                if ("driver".equals(Session.role(BaseActivity.this)) && TripManager.active(BaseActivity.this))
                    TripManager.setRoadRoute(response);
            }
            @Override public void fail(String message, boolean offline) { }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (tracked != null) tracked.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tracked != null) { tracked.detach(); tracked = null; }
    }

    protected void clearContent() {
        if (tracked != null) { tracked.detach(); tracked = null; }
        content.removeAllViews();
    }

    protected void rebuild() {
        clearContent();
        try { build(); }
        catch (Exception e) { addTo(content, text("This screen could not load. " + e.getMessage(), 14, R.color.red_text, false)); }
    }

    protected void updateBanner() {
        if (tvBanner == null) return;
        boolean offline = !Net.isOnline(this);
        if (!offline) { tvBanner.setVisibility(View.GONE); return; }
        boolean admin = "admin".equals(Session.role(this));
        int pending = Db.get(this).pendingCount();
        tvBanner.setText(admin ? "Offline. Admin needs a connection to make changes."
                : "Offline · showing saved data" + (pending > 0 ? " · " + pending + " change(s) waiting to sync" : ""));
        tvBanner.setVisibility(View.VISIBLE);
    }

    // ---- bottom tabs ----
    private void setupNav() {
        int tab = navTab();
        if (tab < 0) return;
        String role = Session.role(this);
        String[] labels;
        Class<?>[] to;
        if ("driver".equals(role)) {
            labels = new String[]{"Route", "Riders", "Alerts", "Profile"};
            to = new Class<?>[]{DriverRouteActivity.class, DriverRidersActivity.class, DriverAlertsActivity.class, DriverProfileActivity.class};
        } else if ("admin".equals(role)) {
            labels = new String[]{"Overview", "Routes", "People", "Alerts", "Profile"};
            to = new Class<?>[]{AdminOverviewActivity.class, AdminRoutesActivity.class, AdminPeopleActivity.class, AdminAlertsActivity.class, AdminProfileActivity.class};
        } else {
            labels = new String[]{"Home", "Map", "Updates", "Profile"};
            to = new Class<?>[]{ParentHomeActivity.class, ParentMapActivity.class, ParentUpdatesActivity.class, ParentProfileActivity.class};
        }
        LinearLayout nav = findViewById(R.id.navBar);
        nav.setVisibility(View.VISIBLE);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            final Class<?> target = to[i];
            TextView t = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            lp.setMargins(dp(labels.length > 4 ? 2 : 6), dp(10), dp(labels.length > 4 ? 2 : 6), dp(10));
            t.setLayoutParams(lp);
            t.setGravity(Gravity.CENTER);
            t.setText(labels[i]);
            t.setTextSize(labels.length > 4 ? 11 : 13);
            boolean on = i == tab;
            t.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            t.setTextColor(color(on ? R.color.green : R.color.muted));
            if (on) t.setBackgroundResource(R.drawable.bg_chip);
            t.setOnClickListener(v -> {
                if (idx == tab) return;
                Intent in = new Intent(this, target);
                in.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
                startActivity(in);
                finish();
                overridePendingTransition(0, 0);
            });
            nav.addView(t);
        }
    }

    // ---- small view helpers ----
    protected int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
    protected int color(int res) { return ContextCompat.getColor(this, res); }
    protected void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    protected void go(Class<?> c) { startActivity(new Intent(this, c)); }

    protected TextView text(String s, int sp, int colorRes, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color(colorRes));
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }
    protected TextView label(String s) {
        TextView t = text(s.toUpperCase(), 12, R.color.muted, true);
        t.setLetterSpacing(0.08f);
        return t;
    }
    protected TextView heading(String s) { return text(s, 20, R.color.ink, true); }
    protected TextView big(String s) { return text(s, 34, R.color.ink, true); }
    protected TextView muted(String s) { return text(s, 14, R.color.muted, false); }

    /** Add a view to the screen with space below. */
    protected void add(View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        content.addView(v, lp);
    }
    /** Add a view inside a card or row with a little space above. */
    protected void addTo(ViewGroup p, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        p.addView(v, lp);
    }

    protected LinearLayout card() { return card(R.drawable.bg_card); }
    protected LinearLayout card(int bgRes) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundResource(bgRes);
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        add(l);
        return l;
    }

    /** A row: round initials, title, sub-title and an optional view on the right. */
    protected View row(ViewGroup p, String initials, String title, String sub, View right) {
        View r = getLayoutInflater().inflate(R.layout.item_row, p, false);
        ((TextView) r.findViewById(R.id.tvAvatar)).setText(initials);
        ((TextView) r.findViewById(R.id.tvTitle)).setText(title);
        TextView s = r.findViewById(R.id.tvSub);
        if (sub == null || sub.isEmpty()) s.setVisibility(View.GONE); else s.setText(sub);
        if (right != null) ((ViewGroup) r.findViewById(R.id.right)).addView(right);
        ((LinearLayout.LayoutParams) r.getLayoutParams()).topMargin = dp(8);
        p.addView(r);
        return r;
    }

    protected void kv(ViewGroup p, String k, String v) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        TextView a = muted(k);
        TextView b = text(v, 14, R.color.ink, true);
        b.setGravity(Gravity.END);
        l.addView(a, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        addTo(p, l);
    }

    /** kind: 0 lime, 1 amber, 2 soft red, 3 white */
    protected TextView pill(String s, int kind) {
        int bg = kind == 1 ? R.color.amber : kind == 2 ? R.color.red_soft : kind == 3 ? R.color.white : R.color.lime;
        int fg = kind == 1 ? R.color.amber_text : kind == 2 ? R.color.red_text : R.color.green;
        TextView t = text(s, 12, fg, true);
        t.setPadding(dp(12), dp(4), dp(12), dp(4));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(999));
        g.setColor(color(bg));
        if (kind == 3) g.setStroke(dp(1), color(R.color.line));
        t.setBackground(g);
        return t;
    }

    protected TextView chip(String s, boolean on) {
        TextView t = text(s, 13, on ? R.color.green : R.color.muted, true);
        t.setPadding(dp(14), dp(8), dp(14), dp(8));
        t.setBackgroundResource(on ? R.drawable.bg_chip : R.drawable.bg_chip_off);
        return t;
    }

    /** A row of chips. When one is tapped, cb.pick(index) is called (the screen then rebuilds itself). */
    protected LinearLayout chips(String[] labels, int selected, OnPick cb) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView c = chip(labels[i], i == selected);
            c.setGravity(Gravity.CENTER);
            c.setOnClickListener(v -> cb.pick(idx));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            l.addView(c, lp);
        }
        add(l);
        return l;
    }

    /** kind: 0 green, 1 white outline, 2 amber, 3 soft red, 4 solid red */
    protected MaterialButton button(String s, int kind, View.OnClickListener l) {
        MaterialButton b = new MaterialButton(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTypeface(null, Typeface.BOLD);
        b.setMinHeight(dp(52));
        b.setCornerRadius(dp(16));
        int bg = R.color.green, fg = R.color.white;
        if (kind == 1) { bg = R.color.white; fg = R.color.green; }
        if (kind == 2) { bg = R.color.amber; fg = R.color.amber_text; }
        if (kind == 3) { bg = R.color.red_soft; fg = R.color.red_text; }
        if (kind == 4) { bg = R.color.red_text; fg = R.color.white; }
        b.setBackgroundTintList(ColorStateList.valueOf(color(bg)));
        b.setTextColor(color(fg));
        if (kind == 1) { b.setStrokeColor(ColorStateList.valueOf(color(R.color.line))); b.setStrokeWidth(dp(1)); }
        b.setOnClickListener(l);
        return b;
    }
    protected MaterialButton addButton(String s, int kind, View.OnClickListener l) {
        MaterialButton b = button(s, kind, l);
        add(b);
        return b;
    }
    /** Put views side by side, equal width. */
    protected LinearLayout side(View... views) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        for (View v : views) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(4), 0, dp(4), 0);
            l.addView(v, lp);
        }
        return l;
    }

    protected EditText field(ViewGroup p, String label, String hint, int inputType) { return field(p, label, hint, inputType, 52); }
    protected EditText field(ViewGroup p, String label, String hint, int inputType, int heightDp) {
        addTo(p, label(label));
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(inputType);
        e.setBackgroundResource(R.drawable.bg_field);
        e.setPadding(dp(14), dp(8), dp(14), dp(8));
        e.setTextSize(16);
        if (heightDp > 52) e.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp));
        lp.topMargin = dp(4);
        p.addView(e, lp);
        return e;
    }
    protected EditText textField(ViewGroup p, String label, String hint) { return field(p, label, hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS); }

    protected Spinner spinner(ViewGroup p, String label, List<String> items) {
        addTo(p, label(label));
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items));
        s.setBackgroundResource(R.drawable.bg_field);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        lp.topMargin = dp(4);
        p.addView(s, lp);
        return s;
    }

    /** Make a field open a date picker. Result text is yyyy-MM-dd. */
    protected void pickDate(final EditText e) {
        e.setFocusable(false);
        e.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(this, (view, y, m, d) -> e.setText(String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m + 1, d)),
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });
    }

    // ---- admin: online-only calls ----
    protected void load(String path, Loaded l) {
        addTo(content, muted("Loading..."));
        final TextView loading = (TextView) content.getChildAt(content.getChildCount() - 1);
        Api.get(this, path, new Api.Callback() {
            @Override public void ok(JSONObject r) {
                if (isFinishing() || content == null) return;
                clearContent();
                try { l.ok(r); }
                catch (Exception e) { addTo(content, text("Could not show this screen. " + e.getMessage(), 14, R.color.red_text, false)); }
            }
            @Override public void fail(String m, boolean offline) {
                if (isFinishing()) return;
                loading.setText(offline ? "You are offline. Admin screens need a connection." : m);
            }
        });
    }

    protected void send(String path, JSONObject body, final Loaded done) {
        Api.post(this, path, body, new Api.Callback() {
            @Override public void ok(JSONObject r) {
                try { done.ok(r); } catch (Exception e) { toast(e.getMessage()); }
            }
            @Override public void fail(String m, boolean offline) {
                toast(offline ? "You are offline. This needs a connection." : m);
            }
        });
    }

    protected void confirmLogout() {
        int pending = Db.get(this).pendingCount();
        if (pending == 0) { logout(); return; }
        new AlertDialog.Builder(this)
                .setTitle("Unsynced changes")
                .setMessage(pending + " change(s) are not synced yet. If you log out now they will be lost.")
                .setPositiveButton("Log out anyway", (d, w) -> logout())
                .setNegativeButton("Cancel", null)
                .show();
    }

    protected void logout() {
        TripManager.stopAll(this);
        Db.get(this).wipe();
        Session.clear(this);
        Intent in = new Intent(this, LoginActivity.class);
        in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(in);
    }
}
