package ua.kpi.practical_26.monitor

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

data class CpuInfo(val appPercent: Double, val cores: Int, val freqMhz: List<Int>)
data class MemoryInfo(val totalMb: Long, val availMb: Long, val lowMemory: Boolean, val heapUsedMb: Long, val heapMaxMb: Long) {
    val usedMb get() = totalMb - availMb
    val usedPercent get() = if (totalMb == 0L) 0.0 else usedMb * 100.0 / totalMb
}
data class BatteryInfo(val percent: Int, val tempC: Double, val charging: Boolean, val currentMa: Int?)
data class NetworkInfo(val rxKbps: Double, val txKbps: Double)
data class StorageInfo(val freeGb: Double, val totalGb: Double) {
    val usedPercent get() = if (totalGb == 0.0) 0.0 else (totalGb - freeGb) * 100 / totalGb
}

/**
 * Джерело показників ресурсів пристрою. Кожен показник читається окремо, щоб
 * монітор міг опитувати їх з різною частотою і в різних потоках.
 */
interface ResourceSource {
    fun cpu(): CpuInfo
    fun memory(): MemoryInfo
    fun battery(): BatteryInfo
    fun network(): NetworkInfo
    fun storage(): StorageInfo
}

/**
 * Реальні показники Android:
 *  • CPU — частка процесорного часу ЦЬОГО застосунку (Process.getElapsedCpuTime) між двома вимірами,
 *    поділена на кількість ядер. Загальне завантаження системи (/proc/stat) з Android 8 недоступне
 *    звичайним застосункам; частоти ядер читаються з /sys/…/scaling_cur_freq, якщо дозволено;
 *  • пам'ять — ActivityManager.MemoryInfo (уся RAM) і Runtime (купа JVM застосунку);
 *  • батарея — BatteryManager і ACTION_BATTERY_CHANGED; мережа — TrafficStats; сховище — StatFs.
 */
class AndroidResourceSource(private val context: Context) : ResourceSource {
    private val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private var lastCpu = Process.getElapsedCpuTime(); private var lastWall = SystemClock.elapsedRealtime()
    private var lastRx = TrafficStats.getTotalRxBytes(); private var lastTx = TrafficStats.getTotalTxBytes(); private var lastNet = SystemClock.elapsedRealtime()
    private val cores = Runtime.getRuntime().availableProcessors()

    @Synchronized override fun cpu(): CpuInfo {
        val cpu = Process.getElapsedCpuTime(); val wall = SystemClock.elapsedRealtime()
        val pct = if (wall > lastWall) (cpu - lastCpu).toDouble() / ((wall - lastWall) * cores) * 100 else 0.0
        lastCpu = cpu; lastWall = wall
        val freq = (0 until cores).mapNotNull { i ->
            runCatching { File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq").readText().trim().toInt() / 1000 }.getOrNull()
        }
        return CpuInfo(pct.coerceIn(0.0, 100.0), cores, freq)
    }

    override fun memory(): MemoryInfo {
        val mi = ActivityManager.MemoryInfo().also(am::getMemoryInfo)
        val rt = Runtime.getRuntime()
        return MemoryInfo(mi.totalMem shr 20, mi.availMem shr 20, mi.lowMemory, (rt.totalMemory() - rt.freeMemory()) shr 20, rt.maxMemory() shr 20)
    }

    override fun battery(): BatteryInfo {
        val i: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val cur = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW).takeIf { it != Int.MIN_VALUE }
        return BatteryInfo(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY), (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0,
            status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
            cur?.let { if (kotlin.math.abs(it) > 20_000) it / 1000 else it })
    }

    @Synchronized override fun network(): NetworkInfo {
        val rx = TrafficStats.getTotalRxBytes(); val tx = TrafficStats.getTotalTxBytes(); val t = SystemClock.elapsedRealtime()
        val dt = (t - lastNet).coerceAtLeast(1) / 1000.0
        val r = NetworkInfo(((rx - lastRx).coerceAtLeast(0)) / 1024.0 / dt, ((tx - lastTx).coerceAtLeast(0)) / 1024.0 / dt)
        lastRx = rx; lastTx = tx; lastNet = t
        return r
    }

    override fun storage(): StorageInfo {
        val s = StatFs(Environment.getDataDirectory().path)
        return StorageInfo(s.availableBytes / 1e9, s.totalBytes / 1e9)
    }
}

/** Імітація ресурсів (для пристроїв без доступу, тестів і знімків екранів): плавні коливання + «навантаження». */
class SimulatedResourceSource(private val heavy: Boolean = false) : ResourceSource {
    private var t = 0
    private fun w(period: Double, amp: Double) = amp * sin(2 * PI * t / period)
    override fun cpu(): CpuInfo { t++; return CpuInfo((if (heavy) 71.0 else 18.0) + w(17.0, 9.0) + (t % 5) * 1.3, 8, listOf(1804, 1804, 1804, 1804, 2419, 2419, 2419, 2841)) }
    override fun memory() = MemoryInfo(7_680, (if (heavy) 1_420 else 3_150) + w(23.0, 120.0).toLong(), heavy, 46 + (t % 7).toLong(), 256)
    override fun battery() = BatteryInfo(if (heavy) 17 else 64, if (heavy) 41.5 else 31.2, false, -460)
    override fun network() = NetworkInfo(120.0 + w(9.0, 90.0) + 90, 18.0 + w(13.0, 10.0) + 10)
    override fun storage() = StorageInfo(41.8, 128.0)
}

/** Рівень завантаження ресурсу для кольорової індикації. */
enum class Load { LOW, MEDIUM, HIGH;
    companion object { fun of(percent: Double) = when { percent >= 80 -> HIGH; percent >= 50 -> MEDIUM; else -> LOW } }
}
