package rw.ac.rp.schooltrack;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Unit tests (UT-07..UT-12): date and name helpers. */
public class FmtTest {
    @Test public void ut07_timeFromDateTime() { assertEquals("8:12 AM", Fmt.hm12("2026-10-25 08:12:00")); }
    @Test public void ut08_timeFromTimeOnly() { assertEquals("7:34 AM", Fmt.hm12("07:34:00")); }
    @Test public void ut09_badTimeGivesEmptyText() { assertEquals("", Fmt.hm12(null)); assertEquals("", Fmt.hm12("x")); }
    @Test public void ut10_longDate() { assertEquals("Wednesday, 28 October 2026", Fmt.dateLong("2026-10-28")); }
    @Test public void ut11_minutesBetween() {
        assertEquals(46, Fmt.minutesBetween("2026-10-25 07:34:00", "2026-10-25 08:20:00"));
        assertEquals(0, Fmt.minutesBetween("2026-10-25 08:20:00", "2026-10-25 07:34:00"));
    }
    @Test public void ut12_namesAndGreeting() {
        assertEquals("Uwase", Fmt.firstName("Uwase Mukamana"));
        assertEquals("UM", Fmt.initials("Uwase Mukamana"));
        assertEquals("A", Fmt.initials("Aline"));
        assertEquals("Good morning", Fmt.greeting(9));
        assertEquals("Good afternoon", Fmt.greeting(13));
        assertEquals("Good evening", Fmt.greeting(20));
    }
}
