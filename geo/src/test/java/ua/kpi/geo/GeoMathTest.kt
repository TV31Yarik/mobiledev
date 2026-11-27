package ua.kpi.geo

import org.junit.Assert.assertEquals
import org.junit.Test

class GeoMathTest {
    /** Відстань Київ — Одеса ≈ 440 км. */
    @Test fun distance_kyivOdesa() = assertEquals(440.0, distanceKm(GeoPos(50.45, 30.52), GeoPos(46.48, 30.72)), 15.0)
}
