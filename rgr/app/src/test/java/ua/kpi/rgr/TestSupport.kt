package ua.kpi.rgr

import android.content.Context
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.flowOf
import ua.kpi.rgr.data.local.AppDatabase
import ua.kpi.rgr.data.remote.TestPrkServer
import ua.kpi.rgr.data.repo.WeatherSource
import ua.kpi.rgr.di.AppContainer
import ua.kpi.rgr.domain.Clock
import ua.kpi.rgr.domain.GeoPos
import ua.kpi.rgr.domain.Time
import ua.kpi.rgr.domain.Weather
import ua.kpi.rgr.monitor.MemorySettingsStore
import ua.kpi.rgr.monitor.Settings

/** Спільні тестові дані: фіксований час (4 грудня, підвищення фону на сховищі ВЯП) і погода. */
object TestData {
    val NOW: Long = Time.of(2026, 12, 4, 16, 40)
    val WEATHER = Weather(Time.of(2026, 12, 4, 16), 1.8, 4.2, 200.0, 0.0, NOW)
    val RAIN = WEATHER.copy(precipitationMm = 1.4)
    /** Точка користувача — на дорозі між станцією і смт Світанок. */
    val USER = GeoPos(49.0700, 31.3400)
}

/** Мутований годинник для тестів, де час має «йти». */
class TestClock(var time: Long = TestData.NOW) : Clock { override fun now() = time }

/** Контейнер залежностей застосунку для тестів: база в пам'яті, вбудований сервер, фейкові погода й геолокація. */
fun testContainer(
    context: Context,
    dir: File,
    clock: Clock = TestClock(),
    weather: Weather? = TestData.WEATHER,
    user: GeoPos? = TestData.USER,
    settings: Settings = Settings(author = "Черговий Гребенюк Я.В.")
) = AppContainer(
    AppDatabase.inMemory(context), clock, TestPrkServer(clock),
    WeatherSource { if (weather != null) Result.success(weather) else Result.failure(java.io.IOException("offline")) },
    MemorySettingsStore(settings), { flowOf(user) }, { }, dir, CoroutineScope(SupervisorJob() + Dispatchers.IO)
)
