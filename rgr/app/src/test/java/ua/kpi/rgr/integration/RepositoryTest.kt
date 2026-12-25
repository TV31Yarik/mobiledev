package ua.kpi.rgr.integration

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ua.kpi.rgr.TestClock
import ua.kpi.rgr.TestData
import ua.kpi.rgr.data.local.AppDatabase
import ua.kpi.rgr.data.local.ReadingEntity
import ua.kpi.rgr.data.remote.ApiFactory
import ua.kpi.rgr.data.remote.AppError
import ua.kpi.rgr.data.remote.ServerMode
import ua.kpi.rgr.data.remote.TestPrkServer
import ua.kpi.rgr.data.repo.MonitoringRepository
import ua.kpi.rgr.data.repo.WeatherRepository
import ua.kpi.rgr.domain.RadiationLevel
import ua.kpi.rgr.domain.Time

/**
 * Інтеграційні тести шару даних: справжні Room (у пам'яті), Retrofit і Gson.
 * Мережа — або вбудований тестовий сервер (TestPrkServer), або MockWebServer зі сценарієм відповідей.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepositoryTest {
    private lateinit var db: AppDatabase
    private val clock = TestClock()
    private val server = TestPrkServer(clock)
    private lateinit var repo: MonitoringRepository

    @Before fun setUp() {
        db = AppDatabase.inMemory(ApplicationProvider.getApplicationContext())
        repo = MonitoringRepository(db, ApiFactory.prkApi(server = server), clock)
    }

    @After fun tearDown() = db.close()

    @Test fun firstSync_loadsPostsAndTwoDays_andDetectsAlarms() = runTest {
        val r = repo.sync().getOrThrow()
        assertEquals(8, repo.posts.first().size)
        assertEquals(48 * 8, r.newReadings)
        // 4 грудня на сховищі ВЯП: підвищений рівень, потім небезпечний
        assertEquals(listOf(RadiationLevel.ELEVATED, RadiationLevel.ALARM), r.newAlarms.filter { it.postId == "S1" }.sortedBy { it.timeMillis }.map { it.level }.takeLast(2))
        assertEquals(RadiationLevel.ALARM, repo.latest.first().first { it.postId == "S1" }.level)
        assertNotNull(repo.status.value.lastSuccess)
    }

    @Test fun secondSync_fetchesOnlyNewHours_withoutDuplicates() = runTest {
        repo.sync()
        clock.time += 2 * Time.HOUR
        val r = repo.sync().getOrThrow()
        assertEquals(2 * 8, r.newReadings)
        assertEquals(0, repo.sync().getOrThrow().newReadings)
    }

    @Test fun offline_keepsCachedData_andReportsError() = runTest {
        repo.sync()
        server.mode = ServerMode.OFFLINE
        clock.time += Time.HOUR
        val r = repo.sync()
        assertTrue(r.isFailure)
        assertTrue(repo.status.value.error is AppError.Offline)
        assertEquals(8, repo.latest.first().size)          // дані з бази залишилися
    }

    @Test fun serverErrors_areMapped() = runTest {
        server.mode = ServerMode.ERROR_500
        repo.sync(); assertEquals(500, (repo.status.value.error as AppError.Http).code)
        server.mode = ServerMode.MALFORMED
        db.posts().upsert(ua.kpi.rgr.domain.Station.posts.map { ua.kpi.rgr.data.local.PostEntity.of(it) })
        repo.sync(); assertTrue(repo.status.value.error is AppError.Parse)
    }

    @Test fun manualReading_savedOffline_uploadedOnNextSync() = runTest {
        repo.sync()
        server.mode = ServerMode.OFFLINE
        assertFalse(repo.addManual("Z1", 0.42, "переносний дозиметр"))
        assertEquals(1, db.readings().unsynced().size)
        assertTrue(repo.alarms.first().any { it.postId == "Z1" && it.level == RadiationLevel.ELEVATED })
        server.mode = ServerMode.NORMAL
        repo.sync()
        assertEquals(0, db.readings().unsynced().size)
    }

    @Test fun dao_uniqueIndex_and_latestQuery() = runTest {
        db.posts().upsert(ua.kpi.rgr.domain.Station.posts.map { ua.kpi.rgr.data.local.PostEntity.of(it) })
        val ids = db.readings().insertAll(listOf(ReadingEntity(postId = "P1", timeMillis = 1000, doseRate = 0.1), ReadingEntity(postId = "P1", timeMillis = 1000, doseRate = 0.2),
            ReadingEntity(postId = "P1", timeMillis = 2000, doseRate = 0.3)))
        assertEquals(-1L, ids[1])                                    // дублікат проігноровано
        assertEquals(0.3, db.readings().observeLatest().first().single().doseRate, 0.0)
    }

    @Test fun mockWebServer_retryOn503_thenSuccess() = runTest {
        val mock = MockWebServer()
        mock.enqueue(MockResponse().setResponseCode(503).setBody("{\"error\":\"busy\"}"))
        mock.enqueue(MockResponse().setBody("""[{"id":"P1","name":"ПРК-1","type":"UNIT","x_km":0,"y_km":0,"lat":49.05,"lon":31.4}]"""))
        mock.enqueue(MockResponse().setBody("""{"server_time":1,"readings":[{"post_id":"P1","time":${TestData.NOW},"dose_usv_h":0.15},{"post_id":"P1","time":null,"dose_usv_h":0.2},{"post_id":"P1","time":5,"dose_usv_h":-4}]}"""))
        mock.start()
        val r = MonitoringRepository(db, ApiFactory.prkApi(mock.url("/api/").toString()), clock).sync().getOrThrow()
        assertEquals(1, r.newReadings)                               // некоректні записи відфільтровано
        assertEquals(3, mock.requestCount)                           // 503 → повтор → posts, readings
        assertTrue(mock.takeRequest().path!!.endsWith("/posts"))
        mock.shutdown()
    }

    @Test fun weather_cacheTtl_and_fallback() = runTest {
        val mock = MockWebServer()
        val body = """{"hourly":{"time":[${TestData.NOW / 1000 - 3600},${TestData.NOW / 1000}],"temperature_2m":[1.0,2.0],"wind_speed_10m":[3.0,4.0],"wind_direction_10m":[180,200],"precipitation":[0,0.6]}}"""
        mock.enqueue(MockResponse().setBody(body)); mock.enqueue(MockResponse().setResponseCode(500))
        mock.start()
        val w = WeatherRepository(ApiFactory.openMeteo(mock.url("/").toString()), db.weather(), clock)
        val first = w.current(false).getOrThrow()
        assertEquals(200.0, first.windFromDeg, 0.0); assertFalse(first.fromCache)
        assertTrue(w.current(false).getOrThrow().fromCache)          // кеш свіжий — запиту немає
        assertEquals(1, mock.requestCount)
        clock.time += Time.HOUR
        val fallback = w.current(false).getOrThrow()                 // сервер 500 → дані з кешу
        assertTrue(fallback.fromCache); assertEquals(2, mock.requestCount)
        assertTrue(mock.takeRequest().path!!.contains("wind_direction_10m"))
        mock.shutdown()
    }
}
