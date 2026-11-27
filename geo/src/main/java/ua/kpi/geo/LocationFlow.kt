package ua.kpi.geo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Чи надано дозвіл на геолокацію (точну або приблизну). */
fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/**
 * Оновлення геолокації як Flow (callbackFlow перетворює колбеки LocationManager на потік).
 * Спершу надсилається остання відома позиція, далі — нові координати від GPS і мережі
 * (не частіше ніж раз на 5 с або 10 м). Коли збирач потоку зупиняється (екран закрито),
 * awaitClose знімає підписку — батарея не витрачається.
 */
@SuppressLint("MissingPermission") // дозвіл перевіряється викликачем через hasLocationPermission
fun locationUpdates(context: Context): Flow<GeoPos> = callbackFlow {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).filter { lm.isProviderEnabled(it) }
    if (providers.isEmpty()) {
        close(IllegalStateException("Геолокацію вимкнено в налаштуваннях пристрою"))
        return@callbackFlow
    }
    providers.mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }?.let { trySend(GeoPos(it.latitude, it.longitude)) }
    val listener = LocationListener { loc -> trySend(GeoPos(loc.latitude, loc.longitude)) }
    providers.forEach { lm.requestLocationUpdates(it, 5000L, 10f, listener, Looper.getMainLooper()) }
    awaitClose { lm.removeUpdates(listener) }
}
