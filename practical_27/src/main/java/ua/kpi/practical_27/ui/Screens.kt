package ua.kpi.practical_27.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ua.kpi.npp.data.NppCatalog
import ua.kpi.npp.data.NppData
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.data.RadiationLevel
import ua.kpi.npp.data.RadiationNorms
import ua.kpi.npp.ui.DoseGauge
import ua.kpi.npp.ui.LevelAlarm
import ua.kpi.npp.ui.LevelChip
import ua.kpi.npp.ui.LevelElevated
import ua.kpi.npp.ui.LevelNormal
import ua.kpi.npp.ui.SimpleLineChart
import ua.kpi.npp.ui.color
import ua.kpi.npp.R
import ua.kpi.practical_27.release.BuildInfo
import ua.kpi.practical_27.release.SelfCheck
import java.util.Locale

@Composable
private fun Header(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun KeyValue(rows: List<Pair<String, String>>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp)) {
            rows.forEachIndexed { i, (k, v) ->
                Row(Modifier.padding(vertical = 4.dp)) {
                    Text(k, Modifier.width(130.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(v, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                if (i < rows.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
private fun Code(text: String) {
    Text(text, fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 13.sp, color = Color(0xFFE6EEF0),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Color(0xFF1B2A31), RoundedCornerShape(6.dp)).padding(8.dp))
}

private fun mb(b: Long?) = b?.let { "%.2f МБ".format(Locale.US, it / 1_048_576.0) } ?: "—"

// ---------------------------------------------------------------------------
// Базовий: збірка APK/AAB і підпис keystore
// ---------------------------------------------------------------------------

@Composable
fun BasicReleaseScreen(info: BuildInfo) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Збірка та підпис", "Відомості про встановлену збірку читаються з BuildConfig і PackageManager")
        KeyValue(listOf(
            "Застосунок" to info.appId, "Версія" to "${info.versionName} (код ${info.versionCode})",
            "Тип збірки" to info.buildType, "Варіант" to "${info.flavor} · ${info.edition}",
            "Налагодження" to if (info.debuggable) "увімкнено" else "вимкнено", "Розмір APK" to mb(info.apkBytes),
            "Сертифікат" to (info.signerSubject ?: "доступний лише на пристрої"),
            "SHA-256" to (info.signerSha256?.take(47)?.plus("…") ?: "—"), "Android API" to "${info.sdk}"))
        Spacer(Modifier.height(8.dp))
        Text("1. Створення ключа (один раз):", style = MaterialTheme.typography.titleMedium)
        Code("keytool -genkeypair -keystore npp-release.jks \\\n  -alias npp -keyalg RSA -keysize 2048 \\\n  -validity 10000 -dname \"CN=Hrebeniuk Y., OU=TV-31, O=KPI, C=UA\"")
        Text("2. Збірка підписаних пакетів:", style = MaterialTheme.typography.titleMedium)
        Code("export NPP_KEYSTORE=npp-release.jks NPP_STORE_PASSWORD=… NPP_KEY_PASSWORD=…\ngradle :practical_27:assembleFullRelease   # APK\ngradle :practical_27:bundleFullRelease     # AAB для Google Play")
        Text("3. Перевірка підпису і встановлення:", style = MaterialTheme.typography.titleMedium)
        Code("apksigner verify --print-certs app-full-release.apk\nadb install app-full-release.apk")
    }
}

// ---------------------------------------------------------------------------
// Середній: R8/ProGuard і build flavors
// ---------------------------------------------------------------------------

@Composable
fun MediumReleaseScreen(info: BuildInfo, sizes: List<Triple<String, Long, Long>> = emptyList()) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Оптимізація та варіанти", "Release: R8 видаляє невикористаний код і ресурси та обфускує імена; два варіанти збірки — demo і full")
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (info.minified) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(12.dp)) {
                Text("Поточна збірка: ${info.flavor}${info.buildType.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.titleMedium)
                Text(if (info.minified) "R8 увімкнено: minify + shrinkResources" else "R8 вимкнено (debug-збірка для розробки)")
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Порівняння варіантів", style = MaterialTheme.typography.titleMedium)
        val rows = listOf(
            Triple("Ідентифікатор", "ua.kpi.practical_27.demo", "ua.kpi.practical_27"),
            Triple("Назва", "АЕС-Монітор Демо", "АЕС-Монітор"),
            Triple("Постів ПРК", "4", "8"),
            Triple("Експорт PDF", "—", "так"),
            Triple("Версія", "1.0.0-demo", "1.0.0"))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp)) {
                Row { Text("", Modifier.weight(1.1f)); Text("demo", Modifier.weight(1.3f), fontWeight = FontWeight.Bold); Text("full", Modifier.weight(1f), fontWeight = FontWeight.Bold) }
                rows.forEach { (k, d, f) ->
                    HorizontalDivider()
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Text(k, Modifier.weight(1.1f), style = MaterialTheme.typography.bodySmall)
                        Text(d, Modifier.weight(1.3f), style = MaterialTheme.typography.bodySmall)
                        Text(f, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (sizes.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Розмір пакетів (результат збірки)", style = MaterialTheme.typography.titleMedium)
            val max = sizes.maxOf { it.second }.toFloat()
            sizes.forEach { (name, bytes, _) ->
                Text("$name — ${mb(bytes)}", style = MaterialTheme.typography.bodySmall)
                Box(Modifier.fillMaxWidth(bytes / max).height(10.dp).clip(RoundedCornerShape(5.dp)).background(if (name.contains("debug")) LevelElevated else LevelNormal))
                Spacer(Modifier.height(4.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Фрагмент build.gradle.kts", style = MaterialTheme.typography.titleMedium)
        Code("release {\n  isMinifyEnabled = true\n  isShrinkResources = true\n  proguardFiles(getDefaultProguardFile(\n    \"proguard-android-optimize.txt\"), \"proguard-rules.pro\")\n}\nproductFlavors { create(\"demo\") {…}; create(\"full\") {…} }")
    }
}

// ---------------------------------------------------------------------------
// Просунутий: перевірка ключових функцій release-збірки + картка Google Play
// ---------------------------------------------------------------------------

@Composable
fun AdvancedReleaseScreen(info: BuildInfo, initial: List<SelfCheck.Item> = emptyList(), runChecks: () -> List<SelfCheck.Item>) {
    var results by remember { mutableStateOf(initial) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Готовність до релізу", "Самоперевірка ключових функцій у збірці ${info.versionName} (${info.flavor}/${info.buildType})")
        Button(onClick = { results = runChecks() }) { Text("Запустити перевірку") }
        results.forEach { r ->
            val c = when (r.status) { SelfCheck.Status.OK -> LevelNormal; SelfCheck.Status.FAIL -> LevelAlarm; SelfCheck.Status.SKIPPED -> LevelElevated }
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(c, RoundedCornerShape(5.dp))); Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(r.details, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${r.status.title} · ${r.ms} мс", style = MaterialTheme.typography.labelSmall, color = c)
            }
        }
        if (results.isNotEmpty()) Text("Пройдено ${results.count { it.status == SelfCheck.Status.OK }} з ${results.size}", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("Чек-лист публікації", style = MaterialTheme.typography.titleMedium)
        listOf("Підписаний AAB (bundleFullRelease)" to true, "versionCode збільшено (6)" to true, "R8 і стиснення ресурсів" to true,
            "Іконка 512×512 і скриншоти екранів" to true, "Політика конфіденційності (дані не збираються)" to true,
            "Вікова категорія: PEGI 3 / для всіх" to true, "Обліковий запис розробника Google Play (25 $)" to false).forEach { (t, ok) ->
            Text("${if (ok) "☑" else "☐"} $t", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(10.dp))
        PlayListing()
    }
}

/** Попередній вигляд сторінки застосунку в Google Play (метадані для публікації). */
@Composable
fun PlayListing() {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_npp), null, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("АЕС-Монітор: радіаційний фон", style = MaterialTheme.typography.titleMedium)
                    Text("Гребенюк Ярослав · Інструменти", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("PEGI 3 · Без реклами · 6 МБ", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Короткий опис (80 симв.):", style = MaterialTheme.typography.labelMedium)
            Text("Моніторинг потужності дози на постах АЕС, журнал, звіти PDF і тривоги.", style = MaterialTheme.typography.bodySmall)
            Text("Повний опис:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
            Text("Навчальний застосунок для чергового персоналу АЕС: показує потужність дози на постах радіаційного контролю, " +
                "тенденції та події тривоги, веде журнал у CSV/JSON, формує PDF-звіти і контролює ресурси пристрою.", style = MaterialTheme.typography.bodySmall)
            Text("Безпека даних: застосунок не збирає і не передає персональні дані.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// ДЗ: release-готовий застосунок «АЕС-Монітор» (головний екран)
// ---------------------------------------------------------------------------

/**
 * Головний екран продукту: найвищий рівень серед постів (анімована шкала з ПЗ21),
 * список постів (кількість залежить від варіанта збірки), графік обраного поста.
 * Дані — імітація мережі ПРК; у «живому» режимі кожні 2 с додається наступна година архіву.
 */
@Composable
fun HomeworkReleaseScreen(info: BuildInfo, startHour: Int = 33, live: Boolean = true) {
    val data = remember { NppData.readings(72) }
    var hour by remember { mutableIntStateOf(startHour) }
    var selected by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(live) { while (live) { delay(2_000); hour = if (hour >= 71) 24 else hour + 1 } }
    val posts = NppCatalog.posts.take(info.postsLimit)
    val now = data.filter { it.timeMillis == NppTime.DEMO_START + (hour - 1) * NppTime.HOUR }
    val worst = now.filter { r -> posts.any { it.id == r.postId } }.maxByOrNull { it.doseRate }
    val sel = selected ?: worst?.postId ?: "P1"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_npp), null, Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(if (info.flavor == "demo") "АЕС-Монітор Демо" else "АЕС-Монітор", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text("v${info.versionName} · ${NppTime.dateTime(NppTime.DEMO_START + (hour - 1) * NppTime.HOUR)}", style = MaterialTheme.typography.labelSmall)
            }
        }
        if (info.flavor == "demo") Text("Демо-версія: показано ${info.postsLimit} пости з 8", color = LevelElevated, style = MaterialTheme.typography.labelMedium)
        if (worst != null) {
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Найвищий рівень: ${NppCatalog.post(worst.postId)?.name}", style = MaterialTheme.typography.titleMedium)
                    DoseGauge(worst.doseRate, size = 190.dp)
                    LevelChip(worst.level)
                    if (worst.level == RadiationLevel.ALARM) Text("ТРИВОГА: повідомте начальника зміни", color = LevelAlarm, fontWeight = FontWeight.Bold)
                }
            }
        }
        posts.forEach { p ->
            val r = now.firstOrNull { it.postId == p.id } ?: return@forEach
            Row(Modifier.fillMaxWidth().clickable { selected = p.id }.background(if (p.id == sel) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text("%.3f".format(Locale.US, r.doseRate), color = r.level.color(), fontWeight = FontWeight.Bold)
            }
        }
        val series = data.filter { it.postId == sel && it.timeMillis < NppTime.DEMO_START + hour * NppTime.HOUR }.takeLast(24).map { it.doseRate }
        Text("${NppCatalog.post(sel)?.name}: останні 24 год · ${RadiationAnalyzer.trend(series).title.lowercase()}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        SimpleLineChart(series, height = 120.dp, thresholds = listOf(RadiationNorms.ELEVATED_FROM to LevelElevated, RadiationNorms.ALARM_FROM to LevelAlarm))
    }
}
