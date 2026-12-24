package ua.kpi.sensors

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorValidatorTest {
    @Test fun validSample() = assertTrue(SensorValidator.isValid(SensorSample(SensorKind.BATTERY_TEMPERATURE, listOf(31f), 0)))
    @Test fun nanIsInvalid() = assertFalse(SensorValidator.isValid(SensorSample(SensorKind.ACCELEROMETER, listOf(Float.NaN, 0f, 9.8f), 0)))
    @Test fun outOfRangeIsInvalid() = assertFalse(SensorValidator.isValid(SensorSample(SensorKind.BATTERY_VOLTAGE, listOf(12f), 0)))
}
