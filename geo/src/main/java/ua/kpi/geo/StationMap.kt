package ua.kpi.geo

import android.graphics.drawable.GradientDrawable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.cos
import kotlin.math.roundToInt
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/** Режим мапи: OpenStreetMap (потрібен Інтернет) або офлайн-схема. */
enum class MapMode(val title: String) { OSM("Мапа OSM"), SCHEMATIC("Схема (офлайн)") }

/** Колір маркера за типом об'єкта. */
fun ObjectType.color(): Color = when (this) {
    ObjectType.WIND_FARM -> Color(0xFF1565C0)
    ObjectType.SUBSTATION -> Color(0xFF6A1B9A)
    ObjectType.STORAGE -> Color(0xFF2E7D32)
    ObjectType.MET_MAST -> Color(0xFFEF6C00)
}

/**
 * Мапа енергетичних об'єктів з маркерами, поточною позицією користувача
 * та спливаючим вікном (InfoWindow) для вибраного об'єкта.
 * @param selectedId вибраний об'єкт: мапа фокусується на ньому і підсвічує маркер
 * @param onMarkerClick натискання на маркер (для синхронізації зі списком)
 */
@Composable
fun StationMap(
    objects: List<EnergyObject>,
    selectedId: Int?,
    userLocation: GeoPos?,
    mode: MapMode,
    onMarkerClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    when (mode) {
        MapMode.OSM -> OsmMap(objects, selectedId, userLocation, onMarkerClick, modifier)
        MapMode.SCHEMATIC -> SchematicMap(objects, selectedId, userLocation, onMarkerClick, modifier)
    }
}

/** Кольорова кругла іконка маркера для osmdroid. */
private fun markerIcon(color: Color, selected: Boolean) = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(color.toArgb())
    setStroke(if (selected) 8 else 4, if (selected) android.graphics.Color.YELLOW else android.graphics.Color.WHITE)
    val size = if (selected) 64 else 40
    setSize(size, size)
}

/**
 * OpenStreetMap через osmdroid (MapView у Compose через AndroidView).
 * update викликається при кожній зміні параметрів: маркери перебудовуються,
 * вибраний об'єкт відкриває InfoWindow і мапа анімовано переміщується до нього.
 */
@Composable
private fun OsmMap(objects: List<EnergyObject>, selectedId: Int?, user: GeoPos?, onMarkerClick: (Int) -> Unit, modifier: Modifier) {
    var lastFocused by remember { mutableStateOf<Int?>(null) }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            MapView(ctx).apply {
                setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(6.0)
                controller.setCenter(GeoPoint(48.4, 31.2))
            }
        },
        update = { map ->
            map.overlays.clear()
            objects.forEach { o ->
                val marker = Marker(map).apply {
                    position = GeoPoint(o.pos.lat, o.pos.lon)
                    title = o.name
                    snippet = "${o.type.title} · ${o.region} обл.<br>${o.description}<br>Потужність: %.1f / %.0f МВт · %s"
                        .format(o.forecastMw, o.capacityMw, o.status.title)
                    icon = markerIcon(o.type.color(), o.id == selectedId)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    setOnMarkerClickListener { m, _ -> onMarkerClick(o.id); m.showInfoWindow(); true }
                }
                map.overlays.add(marker)
                if (o.id == selectedId) marker.showInfoWindow()
            }
            user?.let { u ->
                map.overlays.add(Marker(map).apply {
                    position = GeoPoint(u.lat, u.lon)
                    title = "Ви тут"
                    icon = markerIcon(Color(0xFFD32F2F), true)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                })
            }
            // Фокус на вибраному об'єкті (лише при зміні вибору, щоб не заважати жестам користувача)
            if (selectedId != null && selectedId != lastFocused) {
                objects.find { it.id == selectedId }?.let { map.controller.animateTo(GeoPoint(it.pos.lat, it.pos.lon), 8.0, 600L) }
            }
            lastFocused = selectedId
            map.invalidate()
        }
    )
}

/**
 * Офлайн-схема: контур України, обласні центри та маркери на Canvas
 * (рівнокутна проєкція з поправкою cos(φ)). Працює без Інтернету;
 * при виборі об'єкта виконується плавне наближення до нього.
 */
@Composable
private fun SchematicMap(objects: List<EnergyObject>, selectedId: Int?, user: GeoPos?, onMarkerClick: (Int) -> Unit, modifier: Modifier) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val selected = objects.find { it.id == selectedId }
    val zoom by animateFloatAsState(if (selected != null) 1.8f else 1f, tween(600), label = "zoom")
    val focusLat by animateFloatAsState((selected?.pos?.lat ?: 48.4).toFloat(), tween(600), label = "lat")
    val focusLon by animateFloatAsState((selected?.pos?.lon ?: 31.3).toFloat(), tween(600), label = "lon")
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    // Проєкція: географічні координати → пікселі з урахуванням масштабу та центру фокусу
    fun project(p: GeoPos): Offset {
        val k = cos(Math.toRadians(48.5)).toFloat()
        val spanLon = 19f / zoom
        val scale = size.width / (spanLon * k)
        val x = size.width / 2f + ((p.lon.toFloat() - focusLon) * k) * scale
        val y = size.height / 2f - (p.lat.toFloat() - focusLat) * scale
        return Offset(x, y)
    }

    Box(modifier.onSizeChanged { size = it }) {
        Canvas(
            Modifier.matchParentSize().pointerInput(objects, zoom, focusLat, focusLon, size) {
                detectTapGestures { tap ->
                    // Пошук найближчого маркера в радіусі 28 dp
                    val hit = objects.minByOrNull { (project(it.pos) - tap).getDistance() }
                    if (hit != null && (project(hit.pos) - tap).getDistance() < 28.dp.toPx()) onMarkerClick(hit.id)
                }
            }
        ) {
            drawRect(Color(0xFFB3E5FC)) // море
            val path = Path()
            UKRAINE_OUTLINE.forEachIndexed { i, (lon, lat) ->
                val o = project(GeoPos(lat, lon))
                if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
            }
            path.close()
            drawPath(path, Color(0xFFE8F5E9))
            drawPath(path, Color(0xFF81C784), style = Stroke(2f))
            CITIES.forEach { (name, p) ->
                val o = project(p)
                drawCircle(Color(0xFF616161), 3f, o)
                drawText(textMeasurer, name, o + Offset(5f, -18f), TextStyle(fontSize = 9.sp, color = Color(0xFF616161)))
            }
            objects.forEach { obj ->
                val o = project(obj.pos)
                val isSel = obj.id == selectedId
                if (isSel) drawCircle(Color(0x66FFEB3B), 26f, o)
                drawCircle(Color.White, if (isSel) 15f else 11f, o)
                drawCircle(obj.type.color(), if (isSel) 12f else 8f, o)
            }
            user?.let {
                val o = project(it)
                drawCircle(Color(0x33D32F2F), 30f, o)
                drawCircle(Color.White, 10f, o)
                drawCircle(Color(0xFFD32F2F), 7f, o)
            }
        }
        // InfoWindow — картка поруч з вибраним маркером
        if (selected != null && size != IntSize.Zero) {
            val o = project(selected.pos)
            Card(
                modifier = Modifier.offset { IntOffset((o.x - with(density) { 90.dp.toPx() }).roundToInt().coerceAtLeast(0), (o.y + with(density) { 18.dp.toPx() }).roundToInt()) }
                    .widthIn(max = 200.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(Modifier.padding(8.dp)) {
                    Text(selected.name, style = MaterialTheme.typography.labelLarge)
                    Text("${selected.type.short} · ${selected.status.title}", style = MaterialTheme.typography.bodySmall)
                    Text("%.1f з %.0f МВт".format(selected.forecastMw, selected.capacityMw), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (user != null) Text("● Ви тут", color = Color(0xFFD32F2F), style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(6.dp))
    }
}

/**
 * Налаштування osmdroid: User-Agent (вимога політики тайлів OSM) і кеш тайлів
 * у приватній теці застосунку. Викликається один раз в Activity.
 */
fun initOsm(context: android.content.Context) {
    val cfg = org.osmdroid.config.Configuration.getInstance()
    cfg.userAgentValue = context.packageName
    cfg.osmdroidBasePath = context.cacheDir
    cfg.osmdroidTileCache = java.io.File(context.cacheDir, "osm_tiles")
}
