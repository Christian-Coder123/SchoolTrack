package rw.ac.rp.schooltrack;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Date and time text helpers (plain Java, unit tested). */
public final class Fmt {
    private Fmt() {}

    private static SimpleDateFormat f(String p) { return new SimpleDateFormat(p, Locale.US); }

    public static String today() { return f("yyyy-MM-dd").format(new Date()); }

    /** "2026-10-25 08:12:00" or "08:12:00" -> "8:12 AM". Returns "" if empty or bad. */
    public static String hm12(String s) {
        if (s == null || s.length() < 5) return "";
        try {
            String t = s.length() > 8 ? s.substring(11, 16) : s.substring(0, 5);
            return f("h:mm a").format(f("HH:mm").parse(t));
        } catch (Exception e) { return ""; }
    }

    /** "2026-10-28" -> "Wednesday, 28 October 2026" */
    public static String dateLong(String ymd) {
        try { return f("EEEE, d MMMM yyyy").format(f("yyyy-MM-dd").parse(ymd)); }
        catch (Exception e) { return ymd == null ? "" : ymd; }
    }

    /** Minutes between two "yyyy-MM-dd HH:mm:ss" texts. */
    public static int minutesBetween(String start, String end) {
        try {
            long a = f("yyyy-MM-dd HH:mm:ss").parse(start).getTime();
            long b = f("yyyy-MM-dd HH:mm:ss").parse(end).getTime();
            return (int) Math.max(0, (b - a) / 60000);
        } catch (Exception e) { return 0; }
    }

    /** Clock time (e.g. "8:12 AM") that is `min` minutes from now. */
    public static String nowPlus(int min) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.MINUTE, min);
        return f("h:mm a").format(c.getTime());
    }

    public static String greeting(int hour) {
        return hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
    }

    public static String firstName(String full) {
        if (full == null || full.trim().isEmpty()) return "";
        return full.trim().split("\\s+")[0];
    }

    public static String initials(String full) {
        if (full == null || full.trim().isEmpty()) return "?";
        String[] p = full.trim().split("\\s+");
        String a = p[0].substring(0, 1);
        return (p.length > 1 ? a + p[p.length - 1].substring(0, 1) : a).toUpperCase(Locale.US);
    }
}
