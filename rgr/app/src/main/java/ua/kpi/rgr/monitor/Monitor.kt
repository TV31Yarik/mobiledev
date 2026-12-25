package ua.kpi.rgr.monitor

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ua.kpi.rgr.R
import ua.kpi.rgr.data.repo.MonitoringRepository
import ua.kpi.rgr.domain.Alarm
import ua.kpi.rgr.domain.GeoPos
import ua.kpi.rgr.domain.RadiationAnalyzer
import ua.kpi.rgr.domain.Station

/** Сповіщення про тривогу (канал з високою важливістю). */
fun interface AlarmNotifier { fun notify(alarms: List<Alarm>) }

class AndroidAlarmNotifier(private val context: Context) : AlarmNotifier {
    companion object { const val CHANNEL = "radiation_alarms" }

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Радіаційні тривоги", NotificationManager.IMPORTANCE_HIGH).apply { description = "Перевищення порогів потужності дози на постах ПРК" })
        }
    }

    @SuppressLint("MissingPermission")
    override fun notify(alarms: List<Alarm>) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(context, 0, Intent(context, ua.kpi.rgr.MainActivity::class.java)
            .putExtra("route", "alarms").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        alarms.forEach { a ->
            val post = Station.post(a.postId)?.name ?: a.postId
            NotificationManagerCompat.from(context).notify(a.id.toInt(), NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_rad).setContentTitle("${a.level.title} рівень: $post")
                .setContentText("Потужність дози ${RadiationAnalyzer.format(a.doseRate)} мкЗв/год")
                .setPriority(NotificationCompat.PRIORITY_HIGH).setContentIntent(open).setAutoCancel(true).build())
        }
    }
}

/** Налаштування користувача (SharedPreferences) як StateFlow. */
enum class ThemeMode(val title: String) { SYSTEM("Як у системі"), LIGHT("Світла"), DARK("Темна") }

data class Settings(val theme: ThemeMode = ThemeMode.SYSTEM, val intervalSec: Int = 30, val notifications: Boolean = true, val author: String = "Черговий дозиметрист")

interface SettingsStore {
    val settings: StateFlow<Settings>
    fun update(change: (Settings) -> Settings)
}

class PrefsSettingsStore(private val prefs: SharedPreferences) : SettingsStore {
    private val _s = MutableStateFlow(Settings(
        runCatching { ThemeMode.valueOf(prefs.getString("theme", "SYSTEM")!!) }.getOrDefault(ThemeMode.SYSTEM),
        prefs.getInt("interval", 30), prefs.getBoolean("notify", true), prefs.getString("author", "Черговий дозиметрист")!!))
    override val settings = _s.asStateFlow()
    override fun update(change: (Settings) -> Settings) {
        val n = change(_s.value); _s.value = n
        prefs.edit().putString("theme", n.theme.name).putInt("interval", n.intervalSec).putBoolean("notify", n.notifications).putString("author", n.author).apply()
    }
}

class MemorySettingsStore(initial: Settings = Settings()) : SettingsStore {
    private val _s = MutableStateFlow(initial)
    override val settings = _s.asStateFlow()
    override fun update(change: (Settings) -> Settings) = _s.update(change)
}

/**
 * Моніторинг у реальному часі: поки застосунок на екрані, кожні N секунд виконується
 * синхронізація; нові тривоги передаються в [notifier]. Інтервал береться з налаштувань.
 */
class RealtimeMonitor(private val repo: MonitoringRepository, private val settings: SettingsStore, private val notifier: AlarmNotifier, private val scope: CoroutineScope) {
    private var job: Job? = null
    val running get() = job?.isActive == true

    fun start() {
        if (running) return
        job = scope.launch {
            while (isActive) {
                repo.sync().onSuccess { r -> if (r.newAlarms.isNotEmpty() && settings.settings.value.notifications) notifier.notify(r.newAlarms) }
                delay(settings.settings.value.intervalSec * 1000L)
            }
        }
    }

    fun stop() { job?.cancel(); job = null }
}

/** Поточне місцезнаходження користувача (GPS/мережа) як Flow; null — немає дозволу. */
fun interface LocationSource { fun updates(): Flow<GeoPos?> }

class AndroidLocationSource(private val context: Context) : LocationSource {
    @SuppressLint("MissingPermission")
    override fun updates(): Flow<GeoPos?> {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted) return flowOf(null)
        return callbackFlow {
            val lm = context.getSystemService(LocationManager::class.java)
            val providers = lm.getProviders(true)
            providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }?.let { trySend(GeoPos(it.latitude, it.longitude)) }
            val listener = LocationListener { trySend(GeoPos(it.latitude, it.longitude)) }
            providers.forEach { runCatching { lm.requestLocationUpdates(it, 5_000L, 10f, listener, Looper.getMainLooper()) } }
            awaitClose { lm.removeUpdates(listener) }
        }
    }
}
