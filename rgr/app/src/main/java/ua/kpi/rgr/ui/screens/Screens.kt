package ua.kpi.rgr.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ua.kpi.rgr.BuildConfig
import ua.kpi.rgr.data.remote.ServerMode
import ua.kpi.rgr.data.repo.SyncStatus
import ua.kpi.rgr.domain.GeoMath
import ua.kpi.rgr.domain.Meteo
import ua.kpi.rgr.domain.PostType
import ua.kpi.rgr.domain.RadiationAnalyzer
import ua.kpi.rgr.domain.RadiationLevel
import ua.kpi.rgr.domain.RadiationNorms
import ua.kpi.rgr.domain.ReadingSource
import ua.kpi.rgr.domain.Station
import ua.kpi.rgr.domain.Time
import ua.kpi.rgr.domain.UnitStatus
import ua.kpi.rgr.domain.Weather
import ua.kpi.rgr.monitor.ThemeMode
import ua.kpi.rgr.ui.AddReadingViewModel
import ua.kpi.rgr.ui.AlarmsViewModel
import ua.kpi.rgr.ui.AnalyticsViewModel
import ua.kpi.rgr.ui.DashboardViewModel
import ua.kpi.rgr.ui.DocumentsViewModel
import ua.kpi.rgr.ui.MapViewModel
import ua.kpi.rgr.ui.Period
import ua.kpi.rgr.ui.PostDetailsViewModel
import ua.kpi.rgr.ui.PostLive
import ua.kpi.rgr.ui.PostSort
import ua.kpi.rgr.ui.PostsViewModel
import ua.kpi.rgr.ui.SettingsViewModel
import ua.kpi.rgr.ui.WeatherState
import ua.kpi.rgr.ui.components.DoseGauge
import ua.kpi.rgr.ui.components.ForecastChart
import ua.kpi.rgr.ui.components.LevelChip
import ua.kpi.rgr.ui.components.StationMap
import ua.kpi.rgr.ui.components.color
import ua.kpi.rgr.ui.theme.LevelAlarm
import ua.kpi.rgr.ui.theme.LevelElevated
import ua.kpi.rgr.ui.theme.LevelNormal
import java.util.Locale

/** Теги для UI-тестів. */
object Tags {
    const val DOSE_FIELD = "doseField"; const val SAVE = "save"; const val FORM_ERROR = "formError"
    const val SEARCH = "search"; const val POST_ROW = "postRow_"; const val WORST = "worst"
}

private fun f3(v: Double) = "%.3f".format(Locale.US, v)

@Composable
private fun Page(content: @Composable () -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)) { content() }

@Composable
private fun SectionTitle(text: String) = Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))

@Composable
fun SyncBanner(s: SyncStatus) {
    val err = s.error
    val text = when {
        s.running -> "Синхронізація з мережею ПРК…"
        err != null -> err.message
        s.lastSuccess != null -> "Дані оновлено о ${Time.time(s.lastSuccess)}"
        else -> "Дані ще не синхронізовано"
    }
    Row(Modifier.fillMaxWidth().background(if (err != null) LevelElevated.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer)
        .padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(if (err != null) LevelElevated else LevelNormal, CircleShape)); Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PostRow(p: PostLive, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).testTag(Tags.POST_ROW + p.post.id).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(p.level.color(), CircleShape)); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(p.post.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("${p.post.type.title} · %.1f км від реактора".format(Locale.US, p.post.distanceKm) + (p.latest?.let { " · ${Time.time(it.timeMillis)}" } ?: ""),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(p.latest?.let { f3(it.doseRate) } ?: "—", color = p.level.color(), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WeatherCard(w: WeatherState) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Метеоумови на майданчику", style = MaterialTheme.typography.labelLarge)
            val wx = w.weather
            if (wx == null) Text(w.error ?: if (w.loading) "Завантаження…" else "Немає даних", style = MaterialTheme.typography.bodySmall)
            else {
                Text("%.1f °C · вітер %.1f м/с з %s · опади %.1f мм/год".format(Locale.US, wx.temperatureC, wx.windSpeedMs, GeoMath.compass(wx.windFromDeg), wx.precipitationMm),
                    style = MaterialTheme.typography.bodyMedium)
                val down = Meteo.downwindPosts(wx, Station.posts)
                Text(if (down.isEmpty()) "Постів у секторі переносу немає" else "За вітром: ${down.joinToString { it.name.substringBefore(' ') }}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (Meteo.washoutRisk(wx)) Text("Опади: можливе короткочасне підвищення фону (вимивання продуктів розпаду радону)", style = MaterialTheme.typography.bodySmall, color = LevelElevated)
                Text("Open-Meteo · ${Time.dateTime(wx.timeMillis)}" + if (wx.fromCache) " · з кешу" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Огляд
// ---------------------------------------------------------------------------

@Composable
fun DashboardScreen(vm: DashboardViewModel, onPost: (String) -> Unit, onAlarms: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Page {
        if (s.unacknowledged > 0) {
            Card(Modifier.fillMaxWidth().clickable(onClick = onAlarms), colors = CardDefaults.cardColors(containerColor = LevelAlarm.copy(alpha = 0.15f))) {
                Text("Непідтверджених тривог: ${s.unacknowledged} — відкрити журнал", Modifier.padding(12.dp), color = LevelAlarm, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
        }
        s.worst?.let { w ->
            Card(Modifier.fillMaxWidth().testTag(Tags.WORST).clickable { onPost(w.post.id) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Найвищий рівень зараз", style = MaterialTheme.typography.labelLarge)
                    Text(w.post.name, style = MaterialTheme.typography.titleMedium)
                    DoseGauge(w.latest!!.doseRate, size = 190.dp)
                    LevelChip(w.level)
                }
            }
        }
        SectionTitle("Пости радіаційного контролю")
        s.posts.forEach { PostRow(it) { onPost(it.post.id) }; HorizontalDivider() }
        if (s.posts.isEmpty()) Text("Немає даних. Натисніть «Оновити» або перевірте з'єднання.", style = MaterialTheme.typography.bodySmall)
        SectionTitle("Енергоблоки")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Station.units.forEach { u ->
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp)) {
                        Text("№${u.number}", fontWeight = FontWeight.Bold)
                        Text(u.status.title, style = MaterialTheme.typography.labelSmall, color = when (u.status) { UnitStatus.RUNNING -> LevelNormal; UnitStatus.REDUCED -> LevelElevated; else -> MaterialTheme.colorScheme.onSurfaceVariant }, maxLines = 1)
                        Text("%.0f МВт".format(u.powerMw), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        WeatherCard(s.weather)
    }
}

// ---------------------------------------------------------------------------
// Пости, деталі, ручний вимір
// ---------------------------------------------------------------------------

@Composable
fun PostsScreen(vm: PostsViewModel, onPost: (String) -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val f by vm.filter.collectAsStateWithLifecycle()
    Page {
        OutlinedTextField(f.query, vm::setQuery, Modifier.fillMaxWidth().testTag(Tags.SEARCH), label = { Text("Пошук поста") }, singleLine = true)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(f.type == null, { vm.setType(null) }, { Text("Усі") })
            PostType.entries.forEach { t -> FilterChip(f.type == t, { vm.setType(t) }, { Text(t.title) }) }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PostSort.entries.forEach { s -> FilterChip(f.sort == s, { vm.setSort(s) }, { Text(s.title) }) }
        }
        Text("Знайдено: ${items.size}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
        items.forEach { PostRow(it) { onPost(it.post.id) }; HorizontalDivider() }
    }
}

@Composable
fun PostDetailsScreen(vm: PostDetailsViewModel, onAdd: () -> Unit, onDocs: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    val p = s.post ?: return Text("Пост не знайдено", Modifier.padding(16.dp))
    Page {
        Text(p.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text("${p.type.title} · %.2f км від реактора · %.4f° пн. ш., %.4f° сх. д.".format(Locale.US, p.distanceKm, p.pos.lat, p.pos.lon),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        s.latest?.let { r ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                DoseGauge(r.doseRate, size = 150.dp)
                Column(Modifier.padding(start = 12.dp)) {
                    LevelChip(r.level)
                    Text("Тенденція: ${s.trend.title} ${s.trend.arrow}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                    Text("≈ %.0f мкР/год".format(r.doseRate * 100), style = MaterialTheme.typography.bodySmall)
                    Text("Доза за 24 год: %.2f мкЗв".format(Locale.US, s.dose24h), style = MaterialTheme.typography.bodySmall)
                    Text("Останній вимір: ${Time.time(r.timeMillis)}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        SectionTitle("Останні 24 години і прогноз на 6 год")
        ForecastChart(s.history.filter { it.source == ReadingSource.AUTO }, s.forecast?.points.orEmpty())
        s.forecast?.let { f ->
            val steps = f.stepsTo(RadiationNorms.ELEVATED_FROM)
            Text(if (steps != null && s.latest?.level == RadiationLevel.NORMAL) "За прогнозом поріг 0,30 мкЗв/год може бути перевищено через $steps год"
                else "Прогноз (метод Холта із затуханням тренду): %s мкЗв/год через 6 год".format(f3(f.points.last())), style = MaterialTheme.typography.bodySmall,
                color = if (steps != null) LevelElevated else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        s.stats?.let { st -> Text("Мін %s · сер. %s · макс %s мкЗв/год (%d вимірів)".format(f3(st.min), f3(st.average), f3(st.max), st.count), style = MaterialTheme.typography.bodySmall) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            Button(onClick = onAdd) { Text("Додати вимір") }
            OutlinedButton(onClick = onDocs) { Text("Документи (${s.attachments.size})") }
        }
        SectionTitle("Журнал вимірів")
        s.history.takeLast(8).reversed().forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(Time.dateTime(r.timeMillis), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Text(if (r.source == ReadingSource.MANUAL) "вручну${if (!r.synced) " ⟳" else ""}" else "авто", Modifier.width(70.dp), style = MaterialTheme.typography.labelSmall)
                Text(f3(r.doseRate), color = r.level.color(), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun AddReadingScreen(vm: AddReadingViewModel, onDone: () -> Unit) {
    val f by vm.form.collectAsStateWithLifecycle()
    Page {
        Text("Вимір переносним дозиметром", style = MaterialTheme.typography.titleMedium)
        Text("Вимір спершу зберігається в базі на пристрої, потім передається на сервер; без мережі — передасться при наступній синхронізації.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Station.posts.forEach { p -> FilterChip(f.postId == p.id, { vm.edit { it.copy(postId = p.id) } }, { Text(p.name.substringBefore(' ')) }) }
        }
        Text(Station.post(f.postId)?.name ?: "", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(f.dose, { v -> vm.edit { it.copy(dose = v) } }, Modifier.fillMaxWidth().testTag(Tags.DOSE_FIELD), label = { Text("Потужність дози, мкЗв/год") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), isError = f.error != null)
        f.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag(Tags.FORM_ERROR)) }
        OutlinedTextField(f.note, { v -> vm.edit { it.copy(note = v) } }, Modifier.fillMaxWidth(), label = { Text("Примітка (необов'язково)") }, minLines = 2)
        Spacer(Modifier.height(8.dp))
        Button(onClick = { vm.submit(onDone) }, enabled = !f.saving, modifier = Modifier.testTag(Tags.SAVE)) { Text(if (f.saving) "Збереження…" else "Зберегти") }
    }
}

// ---------------------------------------------------------------------------
// Тривоги
// ---------------------------------------------------------------------------

@Composable
fun AlarmsScreen(vm: AlarmsViewModel) {
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    Page {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Журнал тривог (${alarms.size})", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (alarms.any { !it.acknowledged }) TextButton(onClick = { vm.acknowledgeAll() }) { Text("Підтвердити всі") }
        }
        Text("Тривога фіксується, коли пост переходить на вищий рівень: норма → підвищений (0,30) → небезпечний (1,20 мкЗв/год).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (alarms.isEmpty()) Text("Тривог немає", Modifier.padding(top = 12.dp))
        alarms.forEach { a ->
            Card(Modifier.fillMaxWidth().padding(top = 8.dp), border = if (!a.acknowledged) BorderStroke(2.dp, a.level.color()) else null) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Station.post(a.postId)?.name ?: a.postId, fontWeight = FontWeight.SemiBold)
                        Text("${Time.dateTime(a.timeMillis)} · ${f3(a.doseRate)} мкЗв/год", style = MaterialTheme.typography.bodySmall)
                        LevelChip(a.level, Modifier.padding(top = 4.dp))
                    }
                    if (a.acknowledged) Text("Підтверджено", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else OutlinedButton(onClick = { vm.acknowledge(a.id) }) { Text("Підтвердити") }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Мапа і геолокація
// ---------------------------------------------------------------------------

@Composable
fun MapScreen(vm: MapViewModel, onPost: (String) -> Unit, onRequestLocation: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Page {
        StationMap(s.posts, s.selected, s.user, s.weather, vm::select, Modifier.fillMaxWidth().aspectRatio(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
            listOf(RadiationLevel.NORMAL, RadiationLevel.ELEVATED, RadiationLevel.ALARM).forEach { l ->
                Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(l.color(), CircleShape)); Text(" " + l.title, style = MaterialTheme.typography.labelSmall) }
            }
            Text("▨ сектор переносу", style = MaterialTheme.typography.labelSmall, color = LevelElevated)
        }
        s.posts.firstOrNull { it.post.id == s.selected }?.let { p ->
            Card(Modifier.fillMaxWidth().padding(top = 8.dp).clickable { onPost(p.post.id) }) {
                Column(Modifier.padding(10.dp)) {
                    Text(p.post.name, fontWeight = FontWeight.SemiBold)
                    Text("${p.latest?.let { f3(it.doseRate) } ?: "—"} мкЗв/год · ${p.level.title} · азимут %.0f° (%s) від реактора".format(
                        GeoMath.bearingDeg(Station.CENTER, p.post.pos), GeoMath.compass(GeoMath.bearingDeg(Station.CENTER, p.post.pos))), style = MaterialTheme.typography.bodySmall)
                    Text("Відкрити картку поста ›", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        SectionTitle("Моє місцезнаходження")
        if (s.user == null) {
            Text("Геолокація недоступна — надайте дозвіл, щоб побачити найближчий пост і оцінку фону.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onRequestLocation) { Text("Дозволити геолокацію") }
        } else {
            val n = s.nearest
            Text("%.4f° пн. ш., %.4f° сх. д. · %.2f км від станції".format(Locale.US, s.user!!.lat, s.user!!.lon, s.distanceToStation ?: 0.0), style = MaterialTheme.typography.bodyMedium)
            n?.let { Text("Найближчий пост: ${it.post.name} (%.2f км)".format(Locale.US, it.distanceKm), style = MaterialTheme.typography.bodyMedium) }
            s.estimate?.let { e ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Оцінка фону у вашій точці: ${f3(e)} мкЗв/год  ", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    LevelChip(RadiationLevel.of(e))
                }
                Text("Інтерполяція за останніми вимірами постів (метод зворотних зважених відстаней)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val zone = s.distanceToStation?.let { if (it <= Station.SPZ_KM) "санітарно-захисна зона" else if (it <= Station.OBSERVATION_KM) "зона спостереження" else "поза зоною спостереження" }
            zone?.let { Text("Ви перебуваєте: $it", style = MaterialTheme.typography.bodySmall) }
        }
        if (s.downwind.isNotEmpty()) Text("У секторі переносу за вітром: ${s.downwind.joinToString { it.name.substringBefore(' ') }}", style = MaterialTheme.typography.bodySmall, color = LevelElevated, modifier = Modifier.padding(top = 6.dp))
    }
}

// ---------------------------------------------------------------------------
// Аналітика і прогноз
// ---------------------------------------------------------------------------

@Composable
fun AnalyticsScreen(vm: AnalyticsViewModel) {
    val s by vm.state.collectAsStateWithLifecycle()
    Page {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Period.entries.forEach { p -> FilterChip(s.period == p, { vm.setPeriod(p) }, { Text(p.title) }) } }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Station.posts.forEach { p -> FilterChip(s.postId == p.id, { vm.setPost(p.id) }, { Text(p.name.substringBefore(' ')) }) }
        }
        Text(Station.post(s.postId)?.name ?: "", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        val chart = if (s.period == Period.DAY) s.series else s.series.chunked(if (s.period == Period.WEEK) 3 else 12).map { c -> c.last().copy(doseRate = c.map { it.doseRate }.average()) }
        ForecastChart(chart, if (s.period == Period.DAY) s.forecast?.points.orEmpty() else emptyList())
        if (s.period != Period.DAY) Text("Для довгих періодів показано середні за ${if (s.period == Period.WEEK) 3 else 12} год", style = MaterialTheme.typography.labelSmall)
        s.forecast?.let { f ->
            Text("Прогноз (Холт, α=0,5, β=0,3, φ=0,85): рівень %s, тренд %+.4f мкЗв/год за годину".format(f3(f.level), f.trendPerStep), style = MaterialTheme.typography.bodySmall)
        }
        SectionTitle("Статистика постів за ${s.period.title}")
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            listOf("Пост" to 1.6f, "Сер." to 0.8f, "Макс." to 0.8f, "Доза" to 0.8f, "Тренд" to 0.5f).forEach { (t, w) -> Text(t, Modifier.weight(w), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
        }
        HorizontalDivider()
        s.table.forEach { r ->
            Row(Modifier.fillMaxWidth().clickable { vm.setPost(r.post.id) }.padding(vertical = 5.dp)) {
                Text(r.post.name.substringBefore(' ') + " " + r.post.type.title.take(9), Modifier.weight(1.6f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                Text(f3(r.stats.average), Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall)
                Text(f3(r.stats.max), Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall, color = r.stats.maxLevel.color(), fontWeight = FontWeight.SemiBold)
                Text("%.1f".format(Locale.US, r.dose), Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall)
                Text(r.trend.arrow, Modifier.weight(0.5f), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text("Доза — накопичена за період, мкЗв (інтегрування погодинних вимірів)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        WeatherCard(s.weather)
    }
}

// ---------------------------------------------------------------------------
// Документи і звіти
// ---------------------------------------------------------------------------

/** Системні дії, що потребують Activity (вибір файлів, відкриття у зовнішньому застосунку). */
class DocActions(val pickFiles: () -> Unit = {}, val pickCsv: () -> Unit = {}, val openFile: (java.io.File, String) -> Unit = { _, _ -> })

@Composable
fun DocumentsScreen(vm: DocumentsViewModel, actions: DocActions) {
    val s by vm.state.collectAsStateWithLifecycle()
    Page {
        SectionTitle("Звіт зміни (PDF)")
        Text("Показники всіх постів за 12 годин, графік, тривоги, метеоумови і висновки.", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            Button(onClick = { vm.generateReport() }, enabled = !s.busy) { Text("Сформувати звіт") }
            OutlinedButton(onClick = { vm.exportCsv() }) { Text("Експорт CSV") }
        }
        if (s.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        s.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = if (it.contains("Відхилено") || it.contains("Помилка")) LevelAlarm else MaterialTheme.colorScheme.primary) }
        s.preview?.let { b ->
            Card(Modifier.padding(vertical = 6.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Image(b.asImageBitmap(), "Сторінка 1 звіту", Modifier.width(240.dp).aspectRatio(595f / 842f), contentScale = ContentScale.Fit)
            }
            Text("Сторінка 1 з ${s.pages}", style = MaterialTheme.typography.labelSmall)
        }
        s.reports.take(3).forEach { f ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${f.name} · ${f.length() / 1024} КБ", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { actions.openFile(f, "application/pdf") }) { Text("Відкрити") }
            }
        }
        SectionTitle("Фото й документи поста")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Station.posts.forEach { p -> FilterChip(s.postId == p.id, { vm.selectPost(p.id) }, { Text(p.name.substringBefore(' ')) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            Button(onClick = actions.pickFiles) { Text("Додати файли") }
            OutlinedButton(onClick = actions.pickCsv) { Text("Імпорт CSV") }
        }
        if (s.attachments.isEmpty()) Text("Для ${Station.post(s.postId)?.name} ще немає файлів", style = MaterialTheme.typography.bodySmall)
        s.attachments.forEach { a ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(a.type.title, Modifier.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall)
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(a.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${Time.dateTime(a.addedAt)} · ${a.sizeBytes / 1024} КБ", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = { vm.delete(a) }) { Text("✕", color = LevelAlarm) }
            }
        }
        s.exports.firstOrNull()?.let { Text("Останній експорт: ${it.name} (${it.length() / 1024} КБ)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp)) }
    }
}

// ---------------------------------------------------------------------------
// Налаштування
// ---------------------------------------------------------------------------

@Composable
fun SettingsScreen(vm: SettingsViewModel) {
    val st by vm.settings.collectAsStateWithLifecycle()
    val mode by vm.serverMode.collectAsStateWithLifecycle()
    Page {
        SectionTitle("Тема оформлення")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ThemeMode.entries.forEach { m -> FilterChip(st.theme == m, { vm.update { it.copy(theme = m) } }, { Text(m.title) }) } }
        SectionTitle("Оновлення даних")
        Text("Інтервал синхронізації: ${st.intervalSec} с")
        Slider(st.intervalSec.toFloat(), { v -> vm.update { it.copy(intervalSec = v.toInt()) } }, valueRange = 10f..300f)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Сповіщення про тривоги", Modifier.weight(1f)); Switch(st.notifications, { v -> vm.update { it.copy(notifications = v) } })
        }
        OutlinedTextField(st.author, { v -> vm.update { it.copy(author = v) } }, Modifier.fillMaxWidth(), label = { Text("Черговий (для звітів)") }, singleLine = true)
        SectionTitle("Тестовий сервер мережі ПРК")
        Text("Перемикання режиму дозволяє перевірити обробку помилок: застосунок має працювати на збережених даних.", style = MaterialTheme.typography.bodySmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ServerMode.entries.forEach { m -> FilterChip(mode == m, { vm.setServerMode(m) }, { Text(m.title) }) }
        }
        OutlinedButton(onClick = { vm.syncNow() }, modifier = Modifier.padding(top = 6.dp)) { Text("Синхронізувати зараз") }
        SectionTitle("Про застосунок")
        Text("Радіаційний моніторинг АЕС ${BuildConfig.VERSION_NAME} (${BuildConfig.BUILD_TYPE})", style = MaterialTheme.typography.bodySmall)
        Text("РГР з дисципліни «Розробка ПЗ мобільних пристроїв», варіант 4. Гребенюк Я. В., ТВ-31", style = MaterialTheme.typography.bodySmall)
        Text("Пороги рівнів (умовні): ${RadiationNorms.ELEVATED_FROM} і ${RadiationNorms.ALARM_FROM} мкЗв/год", style = MaterialTheme.typography.bodySmall)
    }
}
