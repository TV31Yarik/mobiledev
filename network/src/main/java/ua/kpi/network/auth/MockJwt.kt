package ua.kpi.network.auth

import com.google.gson.Gson
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Дані, закодовані в токені (payload JWT).
 * @property exp час завершення дії, секунди Unix
 */
data class TokenClaims(val sub: String, val name: String, val role: String, val exp: Long) {
    fun isExpired(nowSeconds: Long = System.currentTimeMillis() / 1000) = nowSeconds >= exp
    fun secondsLeft(nowSeconds: Long = System.currentTimeMillis() / 1000) = (exp - nowSeconds).coerceAtLeast(0)
}

/**
 * Тестовий (mocked) JWT: header.payload.signature у Base64URL,
 * підпис — HMAC-SHA256 із секретом «сервера». Формат той самий, що в
 * справжніх JWT, тож клієнт працює з ним так само (читає роль і термін дії).
 */
object MockJwt {
    private const val SECRET = "wind-station-demo-secret-key"
    private val gson = Gson()
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun create(sub: String, name: String, role: String, ttlSeconds: Long, nowSeconds: Long = System.currentTimeMillis() / 1000): String {
        val header = encode("""{"alg":"HS256","typ":"JWT"}""")
        val payload = encode(gson.toJson(TokenClaims(sub, name, role, nowSeconds + ttlSeconds)))
        return "$header.$payload.${sign("$header.$payload")}"
    }

    /** Розбір токена без перевірки підпису (як робить клієнт: лише читає claims). */
    fun decode(token: String): TokenClaims? = runCatching {
        val parts = token.split(".")
        require(parts.size == 3)
        gson.fromJson(String(decoder.decode(parts[1])), TokenClaims::class.java)
    }.getOrNull()

    /** Перевірка підпису (як робить сервер): чи токен не підроблено. */
    fun verify(token: String): Boolean {
        val parts = token.split(".")
        return parts.size == 3 && sign("${parts[0]}.${parts[1]}") == parts[2]
    }

    private fun encode(json: String) = encoder.encodeToString(json.toByteArray())

    private fun sign(data: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(SECRET.toByteArray(), "HmacSHA256"))
        return encoder.encodeToString(mac.doFinal(data.toByteArray()))
    }
}
