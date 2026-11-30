package rw.ac.rp.schooltrack;

import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AbsenceDoneActivity extends BaseActivity {
    @Override protected String title() { return "Absence submitted"; }
    @Override protected boolean showBack() { return true; }

    @Override
    protected void build() {
        boolean online = getIntent().getBooleanExtra("online", true);
        TextView tick = text("✓", 40, R.color.green, true);
        tick.setGravity(Gravity.CENTER);
        tick.setBackgroundResource(R.drawable.bg_avatar);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(88), dp(88));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = dp(16);
        lp.bottomMargin = dp(12);
        content.addView(tick, lp);
        TextView h = heading("You’re all set");
        h.setGravity(Gravity.CENTER);
        add(h);
        TextView sub = muted(online ? "The school and assigned driver have been notified."
                : "Saved on this phone. It will be sent to the school as soon as you are online.");
        sub.setGravity(Gravity.CENTER);
        add(sub);

        LinearLayout c = card();
        addTo(c, pill(online ? "Sent" : "Waiting to sync", online ? 0 : 1));
        kv(c, "Student", getIntent().getStringExtra("student"));
        kv(c, "Date", Fmt.dateLong(getIntent().getStringExtra("date")));
        kv(c, "Journey", getIntent().getStringExtra("session"));
        kv(c, "Route / stop", getIntent().getStringExtra("route"));
        String reason = getIntent().getStringExtra("reason");
        if (reason != null && !reason.isEmpty()) kv(c, "Reason", reason);
        addButton("Back to home", 0, v -> { go(ParentHomeActivity.class); finish(); });
    }
}
