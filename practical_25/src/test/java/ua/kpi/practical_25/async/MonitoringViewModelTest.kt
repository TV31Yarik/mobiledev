package ua.kpi.practical_25.async

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.npp.data.DoseReading
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationLevel
import ua.kpi.practical_25.MainDispatcherRule
import ua.kpi.practical_25.data.ReadingsRepository
import ua.kpi.practical_25.viewmodel.MonitoringViewModel

/**
 * Асинхронні процеси: періодичне опитування перевіряється у віртуальному часі
 * (StandardTestDispatcher + advanceTimeBy) — тест триває мілісекунди, а не хвилини.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MonitoringViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @get:Rule val main = MainDispatcherRule(dispatcher)

    /** Фейкове джерело зі сценарієм: кожне опитування повертає наступний набір вимірів. */
    private class ScriptedRepo(private val script: List<List<DoseReading>>, private val failAt: Int = -1) : ReadingsRepository {
        var calls = 0
        override suspend fun all(): List<DoseReading> {
            val i = calls++
            if (i == failAt) throw IllegalStateException("таймаут")
            return script[minOf(i, script.lastIndex)]
        }
        override suspend fun add(r: DoseReading) = Unit
    }

    private fun r(h: Int, post: String, v: Double) = DoseReading(NppTime.DEMO_START + h * NppTime.HOUR, post, v)

    @Test fun polls_everyInterval() = runTest(dispatcher) {
        val repo = ScriptedRepo(listOf(listOf(r(0, "P1", 0.15))))
        val vm = MonitoringViewModel(repo, intervalMs = 1_000)
        vm.start(); runCurrent()
        assertEquals(1, vm.state.value.polls)
        advanceTimeBy(3_000); runCurrent()
        assertEquals(4, vm.state.value.polls)
        vm.stop(); advanceTimeBy(5_000)
        assertEquals(4, vm.state.value.polls)
        assertFalse(vm.state.value.running)
    }

    @Test fun alarm_isRaisedOnlyOnTransition() = runTest(dispatcher) {
        val repo = ScriptedRepo(listOf(
            listOf(r(0, "S1", 0.20)),
            listOf(r(0, "S1", 0.20), r(1, "S1", 0.45)),           // норма → підвищений
            listOf(r(1, "S1", 0.45), r(2, "S1", 0.50)),           // той самий рівень — без нової події
            listOf(r(2, "S1", 0.50), r(3, "S1", 1.40))            // підвищений → небезпечний
        ))
        val vm = MonitoringViewModel(repo, intervalMs = 1_000)
        vm.start(); runCurrent(); repeat(3) { advanceTimeBy(1_000); runCurrent() }
        vm.stop()
        val alarms = vm.state.value.alarms
        assertEquals(listOf(RadiationLevel.ALARM, RadiationLevel.ELEVATED), alarms.map { it.level })
        assertEquals(RadiationLevel.ALARM, vm.state.value.maxLevel)
    }

    @Test fun sourceFailure_doesNotStopMonitoring() = runTest(dispatcher) {
        val repo = ScriptedRepo(listOf(listOf(r(0, "P1", 0.1))), failAt = 1)
        val vm = MonitoringViewModel(repo, intervalMs = 500)
        vm.start(); runCurrent(); advanceTimeBy(500); runCurrent()
        assertNotNull(vm.state.value.error)
        advanceTimeBy(500); runCurrent()
        assertEquals(null, vm.state.value.error)
        assertTrue(vm.state.value.running)
        assertEquals(3, repo.calls)
        vm.stop()
    }

    @Test fun start_isIdempotent() = runTest(dispatcher) {
        val repo = ScriptedRepo(listOf(emptyList()))
        val vm = MonitoringViewModel(repo, intervalMs = 1_000)
        vm.start(); vm.start(); runCurrent()
        assertEquals(1, repo.calls)
        vm.stop()
    }
}
