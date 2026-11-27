package ua.kpi.practical_6

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import ua.kpi.practical_6.data.Validators

/** Unit-тести правил валідації. */
class ValidatorsTest {
    @Test fun email_format() {
        assertNull(Validators.email("operator@wind.ua"))
        assertNotNull(Validators.email("operator@wind"))
    }

    @Test fun password_score() {
        assertEquals(1, Validators.passwordScore("windpower"))
        assertEquals(4, Validators.passwordScore("Wind#2024"))
    }

    @Test fun rated_power_range() {
        assertNull(Validators.ratedPower("2500"))
        assertNotNull(Validators.ratedPower("20000"))
    }
}
