package ua.kpi.practical_25.unit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ua.kpi.practical_25.logic.Formatters

/** Базовий рівень: тести допоміжних функцій — розбір чисел, одиниці, форматування. */
class FormattersTest {
    @Test fun parseDecimal_acceptsCommaAndDot() {
        assertEquals(0.15, Formatters.parseDecimal("0,15")!!, 1e-9)
        assertEquals(0.15, Formatters.parseDecimal(" 0.15 ")!!, 1e-9)
        assertEquals(1200.0, Formatters.parseDecimal("1 200")!!, 1e-9)
    }

    @Test fun parseDecimal_rejectsGarbage() {
        assertNull(Formatters.parseDecimal(""))
        assertNull(Formatters.parseDecimal("abc"))
        assertNull(Formatters.parseDecimal("1.2.3"))
        assertNull(Formatters.parseDecimal("NaN"))
        assertNull(Formatters.parseDecimal("Infinity"))
    }

    @Test fun unitConversions_areInverse() {
        assertEquals(15.0, Formatters.sievertToRoentgen(0.15), 1e-9)
        assertEquals(0.15, Formatters.roentgenToSievert(Formatters.sievertToRoentgen(0.15)), 1e-12)
        assertEquals(2.5, Formatters.microToMilli(Formatters.milliToMicro(2.5)), 1e-12)
    }

    @Test fun formatDose_switchesUnits() {
        assertEquals("12.30 мкЗв", Formatters.formatDose(12.3))
        assertEquals("999.99 мкЗв", Formatters.formatDose(999.99))
        assertEquals("1.50 мЗв", Formatters.formatDose(1500.0))
    }

    @Test fun formatHours_branches() {
        assertEquals("45 хв", Formatters.formatHours(0.75))
        assertEquals("2 год 30 хв", Formatters.formatHours(2.5))
        assertEquals("1 доба 2 год", Formatters.formatHours(26.0))
        assertEquals("3 доби 0 год", Formatters.formatHours(72.0))
        assertEquals("5 діб 0 год", Formatters.formatHours(120.0))
        assertEquals("необмежено", Formatters.formatHours(Double.POSITIVE_INFINITY))
    }
}
