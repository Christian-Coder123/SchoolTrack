package rw.ac.rp.schooltrack;

import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.view.View;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ReportsActivity extends AdminBase {
    private int period = 0; // 0 last 7 days, 1 this month, 2 today
    private int routeIndex = 0;
    private JSONArray routes = new JSONArray();
    private String from, to;

    @Override protected String title() { return "Reports"; }
    @Override protected boolean showBack() { return true; }
    @Override protected boolean rebuildOnResume() { return false; }

    @Override
    protected void build() {
        load("routes.php?lookups=1", r -> { routes = r.optJSONArray("routes"); show(); });
    }

    private void range() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Calendar c = Calendar.getInstance();
        to = f.format(c.getTime());
        if (period == 0) c.add(Calendar.DAY_OF_MONTH, -6);
        else if (period == 1) c.set(Calendar.DAY_OF_MONTH, 1);
        from = f.format(c.getTime());
    }

    private int routeId() { return routeIndex == 0 ? 0 : routes.optJSONObject(routeIndex - 1).optInt("id"); }

    private String query() { return "from=" + from + "&to=" + to + "&route_id=" + routeId(); }

    private void show() {
        content.removeAllViews();
        range();
        chips(new String[]{"Last 7 days", "This month", "Today"}, period, i -> { period = i; show(); });
        List<String> rn = new ArrayList<>(); rn.add("All routes");
        for (int i = 0; i < routes.length(); i++) rn.add(routes.optJSONObject(i).optString("name"));
        LinearLayout f = card();
        final Spinner sp = spinner(f, "Route", rn);
        sp.setSelection(routeIndex);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { if (pos != routeIndex) { routeIndex = pos; show(); } }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        add(body);
        addTo(body, muted("Loading..."));

        Api.get(this, "reports.php?" + query(), new Api.Callback() {
            @Override public void ok(JSONObject r) {
                body.removeAllViews();
                LinearLayout t = new LinearLayout(ReportsActivity.this);
                String[][] v = {{"Trips", String.valueOf(r.optInt("trips"))}, {"Late", String.valueOf(r.optInt("late"))}, {"Absent", String.valueOf(r.optInt("absent"))}};
                for (String[] x : v) {
                    LinearLayout cell = tile(x[0], x[1], "", false);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    lp.setMargins(dp(3), 0, dp(3), 0);
                    t.addView(cell, lp);
                }
                body.addView(t);

                LinearLayout chart = new LinearLayout(ReportsActivity.this);
                chart.setOrientation(LinearLayout.VERTICAL);
                chart.setBackgroundResource(R.drawable.bg_card);
                chart.setPadding(dp(16), dp(14), dp(16), dp(14));
                chart.addView(label("Trips per day"));
                JSONArray days = r.optJSONArray("per_day");
                int max = 1;
                for (int i = 0; days != null && i < days.length(); i++) max = Math.max(max, days.optJSONObject(i).optInt("trips"));
                LinearLayout bars = new LinearLayout(ReportsActivity.this);
                bars.setGravity(Gravity.BOTTOM);
                LinearLayout names = new LinearLayout(ReportsActivity.this);
                for (int i = 0; days != null && i < days.length() && i < 31; i++) {
                    JSONObject d = days.optJSONObject(i);
                    View bar = new View(ReportsActivity.this);
                    bar.setBackgroundColor(color(R.color.lime));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Math.max(dp(4), dp(90) * d.optInt("trips") / max), 1f);
                    lp.setMargins(dp(2), 0, dp(2), 0);
                    bars.addView(bar, lp);
                    TextView n = text(dayName(d.optString("day")), 11, R.color.muted, false);
                    n.setGravity(Gravity.CENTER);
                    names.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                }
                LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(96));
                bp.topMargin = dp(8);
                chart.addView(bars, bp);
                chart.addView(names);
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                cp.topMargin = dp(12);
                body.addView(chart, cp);

                LinearLayout list = new LinearLayout(ReportsActivity.this);
                list.setOrientation(LinearLayout.VERTICAL);
                list.setBackgroundResource(R.drawable.bg_card);
                list.setPadding(dp(16), dp(8), dp(16), dp(14));
                JSONArray rows = r.optJSONArray("rows");
                if (rows == null || rows.length() == 0) list.addView(muted("No trips in this period."));
                for (int i = 0; rows != null && i < rows.length() && i < 10; i++) {
                    JSONObject x = rows.optJSONObject(i);
                    row(list, "Late".equals(x.optString("status")) ? "!" : "✓", x.optString("day") + " · " + x.optString("route_name"), x.optString("status"),
                            text(x.optString("started"), 14, R.color.ink, true));
                }
                LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp2.topMargin = dp(12);
                body.addView(list, lp2);

                LinearLayout.LayoutParams bt = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                bt.topMargin = dp(12);
                body.addView(button("Export report (CSV)", 0, v1 -> startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse(Config.BASE_URL + "reports.php?format=csv&" + query() + "&token=" + Session.token(ReportsActivity.this))))), bt);
            }
            @Override public void fail(String m, boolean offline) {
                body.removeAllViews();
                body.addView(muted(offline ? "You are offline. Admin screens need a connection." : m));
            }
        });
    }

    private String dayName(String ymd) {
        try { return new SimpleDateFormat("EEE", Locale.US).format(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd)); }
        catch (Exception e) { return ""; }
    }
}
