package ua.kpi.rgr.di

import android.content.Context
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import ua.kpi.rgr.data.local.AppDatabase
import ua.kpi.rgr.data.remote.ApiFactory
import ua.kpi.rgr.data.remote.TestPrkServer
import ua.kpi.rgr.data.repo.AttachmentRepository
import ua.kpi.rgr.data.repo.MonitoringRepository
import ua.kpi.rgr.data.repo.WeatherRepository
import ua.kpi.rgr.data.repo.WeatherSource
import ua.kpi.rgr.domain.Clock
import ua.kpi.rgr.monitor.AlarmNotifier
import ua.kpi.rgr.monitor.AndroidAlarmNotifier
import ua.kpi.rgr.monitor.AndroidLocationSource
import ua.kpi.rgr.monitor.LocationSource
import ua.kpi.rgr.monitor.PrefsSettingsStore
import ua.kpi.rgr.monitor.RealtimeMonitor
import ua.kpi.rgr.monitor.SettingsStore

/**
 * Ручне впровадження залежностей: усі об'єкти створюються один раз тут і передаються
 * у ViewModel через фабрики. Для тестів створюється той самий контейнер з базою в пам'яті,
 * фіксованим годинником і фейковими погодою та геолокацією.
 */
class AppContainer(
    val db: AppDatabase,
    val clock: Clock,
    val server: TestPrkServer,
    val weather: WeatherSource,
    val settings: SettingsStore,
    val location: LocationSource,
    val notifier: AlarmNotifier,
    val filesDir: File,
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    val monitoring = MonitoringRepository(db, ApiFactory.prkApi(server = server), clock)
    val attachments = AttachmentRepository(File(filesDir, "attachments"), db.attachments(), clock)
    val reportsDir = File(filesDir, "reports")
    val exportDir = File(filesDir, "export")
    val monitor = RealtimeMonitor(monitoring, settings, notifier, scope)

    companion object {
        fun android(context: Context): AppContainer {
            val clock = Clock { System.currentTimeMillis() }
            val db = AppDatabase.create(context)
            return AppContainer(
                db, clock, TestPrkServer(clock),
                WeatherRepository(ApiFactory.openMeteo(), db.weather(), clock),
                PrefsSettingsStore(context.getSharedPreferences("settings", Context.MODE_PRIVATE)),
                AndroidLocationSource(context), AndroidAlarmNotifier(context), context.filesDir
            )
        }
    }
}
