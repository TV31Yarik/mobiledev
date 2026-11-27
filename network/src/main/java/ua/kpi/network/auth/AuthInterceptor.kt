package ua.kpi.network.auth

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Interceptor Retrofit/OkHttp: автоматично додає заголовок
 * Authorization: Bearer <token> до кожного запиту, якщо токен є.
 * Токен береться через лямбду, тож завжди використовується актуальне значення зі сховища.
 */
class AuthInterceptor(private val tokenProvider: () -> String?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val request = if (token.isNullOrBlank()) chain.request()
        else chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        return chain.proceed(request)
    }
}
