package ua.kpi.practical_2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import ua.kpi.practical_2.data.WindPowerCalculator

/** Unit-тести бізнес-логіки: перевірка формули та валідації без запуску UI. */
class WindPowerCalculatorTest {
    private val calculator = WindPowerCalculator()

    @Test
    fun power_isCalculatedByFormula() {
        val (params, _) = calculator.parse("10", "90", "0.4")
        val result = calculator.calculate(params!!)
        // 0,5 · 1,225 · (π·90²/4) · 10³ · 0,4 / 1000 ≈ 1558,6 кВт
        assertEquals(1558.6, result.turbinePowerKw, 0.5)
    }

    @Test
    fun cpAboveBetzLimit_isRejected() {
        val (params, error) = calculator.parse("10", "90", "0.7")
        assertNull(params)
        assertNotNull(error)
    }
}
