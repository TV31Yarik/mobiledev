package ua.kpi.practical_12.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Перевірка наявності підключення перед виконанням запиту. */
interface NetworkMonitor {
    fun isOnline(): Boolean
}

/** Реальна перевірка через ConnectivityManager: є мережа з доступом до Інтернету. */
class AndroidNetworkMonitor(context: Context) : NetworkMonitor {
    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    override fun isOnline(): Boolean {
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

/**
 * Обгортка для демонстрації: перемикач «Режим без мережі» імітує
 * відсутність підключення, не вимикаючи Wi-Fi на пристрої.
 */
class DemoNetworkMonitor(private val real: NetworkMonitor?) : NetworkMonitor {
    @Volatile var simulateOffline = false
    override fun isOnline() = !simulateOffline && (real?.isOnline() ?: true)
}
