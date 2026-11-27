package ua.kpi.network.mock

import com.google.gson.Gson
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import ua.kpi.network.api.AdminActionDto
import ua.kpi.network.api.ErrorDto
import ua.kpi.network.api.LoginRequest
import ua.kpi.network.api.LoginResponse
import ua.kpi.network.api.SecureReportDto
import ua.kpi.network.api.TaskDto
import ua.kpi.network.auth.MockJwt

/**
 * Вбудований mock-сервер REST API диспетчерської ВЕС.
 * Це OkHttp Interceptor, який стоїть останнім у ланцюжку і замість реальної
 * мережі формує HTTP-відповідь із JSON-тілом. Тому Retrofit, Gson, інші
 * Interceptor-и та обробка HTTP-кодів працюють так само, як із справжнім сервером.
 */
class MockApiInterceptor : Interceptor {
    private val gson = Gson()
    private val json = "application/json; charset=utf-8".toMediaType()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        Thread.sleep(MockServerConfig.latencyMs) // імітація мережевої затримки

        // 1. Імітація збоїв мережі та сервера
        when (MockServerConfig.failureMode) {
            FailureMode.OFFLINE -> throw UnknownHostException("Unable to resolve host \"${request.url.host}\"")
            FailureMode.TIMEOUT -> throw SocketTimeoutException("timeout")
            FailureMode.HTTP_400 -> return error(request, 400, "bad_request", "Некоректні параметри запиту")
            FailureMode.HTTP_401 -> return error(request, 401, "unauthorized", "Потрібна автентифікація")
            FailureMode.HTTP_403 -> return error(request, 403, "forbidden", "Доступ заборонено")
            FailureMode.HTTP_404 -> return error(request, 404, "not_found", "Ресурс не знайдено")
            FailureMode.HTTP_429 -> return error(request, 429, "rate_limited", "Забагато запитів")
            FailureMode.HTTP_500 -> return error(request, 500, "server_error", "Внутрішня помилка сервера")
            FailureMode.HTTP_503 -> return error(request, 503, "unavailable", "Сервіс тимчасово недоступний")
            FailureMode.MALFORMED_JSON -> return respond(request, 200, "{\"stations\": [ {\"id\": 1, \"name\": ")
            FailureMode.FLAKY -> if (MockServerConfig.flakyFailuresLeft > 0) {
                MockServerConfig.flakyFailuresLeft--
                return error(request, 503, "unavailable", "Тимчасовий збій, спробуйте ще раз")
            }
            FailureMode.NONE -> Unit
        }

        // 2. Маршрутизація: метод + шлях після /api/
        val path = request.url.encodedPath.substringAfter("/api/").trimEnd('/')
        val segments = path.split("/")
        return when {
            request.method == "GET" && path == "stations" -> respond(request, 200, gson.toJson(MockData.stations))
            request.method == "GET" && segments.size == 2 && segments[0] == "stations" -> {
                val station = MockData.stations.find { it.id.toString() == segments[1] }
                if (station == null) error(request, 404, "not_found", "Станцію не знайдено") else respond(request, 200, gson.toJson(station))
            }
            path == "tasks" && request.method == "GET" -> respond(request, 200, gson.toJson(MockData.tasks.toList()))
            path == "tasks" && request.method == "POST" -> {
                val task = readBody(request, TaskDto::class.java) ?: return error(request, 400, "bad_request", "Порожнє тіло запиту")
                respond(request, 201, gson.toJson(MockData.createTask(task)))
            }
            segments.size == 2 && segments[0] == "tasks" -> taskById(request, segments[1].toLongOrNull())
            path == "auth/login" && request.method == "POST" -> login(request)
            path.startsWith("secure/") || path.startsWith("admin/") -> protectedResource(request, path)
            else -> error(request, 404, "not_found", "Невідомий ресурс: $path")
        }
    }

    private fun taskById(request: Request, id: Long?): Response {
        if (id == null) return error(request, 400, "bad_request", "Некоректний id")
        return when (request.method) {
            "PUT" -> {
                val body = readBody(request, TaskDto::class.java) ?: return error(request, 400, "bad_request", "Порожнє тіло запиту")
                MockData.updateTask(id, body)?.let { respond(request, 200, gson.toJson(it)) }
                    ?: error(request, 404, "not_found", "Завдання $id не знайдено")
            }
            "DELETE" -> if (MockData.deleteTask(id)) respond(request, 204, "")
            else error(request, 404, "not_found", "Завдання $id не знайдено")
            else -> error(request, 405, "method_not_allowed", "Метод не підтримується")
        }
    }

    /** POST /auth/login: перевірка облікових даних і видача підписаного токена. */
    private fun login(request: Request): Response {
        val body = readBody(request, LoginRequest::class.java) ?: return error(request, 400, "bad_request", "Порожнє тіло запиту")
        val user = MockData.users[body.login.trim()]
        if (user == null || user.first != body.password) {
            return error(request, 401, "invalid_credentials", "Невірний логін або пароль")
        }
        val token = MockJwt.create(body.login.trim(), user.third, user.second, body.ttlSeconds)
        val exp = MockJwt.decode(token)!!.exp
        return respond(request, 200, gson.toJson(LoginResponse(token, user.second, user.third, exp)))
    }

    /** Захищені ресурси: перевірка токена (наявність, підпис, термін дії) і ролі. */
    private fun protectedResource(request: Request, path: String): Response {
        val header = request.header("Authorization")
            ?: return error(request, 401, "token_missing", "Токен відсутній. Увійдіть у систему")
        val token = header.removePrefix("Bearer ").trim()
        if (!MockJwt.verify(token)) return error(request, 401, "token_invalid", "Недійсний токен (підпис не збігається)")
        val claims = MockJwt.decode(token) ?: return error(request, 401, "token_invalid", "Не вдалося прочитати токен")
        if (claims.isExpired()) return error(request, 401, "token_expired", "Термін дії токена минув. Увійдіть повторно")

        return when {
            path == "secure/report" && request.method == "GET" -> respond(request, 200, gson.toJson(
                SecureReportDto(
                    generatedAt = System.currentTimeMillis(), stationName = "ВЕС «Вітер-4»",
                    energyTodayMwh = 612.4, availabilityPercent = 96.5,
                    alarms = listOf("Т-07: вібрація гондоли вище норми", "Т-12: очікує огляду лопатей"),
                    requestedBy = "${claims.name} (${claims.role})"
                )))
            path.startsWith("admin/") -> if (claims.role != "admin") {
                error(request, 403, "forbidden", "Дія доступна лише адміністратору (ваша роль: ${claims.role})")
            } else {
                val id = path.split("/").getOrNull(2)?.toIntOrNull() ?: 0
                respond(request, 200, gson.toJson(AdminActionDto("Турбіну Т-$id зупинено для обслуговування", id)))
            }
            else -> error(request, 404, "not_found", "Невідомий ресурс: $path")
        }
    }

    private fun <T> readBody(request: Request, type: Class<T>): T? = runCatching {
        val buffer = Buffer()
        request.body?.writeTo(buffer) ?: return null
        gson.fromJson(buffer.readUtf8(), type)
    }.getOrNull()

    private fun error(request: Request, code: Int, error: String, message: String) =
        respond(request, code, gson.toJson(ErrorDto(error, message)))

    private fun respond(request: Request, code: Int, body: String): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message(httpMessage(code))
        .body(body.toResponseBody(json))
        .build()

    private fun httpMessage(code: Int) = when (code) {
        200 -> "OK"; 201 -> "Created"; 204 -> "No Content"; 400 -> "Bad Request"; 401 -> "Unauthorized"
        403 -> "Forbidden"; 404 -> "Not Found"; 405 -> "Method Not Allowed"; 429 -> "Too Many Requests"
        500 -> "Internal Server Error"; 503 -> "Service Unavailable"; else -> "HTTP $code"
    }
}
