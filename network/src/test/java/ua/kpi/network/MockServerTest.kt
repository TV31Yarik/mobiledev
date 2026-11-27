package ua.kpi.network

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import ua.kpi.network.api.LoginRequest
import ua.kpi.network.auth.AuthInterceptor
import ua.kpi.network.auth.MockJwt
import ua.kpi.network.mock.FailureMode
import ua.kpi.network.mock.MockServerConfig

/**
 * Інтеграційні тести: справжній Retrofit + Gson + OkHttp проти mock-сервера.
 * Перевіряють парсинг JSON, видачу токена, захищені ресурси та HTTP-коди.
 */
class MockServerTest {
    private var token: String? = null
    private val api = ApiFactory.stationApi(AuthInterceptor { token })

    @Before fun setUp() {
        MockServerConfig.latencyMs = 0
        MockServerConfig.setMode(FailureMode.NONE)
        token = null
    }

    @Test fun stations_areParsedWithNestedObjects() = runBlocking {
        val stations = api.stations()
        assertEquals(5, stations.size)
        assertEquals(20, stations.first().turbines!!.size)
        assertEquals(46.63, stations.first().location!!.lat, 0.001)
    }

    @Test fun login_returnsTokenWithRole() = runBlocking {
        val r = api.login(LoginRequest("admin", "admin123"))
        assertEquals("admin", MockJwt.decode(r.token)!!.role)
        assertTrue(MockJwt.verify(r.token))
    }

    @Test fun secureResource_requiresToken() = runBlocking {
        try { api.secureReport(); fail("очікувалась помилка 401") } catch (e: HttpException) { assertEquals(401, e.code()) }
        token = api.login(LoginRequest("operator", "wind2024")).token
        assertEquals("ВЕС «Вітер-4»", api.secureReport().stationName)
    }

    @Test fun adminAction_forbiddenForOperator() = runBlocking {
        token = api.login(LoginRequest("operator", "wind2024")).token
        try { api.stopTurbine(3); fail("очікувалась помилка 403") } catch (e: HttpException) { assertEquals(403, e.code()) }
    }

    @Test fun failureMode_returnsHttpCode() = runBlocking {
        MockServerConfig.setMode(FailureMode.HTTP_503)
        try { api.stations(); fail() } catch (e: HttpException) { assertEquals(503, e.code()) }
    }
}
