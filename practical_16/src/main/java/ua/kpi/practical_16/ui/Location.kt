package ua.kpi.practical_16.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ua.kpi.geo.hasLocationPermission
import ua.kpi.geo.locationUpdates
import ua.kpi.practical_16.viewmodel.GeoViewModel
import ua.kpi.practical_16.viewmodel.LocationState

/**
 * Запит дозволу на геолокацію та запуск оновлень координат.
 * Якщо дозвіл уже є — одразу підписуємось на потік координат; інакше показуємо
 * системний діалог. Відмова обробляється: показується пояснення і кнопка повтору.
 */
@Composable
fun LocationController(vm: GeoViewModel) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) vm.startUpdates(locationUpdates(context)) else vm.onPermissionDenied()
    }
    val request = {
        launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    LaunchedEffect(Unit) {
        if (hasLocationPermission(context)) vm.startUpdates(locationUpdates(context)) else request()
    }
    val loc by vm.location.collectAsState()
    LocationStatus(loc, onRetry = request)
}

/** Рядок стану геолокації (координати / відмова у дозволі / помилка). */
@Composable
fun LocationStatus(loc: LocationState, onRetry: (() -> Unit)? = null) {
    when {
        loc.permissionDenied -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp)) {
                Text("Доступ до геолокації не надано. Мапа працює, але без вашої позиції і відстаней.", style = MaterialTheme.typography.bodySmall)
                onRetry?.let { TextButton(onClick = it) { Text("Надати дозвіл") } }
            }
        }
        loc.error != null -> Text("⚠ ${loc.error}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        loc.position != null -> Text("📍 Ваша позиція: %.4f, %.4f (оновлень: %d)".format(loc.position.lat, loc.position.lon, loc.updates),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        else -> Text("Визначення позиції…", style = MaterialTheme.typography.bodySmall)
    }
}
