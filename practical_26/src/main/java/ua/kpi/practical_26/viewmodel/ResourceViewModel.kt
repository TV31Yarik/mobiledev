package ua.kpi.practical_26.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ua.kpi.practical_26.monitor.BatteryInfo
import ua.kpi.practical_26.monitor.CpuInfo
import ua.kpi.practical_26.monitor.MemoryInfo
import ua.kpi.practical_26.monitor.NetworkInfo
import ua.kpi.practical_26.monitor.ResourceSource
import ua.kpi.practical_26.monitor.StorageInfo
import ua.kpi.practical_26.monitor.ThemeMode
import ua.kpi.practical_26.monitor.ThemeStore
import kotlin.math.sqrt

enum class Metric(val title: String) { CPU("CPU"), MEMORY("Пам'ять"), BATTERY("Батарея"), NETWORK("Мережа"), STORAGE("Сховище") }

data class ResourceState(
    val cpu: CpuInfo? = null,
    val memory: MemoryInfo? = null,
    val battery: BatteryInfo? = null,
    val network: NetworkInfo? = null,
    val storage: StorageInfo? = null,
    val cpuHistory: List<Double> = emptyList(),
    val ramHistory: List<Double> = emptyList(),
    val netHistory: List<Double> = emptyList(),
    val intervalMs: Long = 1_000,
    val running: Boolean = false,
    val visible: Set<Metric> = Metric.entries.toSet(),
    val threads: Map<Metric, String> = emptyMap(),
    val stress: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM
)

/**
 * Монітор ресурсів. Кожен показник збирається власною корутиною:
 * CPU і пам'ять — у Dispatchers.Default (обчислення), батарея, мережа й сховище — у Dispatchers.IO
 * (системні виклики/файли), з різною частотою. Усі вони незалежно оновлюють один StateFlow,
 * тож повільний показник не гальмує інші, а UI-потік лише перемальовує готовий стан.
 */
class ResourceViewModel(
    private val source: ResourceSource,
    private val themeStore: ThemeStore,
    initial: ResourceState? = null,
    private val compute: CoroutineDispatcher = Dispatchers.Default,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val _state = MutableStateFlow(initial ?: ResourceState(theme = themeStore.load()))
    val state: StateFlow<ResourceState> = _state.asStateFlow()
    private val jobs = mutableListOf<Job>()
    private var stressJobs = listOf<Job>()

    private fun <T> collector(metric: Metric, dispatcher: CoroutineDispatcher, every: () -> Long, read: () -> T, apply: (ResourceState, T) -> ResourceState) =
        viewModelScope.launch(dispatcher) {
            while (isActive) {
                val value = runCatching(read).getOrNull()
                val thread = Thread.currentThread().name.substringBefore(" @")
                if (value != null) _state.update { apply(it, value).copy(threads = it.threads + (metric to thread)) }
                delay(every())
            }
        }

    fun start() {
        if (jobs.isNotEmpty()) return
        _state.update { it.copy(running = true) }
        val i = { _state.value.intervalMs }
        jobs += collector(Metric.CPU, compute, i, source::cpu) { s, v -> s.copy(cpu = v, cpuHistory = (s.cpuHistory + v.appPercent).takeLast(60)) }
        jobs += collector(Metric.MEMORY, compute, i, source::memory) { s, v -> s.copy(memory = v, ramHistory = (s.ramHistory + v.usedPercent).takeLast(60)) }
        jobs += collector(Metric.BATTERY, io, { i() * 3 }, source::battery) { s, v -> s.copy(battery = v) }
        jobs += collector(Metric.NETWORK, io, i, source::network) { s, v -> s.copy(network = v, netHistory = (s.netHistory + v.rxKbps + v.txKbps).takeLast(60)) }
        jobs += collector(Metric.STORAGE, io, { 10_000 }, source::storage) { s, v -> s.copy(storage = v) }
    }

    fun stop() { jobs.forEach { it.cancel() }; jobs.clear(); stopStress(); _state.update { it.copy(running = false) } }
    fun setInterval(ms: Long) = _state.update { it.copy(intervalMs = ms.coerceIn(250, 5_000)) }
    fun toggle(m: Metric) = _state.update { it.copy(visible = if (m in it.visible) it.visible - m else it.visible + m) }

    /** Вибір теми зберігається у SharedPreferences і відновлюється при наступному запуску. */
    fun setTheme(mode: ThemeMode) { themeStore.save(mode); _state.update { it.copy(theme = mode) } }

    /** Тест навантаження: кілька корутин на Dispatchers.Default рахують без зупинки 15 с — графік CPU зростає. */
    fun startStress() {
        if (stressJobs.isNotEmpty()) return
        _state.update { it.copy(stress = true) }
        val n = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
        val until = System.currentTimeMillis() + 15_000
        stressJobs = List(n) {
            viewModelScope.launch(compute) {
                var x = 0.0
                while (isActive && System.currentTimeMillis() < until) { for (k in 1..50_000) x += sqrt(k.toDouble()); if (x < 0) println(x) }
                stopStress()
            }
        }
    }

    fun stopStress() { stressJobs.forEach { it.cancel() }; stressJobs = emptyList(); _state.update { it.copy(stress = false) } }
    override fun onCleared() = stop()

    companion object {
        /** Стан із заповненою історією (знімки екранів). */
        fun preset(src: ResourceSource, theme: ThemeMode = ThemeMode.LIGHT, points: Int = 60): ResourceState {
            var s = ResourceState(theme = theme, running = true, threads = mapOf(Metric.CPU to "DefaultDispatcher-worker-1", Metric.MEMORY to "DefaultDispatcher-worker-3",
                Metric.BATTERY to "DefaultDispatcher-worker-2", Metric.NETWORK to "DefaultDispatcher-worker-4", Metric.STORAGE to "DefaultDispatcher-worker-2"))
            repeat(points) {
                val c = src.cpu(); val m = src.memory(); val n = src.network()
                s = s.copy(cpu = c, memory = m, network = n, cpuHistory = s.cpuHistory + c.appPercent, ramHistory = s.ramHistory + m.usedPercent, netHistory = s.netHistory + n.rxKbps + n.txKbps)
            }
            return s.copy(battery = src.battery(), storage = src.storage())
        }
    }
}
