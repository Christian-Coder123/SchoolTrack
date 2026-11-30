package rw.ac.rp.schooltrack;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Unit tests (UT-01..UT-06): pure Java maths for the map and arrival time. */
public class GeoTest {
    private final double[][] route = {{-2.5967, 29.7390}, {-2.6015, 29.7410}, {-2.6060, 29.7425}, {-2.6150, 29.7380}};

    @Test public void ut01_distanceToSamePointIsZero() {
        assertEquals(0.0, Geo.km(-2.6, 29.74, -2.6, 29.74), 1e-9);
    }
    @Test public void ut02_oneDegreeOfLatitudeIsAbout111km() {
        assertEquals(111.2, Geo.km(0, 0, 1, 0), 0.5);
    }
    @Test public void ut03_etaIsAtLeastOneMinute() {
        assertEquals(1, Geo.etaMinutes(0.0));
        assertEquals(1, Geo.etaMinutes(0.1));
    }
    @Test public void ut04_etaGrowsWithDistance() {
        assertEquals(15, Geo.etaMinutes(5.0)); // 5 km at about 20 km/h
    }
    @Test public void ut05_nearestStopIsFound() {
        assertEquals(2, Geo.nearest(route, -2.6058, 29.7424));
        assertEquals(-1, Geo.nearest(new double[0][], 0, 0));
    }
    @Test public void ut06_alongRouteStartsAndEndsAtTheStops() {
        assertArrayEquals(route[0], Geo.along(route, 0), 1e-9);
        assertArrayEquals(route[3], Geo.along(route, 1), 1e-9);
        double[] mid = Geo.along(route, 1.0 / 3.0);
        assertEquals(route[1][0], mid[0], 1e-6);
    }
}
