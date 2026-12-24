package ua.kpi.sensors

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow

/** Джерело даних сенсорів: кожен датчик — окремий Flow. */
interface SensorSource {
    /** Які датчики реально доступні на пристрої. */
    fun available(): Set<SensorKind>
    fun stream(kind: SensorKind): Flow<SensorSample>
}

/**
 * Реальні датчики телефону.
 * Апаратні сенсори: callbackFlow реєструє SensorEventListener у SensorManager
 * і надсилає кожну подію в потік; при зупинці збору (awaitClose) слухач знімається,
 * щоб не витрачати батарею. Батарея: значення зчитуються раз на секунду.
 * Якщо датчика немає (наприклад, гіроскопа в емуляторі) — використовується імітація.
 */
class AndroidSensorSource(private val context: Context) : SensorSource {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val simulated = SimulatedSensorSource()

    private fun androidType(kind: SensorKind) = when (kind) {
        SensorKind.ACCELEROMETER -> Sensor.TYPE_ACCELEROMETER
        SensorKind.GYROSCOPE -> Sensor.TYPE_GYROSCOPE
        SensorKind.LIGHT -> Sensor.TYPE_LIGHT
        SensorKind.MAGNETOMETER -> Sensor.TYPE_MAGNETIC_FIELD
        else -> null
    }

    override fun available(): Set<SensorKind> = SensorKind.entries.filter { k ->
        k.isBattery || androidType(k)?.let { sm.getDefaultSensor(it) } != null
    }.toSet()

    override fun stream(kind: SensorKind): Flow<SensorSample> {
        if (kind.isBattery) return batteryStream(kind)
        val sensor = androidType(kind)?.let { sm.getDefaultSensor(it) } ?: return simulated.stream(kind)
        return callbackFlow {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    trySend(SensorSample(kind, event.values.take(kind.axes), System.currentTimeMillis()))
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            awaitClose { sm.unregisterListener(listener) }
        }
    }

    /** Телеметрія батареї з «липкого» системного повідомлення ACTION_BATTERY_CHANGED і BatteryManager. */
    private fun batteryStream(kind: SensorKind): Flow<SensorSample> = flow {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        while (true) {
            val intent: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val value = when (kind) {
                SensorKind.BATTERY_TEMPERATURE -> (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f // десяті частки °C
                SensorKind.BATTERY_VOLTAGE -> (intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000f       // мВ → В
                else -> {
                    val micro = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                    // Залежно від виробника значення в мкА або мА
                    if (abs(micro) > 20_000) micro / 1000f else micro.toFloat()
                }
            }
            emit(SensorSample(kind, listOf(value), System.currentTimeMillis()))
            delay(1000)
        }
    }
}

/**
 * Імітатор датчиків: детерміновані реалістичні сигнали (для емулятора, тестів і знімків екранів).
 * @param glitchEvery кожне N-те значення некоректне (NaN) — для перевірки валідації
 */
class SimulatedSensorSource(private val periodMs: Long = 200, private val glitchEvery: Int = 0) : SensorSource {
    override fun available() = SensorKind.entries.toSet()

    override fun stream(kind: SensorKind): Flow<SensorSample> = flow {
        val r = Random(kind.ordinal + 1)
        var i = 0
        while (true) {
            emit(sample(kind, i, r))
            i++
            delay(periodMs)
        }
    }

    /** Значення сигналу для кроку i (використовується також для заповнення історії в тестах). */
    fun sample(kind: SensorKind, i: Int, r: Random = Random(i)): SensorSample {
        val t = i / 10.0
        val noise = { r.nextDouble(-0.15, 0.15).toFloat() }
        val v: List<Float> = when (kind) {
            SensorKind.ACCELEROMETER -> listOf((1.5 * sin(t)).toFloat() + noise(), (2.0 * cos(t / 2)).toFloat() + noise(), 9.6f + (0.4 * sin(3 * t)).toFloat())
            SensorKind.GYROSCOPE -> listOf((0.3 * sin(t * 1.3)).toFloat(), (0.2 * cos(t)).toFloat() + noise() / 3, (0.1 * sin(t / 3)).toFloat())
            SensorKind.LIGHT -> listOf((420 + 160 * sin(t / 4)).toFloat() + noise() * 40)
            SensorKind.MAGNETOMETER -> listOf((22 * cos(t / 5)).toFloat(), (22 * sin(t / 5)).toFloat(), -38f + noise())
            SensorKind.BATTERY_TEMPERATURE -> listOf((31 + 6 * sin(t / 6) + t / 8).toFloat())
            SensorKind.BATTERY_VOLTAGE -> listOf((4.05 - 0.002 * i + 0.01 * sin(t)).toFloat())
            SensorKind.BATTERY_CURRENT -> listOf((-420 - 180 * sin(t / 2)).toFloat())
        }
        val values = if (glitchEvery > 0 && i > 0 && i % glitchEvery == 0) v.map { Float.NaN } else v
        return SensorSample(kind, values, 1_766_585_000_000L + i * periodMs)
    }

    /** Історія з n вимірювань (для тестів і знімків екранів). */
    fun history(kind: SensorKind, n: Int) = (0 until n).map { sample(kind, it) }
}
