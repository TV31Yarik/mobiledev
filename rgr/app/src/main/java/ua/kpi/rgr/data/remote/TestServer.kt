package ua.kpi.rgr.data.remote

import com.google.gson.Gson
import java.net.UnknownHostException
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import ua.kpi.rgr.data.remote.dto.ErrorDto
import ua.kpi.rgr.data.remote.dto.PostDto
import ua.kpi.rgr.data.remote.dto.ReadingDto
import ua.kpi.rgr.data.remote.dto.ReadingsPage
import ua.kpi.rgr.domain.Clock
import ua.kpi.rgr.domain.ReadingGenerator
import ua.kpi.rgr.domain.Station
import ua.kpi.rgr.domain.Time

/** Режими збою тестового сервера (перемикаються в налаштуваннях для перевірки обробки помилок). */
enum class ServerMode(val title: String) {
    NORMAL("Працює"), OFFLINE("Немає мережі"), ERROR_500("Помилка 500"), ERROR_503("Перевантажений 503"), MALFORMED("Пошкоджений JSON")
}

/**
 * Тестовий сервер мережі ПРК, вбудований у застосунок як останній OkHttp Interceptor.
 * Він відповідає на HTTP-запити Retrofit справжніми JSON-відповідями, тож весь мережевий шар
 * (Retrofit, Gson, коди помилок) працює так само, як зі справжнім сервером. Дані — з ReadingGenerator;
 * сервер «знає» лише години, що вже минули за годинником [clock].
 */
class TestPrkServer(private val clock: Clock, var mode: ServerMode = ServerMode.NORMAL) : Interceptor {
    private val gson = Gson()
    private val json = "application/json; charset=utf-8".toMediaType()
    /** Найдавніший час, який віддає сервер (архів за 30 діб). */
    private val archive = 30 * Time.DAY

    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        fun respond(code: Int, body: String) = Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(code)
            .message(if (code < 400) "OK" else "Error").body(body.toResponseBody(json)).build()
        fun error(code: Int, msg: String) = respond(code, gson.toJson(ErrorDto("error_$code", msg)))

        when (mode) {
            ServerMode.OFFLINE -> throw UnknownHostException("Unable to resolve host \"${req.url.host}\"")
            ServerMode.ERROR_500 -> return error(500, "Внутрішня помилка сервера")
            ServerMode.ERROR_503 -> return error(503, "Сервер перевантажений, спробуйте пізніше")
            ServerMode.MALFORMED -> return respond(200, "{\"server_time\": 1, \"readings\": [ {\"post_id\": ")
            ServerMode.NORMAL -> Unit
        }
        val path = req.url.encodedPath.substringAfter("/api/").trimEnd('/')
        val now = clock.now()
        return when {
            req.method == "GET" && path == "posts" -> respond(200, gson.toJson(Station.posts.map {
                PostDto(it.id, it.name, it.type.name, it.xKm, it.yKm, it.pos.lat, it.pos.lon)
            }))
            req.method == "GET" && path == "readings" -> {
                val since = req.url.queryParameter("since")?.toLongOrNull() ?: return error(400, "Параметр since обов'язковий")
                val from = maxOf(since, now - archive)
                val list = ReadingGenerator.readings(from, now).map { ReadingDto(it.postId, it.timeMillis, it.doseRate) }
                respond(200, gson.toJson(ReadingsPage(now, list)))
            }
            req.method == "POST" && path == "readings" -> {
                val body = Buffer().also { req.body?.writeTo(it) }.readUtf8()
                val dto = runCatching { gson.fromJson(body, ReadingDto::class.java) }.getOrNull()
                if (dto?.postId == null || Station.post(dto.postId) == null || dto.doseRate == null) error(422, "Некоректний вимір")
                else respond(201, gson.toJson(dto.copy(source = "MANUAL")))
            }
            else -> error(404, "Невідомий ресурс: $path")
        }
    }
}
