package rw.ac.rp.schooltrack;

import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

/** Helpers shared by the Admin screens. Admin works online only. */
public abstract class AdminBase extends BaseActivity {
    @Override protected String kicker() { return "School operations"; }

    protected LinearLayout tile(String label, String value, String sub, boolean dark) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setBackgroundResource(dark ? R.drawable.bg_dark_card : R.drawable.bg_card);
        t.setPadding(dp(16), dp(14), dp(16), dp(14));
        t.addView(text(label.toUpperCase(), 11, dark ? R.color.green_soft : R.color.muted, true));
        TextView v = text(value, 30, dark ? R.color.white : R.color.ink, true);
        t.addView(v);
        t.addView(text(sub, 13, dark ? R.color.green_soft : R.color.muted, false));
        return t;
    }

    protected void tiles(LinearLayout a, LinearLayout b) { add(side(a, b)); }

    protected TextView statusPill(String s) {
        switch (s == null ? "" : s) {
            case "on_time": return pill("On time", 0);
            case "late": case "delayed": return pill(s.equals("late") ? "Late" : "Delayed", 1);
            case "at_school": return pill("At school", 3);
            case "in_service": return pill("In service", 0);
            case "at_depot": return pill("At depot", 3);
            case "available": return pill("Available", 0);
            case "in_bay": return pill("In service bay", 1);
            case "open": return pill("Open", 1);
            case "acknowledged": return pill("Acknowledged", 3);
            default: return pill("Idle", 3);
        }
    }

    protected void confirm(String message, final Runnable yes) {
        new AlertDialog.Builder(this).setMessage(message)
                .setPositiveButton("Yes", (d, w) -> yes.run())
                .setNegativeButton("Cancel", null).show();
    }

    protected TextView link(String s, android.view.View.OnClickListener l) {
        TextView t = text(s, 13, R.color.green, true);
        t.setPadding(dp(10), dp(10), dp(10), dp(10));
        t.setOnClickListener(l);
        return t;
    }
}
