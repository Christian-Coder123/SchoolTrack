package rw.ac.rp.schooltrack;

public final class Config {
    private Config() {}

    // Emulator: 10.0.2.2 means "the PC running the emulator".
    // Real phone: replace with your PC's IP, e.g. "http://192.168.1.10/schooltrack/api/"
    /** Shown on the "Call school office" buttons (change to your school's number). */
    public static final String OFFICE_PHONE = "+250788100200";
    public static final String BASE_URL = "http://172.16.4.178/schooltrack/api/";
}
