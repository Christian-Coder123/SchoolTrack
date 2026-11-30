package rw.ac.rp.schooltrack;

import android.content.Context;
import android.content.SharedPreferences;

/** Remembers who is logged in (token, role, name) so the app opens offline too. */
public final class Session {
    private Session() {}

    private static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences("schooltrack", Context.MODE_PRIVATE);
    }

    public static void save(Context c, String token, String role, String name, int id, boolean mustChangePassword) {
        p(c).edit().putString("token", token).putString("role", role).putString("name", name).putInt("id", id)
                .putBoolean("must_change_password", mustChangePassword).putBoolean("password_reminder_shown", false).apply();
    }

    public static String token(Context c) { return p(c).getString("token", null); }
    public static String role(Context c) { return p(c).getString("role", null); }
    public static String name(Context c) { return p(c).getString("name", ""); }
    public static boolean isLoggedIn(Context c) { return token(c) != null; }
    public static boolean mustChangePassword(Context c) { return p(c).getBoolean("must_change_password", false); }
    public static void setMustChangePassword(Context c, boolean required) { p(c).edit().putBoolean("must_change_password", required).apply(); }
    public static boolean passwordReminderShown(Context c) { return p(c).getBoolean("password_reminder_shown", false); }
    public static void markPasswordReminderShown(Context c) { p(c).edit().putBoolean("password_reminder_shown", true).apply(); }
    public static void clear(Context c) { p(c).edit().clear().apply(); }
}
