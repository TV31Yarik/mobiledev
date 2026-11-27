package ua.kpi.network

import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ua.kpi.network.api.OpenMeteoApi
import ua.kpi.network.api.WindStationApi
import ua.kpi.network.mock.MockApiInterceptor

/**
 * Фабрика Retrofit-клієнтів.
 * Ланцюжок OkHttp: [додаткові interceptor-и, напр. Auth] → логування → mock-сервер.
 * GsonConverterFactory перетворює JSON ↔ Kotlin-об'єкти.
 */
object ApiFactory {
    const val MOCK_BASE_URL = "https://mock.wind-station.ua/api/"
    const val OPEN_METEO_BASE_URL = "https://api.open-meteo.com/"

    private fun logging() = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }

    /** Клієнт API диспетчерської (відповідає вбудований mock-сервер). */
    fun stationApi(vararg interceptors: Interceptor): WindStationApi {
        val client = OkHttpClient.Builder()
            .apply { interceptors.forEach { addInterceptor(it) } }
            .addInterceptor(logging())
            .addInterceptor(MockApiInterceptor()) // останній: формує відповідь замість мережі
            .callTimeout(15, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(MOCK_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WindStationApi::class.java)
    }

    /** Клієнт реального публічного API Open-Meteo (потрібен Інтернет). */
    fun openMeteoApi(vararg interceptors: Interceptor): OpenMeteoApi {
        val client = OkHttpClient.Builder()
            .apply { interceptors.forEach { addInterceptor(it) } }
            .addInterceptor(logging())
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(OPEN_METEO_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenMeteoApi::class.java)
    }
}
