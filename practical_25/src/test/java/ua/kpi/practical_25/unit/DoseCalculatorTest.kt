package ua.kpi.practical_25.unit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.practical_25.logic.DoseCalculator
import ua.kpi.practical_25.logic.DoseCalculator.Input
import ua.kpi.practical_25.logic.DoseCalculator.Outcome
import ua.kpi.practical_25.logic.Shield

/**
 * ДЗ: тести бізнес-логіки калькулятора. Тестові дані обрано так, щоб результат можна було
 * перевірити вручну (2 мкЗв/год × 4 год = 8 мкЗв; подвоєння відстані → ослаблення у 4 рази;
 * один шар половинного ослаблення → удвічі), плюс крайні випадки (0, межі, некоректні значення).
 */
class DoseCalculatorTest {
    private fun ok(i: Input) = (DoseCalculator.calculate(i) as Outcome.Ok).result
    private fun invalid(i: Input) = (DoseCalculator.calculate(i) as Outcome.Invalid).message

    @Test fun dose_isRateTimesTime() {
        val r = ok(Input(doseRate = 2.0, hours = 4.0))
        assertEquals(8.0, r.dose, 1e-9)
        assertEquals(40.0, r.allowedHours, 1e-9)       // 80 мкЗв / 2 мкЗв/год
        assertEquals(0.1, r.limitShare, 1e-9)
        assertFalse(r.exceeds)
    }

    @Test fun distance_inverseSquare() {
        assertEquals(2.5, DoseCalculator.byDistance(10.0, 1.0, 2.0), 1e-9)
        assertEquals(40.0, DoseCalculator.byDistance(10.0, 2.0, 1.0), 1e-9)
        assertEquals(0.625, ok(Input(10.0, 1.0, 1.0, 4.0)).effectiveRate, 1e-9)
    }

    @Test fun shield_halfValueLayers() {
        assertEquals(5.0, DoseCalculator.byShield(10.0, Shield.LEAD, 0.65), 1e-9)
        assertEquals(2.5, DoseCalculator.byShield(10.0, Shield.CONCRETE, 9.6), 1e-9)
        assertEquals(10.0, DoseCalculator.byShield(10.0, Shield.NONE, 5.0), 1e-9)
        assertEquals(10.0, DoseCalculator.byShield(10.0, Shield.STEEL, 0.0), 1e-9)
    }

    @Test fun limitExceeded_isFlagged() {
        val r = ok(Input(doseRate = 30.0, hours = 3.0))
        assertTrue(r.exceeds); assertEquals(90.0, r.dose, 1e-9)
    }

    @Test fun exactlyAtLimit_isNotExceeded() = assertFalse(ok(Input(doseRate = 10.0, hours = 8.0)).exceeds)

    @Test fun zeroRate_givesUnlimitedTime() {
        val r = ok(Input(0.0, 8.0))
        assertEquals(0.0, r.dose, 0.0); assertTrue(r.allowedHours.isInfinite())
    }

    @Test fun invalidInputs_areRejected() {
        assertEquals("Потужність дози має бути невід'ємною", invalid(Input(-1.0, 1.0)))
        assertEquals("Потужність дози має бути невід'ємною", invalid(Input(Double.NaN, 1.0)))
        assertEquals("Потужність дози поза діапазоном приладу", invalid(Input(20_000.0, 1.0)))
        assertEquals("Тривалість зміни не може перевищувати 24 год", invalid(Input(1.0, 25.0)))
        assertEquals("Відстань має бути більшою за 0", invalid(Input(1.0, 1.0, distanceTo = 0.0)))
        assertEquals("Товщина екрана не може бути від'ємною", invalid(Input(1.0, 1.0, shield = Shield.LEAD, thicknessCm = -1.0)))
        assertEquals("Ліміт має бути додатним", invalid(Input(1.0, 1.0, limitMicroSv = 0.0)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun byDistance_requiresPositive() { DoseCalculator.byDistance(1.0, 0.0, 1.0) }
}
