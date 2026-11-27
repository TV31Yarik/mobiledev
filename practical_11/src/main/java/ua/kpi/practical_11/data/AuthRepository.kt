package ua.kpi.practical_11.data

import android.content.Context
import com.google.gson.Gson
import java.io.IOException
import retrofit2.HttpException
import ua.kpi.network.api.AdminActionDto
import ua.kpi.network.api.ErrorDto
import ua.kpi.network.api.LoginRequest
import ua.kpi.network.api.SecureReportDto
import ua.kpi.network.api.WindStationApi
import ua.kpi.network.auth.MockJwt
import ua.kpi.network.auth.TokenClaims

/** Сховище токена. Інтерфейс дозволяє підміняти реалізацію (SharedPreferences, пам'ять). */
interface TokenStorage {
    fun get(): String?
    fun save(token: String)
    fun clear()
}

/** Збереження токена в SharedPreferences: токен переживає перезапуск застосунку. */
class PrefsTokenStorage(context: Context) : TokenStorage {
    private val prefs = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
    override fun get(): String? = prefs.getString("token", null)
    override fun save(token: String) { prefs.edit().putString("token", token).apply() }
    override fun clear() { prefs.edit().remove("token").apply() }
}

class InMemoryTokenStorage(private var token: String? = null) : TokenStorage {
    override fun get() = token
    override fun save(token: String) { this.token = token }
    override fun clear() { token = null }
}

/** Ролі користувачів і доступні їм можливості (розмежування доступу в UI). */
enum class Role(val code: String, val title: String) {
    ADMIN("admin", "адміністратор"), OPERATOR("operator", "оператор"), VIEWER("viewer", "спостерігач");

    val canSeeReport get() = this != VIEWER
    val canControlTurbines get() = this == ADMIN
    val canManageUsers get() = this == ADMIN

    companion object { fun of(code: String?) = entries.find { it.code == code } ?: VIEWER }
}

/** Поточна сесія: токен і розкодовані з нього дані (claims). */
data class Session(val token: String, val claims: TokenClaims) {
    val role: Role get() = Role.of(claims.role)
}

/** Помилка автентифікації/авторизації з повідомленням для користувача. */
class AuthException(val code: Int, message: String) : Exception(message)

/**
 * Репозиторій автентифікації: вхід через API, збереження токена,
 * доступ до захищених ресурсів. Токен додається до запитів автоматично —
 * AuthInterceptor у Retrofit-клієнті читає його з того самого TokenStorage.
 */
class AuthRepository(private val api: WindStationApi, private val storage: TokenStorage) {
    private val gson = Gson()

    /** Поточна сесія з токена у сховищі (null — не авторизований). */
    fun currentSession(): Session? = storage.get()?.let { t -> MockJwt.decode(t)?.let { Session(t, it) } }

    suspend fun login(login: String, password: String, ttlSeconds: Long): Result<Session> = call {
        val response = api.login(LoginRequest(login.trim(), password, ttlSeconds))
        storage.save(response.token)
        Session(response.token, MockJwt.decode(response.token)!!)
    }

    suspend fun secureReport(): Result<SecureReportDto> = call { api.secureReport() }
    suspend fun stopTurbine(id: Int): Result<AdminActionDto> = call { api.stopTurbine(id) }

    fun logout() = storage.clear()

    /** Демонстрація: пошкодження підпису токена (сервер має відповісти 401). */
    fun corruptToken() { storage.get()?.let { storage.save(it.dropLast(4) + "abcd") } }

    /** Обгортка викликів: HTTP-помилки перетворюються на AuthException з текстом від сервера. */
    private suspend fun <T> call(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: HttpException) {
        val body = e.response()?.errorBody()?.string()
        val message = runCatching { gson.fromJson(body, ErrorDto::class.java)?.message }.getOrNull() ?: "HTTP ${e.code()}"
        if (e.code() == 401) storage.get()?.let { t -> if (MockJwt.decode(t)?.isExpired() == true) storage.clear() }
        Result.failure(AuthException(e.code(), message))
    } catch (e: IOException) {
        Result.failure(AuthException(0, "Помилка мережі: ${e.message}"))
    }
}
