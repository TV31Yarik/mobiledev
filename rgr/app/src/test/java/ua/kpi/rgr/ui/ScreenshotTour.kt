package ua.kpi.rgr.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ua.kpi.rgr.TestData
import ua.kpi.rgr.data.remote.ServerMode
import ua.kpi.rgr.di.AppContainer
import ua.kpi.rgr.monitor.Settings
import ua.kpi.rgr.monitor.ThemeMode
import ua.kpi.rgr.report.BitmapSink
import ua.kpi.rgr.report.ShiftReport
import ua.kpi.rgr.testContainer
import ua.kpi.rgr.ui.screens.Tags

/**
 * Обхід усіх екранів застосунку зі знімками (Додаток Б пояснювальної записки).
 * Працює справжній код застосунку: Room у пам'яті, Retrofit із вбудованим тестовим сервером,
 * фіксований час 04.12.2026 16:40 (на сховищі ВЯП — підвищення фону), фіксовані погода й геолокація.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
class ScreenshotTour {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var nav: NavHostController

    private fun start(c: AppContainer) {
        runBlocking { c.monitoring.sync() }
        rule.setContent { nav = rememberNavController(); NppRoot(c, nav = nav) }
        rule.awaitText("ПРК-1 Енергоблок №1")
    }

    private fun go(route: String, wait: String) { rule.runOnUiThread { nav.navigate(route) }; rule.awaitText(wait) }

    @Test fun tour_light() {
        val c = testContainer(rule.activity, tmp.root)
        start(c)
        rule.shot("01_dashboard")
        rule.onNodeWithContentDescription("Меню").performClick(); rule.awaitText("Документи і звіти"); rule.shot("02_drawer")
        rule.onNodeWithText("Пости ПРК").performClick(); rule.awaitText("Знайдено"); rule.shot("03_posts")
        go("post/S1", "Журнал вимірів"); rule.shot("04_post_details")
        go("add?post=Z1", "Вимір переносним"); rule.onNodeWithTag(Tags.DOSE_FIELD).performTextInput("0,42")
        rule.shot("05_add_reading")
        rule.onNodeWithTag(Tags.SAVE).performClick()
        rule.waitUntil(5_000) { nav.currentDestination?.route?.startsWith("post/") == true }   // збереження завершено, повернулися назад
        go("alarms", "Журнал тривог"); rule.shot("06_alarms")
        go("map", "Моє місцезнаходження"); rule.shot("07_map")
        go("analytics", "Статистика постів"); rule.shot("08_analytics_day")
        rule.onNodeWithText("7 діб").performClick(); rule.awaitText("середні за 3 год"); rule.shot("09_analytics_week")
        // Документи: імпорт фото, PDF і DOCX, відхилення непідтримуваного файлу, формування звіту
        go("documents", "Звіт зміни (PDF)")
        runBlocking {
            listOf("monitoring_post.jpg", "act_inspection.pdf", "dosimetry_rules.docx").forEach { n -> c.attachments.import("S1", n) { javaClass.classLoader!!.getResourceAsStream("samples/$n") } }
        }
        rule.onNodeWithText("Сформувати звіт").performClick()
        rule.awaitText("Звіт сформовано", timeoutMs = 15_000)
        rule.shot("10_documents")
        go("settings", "Тестовий сервер"); rule.shot("11_settings")
    }

    @Test fun tour_dark_and_offline() {
        val c = testContainer(rule.activity, tmp.root, settings = Settings(theme = ThemeMode.DARK, author = "Черговий Гребенюк Я.В."))
        start(c)
        rule.shot("12_dashboard_dark")
        go("map", "Моє місцезнаходження"); rule.shot("13_map_dark")
        c.server.mode = ServerMode.OFFLINE
        go("posts", "Знайдено")
        runBlocking { c.monitoring.sync() }
        rule.awaitText("Немає з'єднання"); rule.shot("14_offline_dark")
    }

    /** Сторінки PDF-звіту зміни (рендер тим самим кодом, що і PdfDocument) — для пояснювальної записки. */
    @Test fun report_pages() {
        val c = testContainer(rule.activity, tmp.root, weather = TestData.RAIN)
        runBlocking { c.monitoring.sync() }
        val data = runBlocking {
            val now = c.clock.now()
            ua.kpi.rgr.report.ShiftData(now - 12 * 3_600_000L, now, "Черговий Гребенюк Я.В.", c.monitoring.posts.first(),
                c.monitoring.readingsSince(12), c.monitoring.alarms.first(), TestData.RAIN, "Підвищення на ПРК-5 пов'язане з роботами в сховищі ВЯП")
        }
        val sink = BitmapSink(2f)
        val pages = ShiftReport.render(data, sink)
        assertTrue(pages >= 2)
        val dir = File("build/screens").apply { mkdirs() }
        sink.pages.forEachIndexed { i, b -> File(dir, "pdf_p${i + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
}
