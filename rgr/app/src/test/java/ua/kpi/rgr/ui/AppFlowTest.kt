package ua.kpi.rgr.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onAllNodesWithText
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ua.kpi.rgr.di.AppContainer
import ua.kpi.rgr.monitor.ThemeMode
import ua.kpi.rgr.testContainer
import ua.kpi.rgr.ui.screens.Tags

/** UI-тести основних сценаріїв на всьому застосунку (Robolectric + Compose UI Test). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
class AppFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var c: AppContainer
    private lateinit var nav: NavHostController

    @Before fun setUp() {
        c = testContainer(rule.activity, tmp.root)
        runBlocking { c.monitoring.sync() }
        rule.setContent { nav = rememberNavController(); NppRoot(c, nav = nav) }
        rule.awaitText("ПРК-1 Енергоблок №1")
    }

    private fun go(route: String) { rule.runOnUiThread { nav.navigate(route) }; rule.waitForIdle() }

    @Test fun dashboard_showsWorstPostAndAlarmBanner() {
        rule.onNodeWithTag(Tags.WORST).assertIsDisplayed()
        assertTrue(rule.onAllNodesWithText("ПРК-5 Сховище ВЯП").fetchSemanticsNodes().size >= 2)   // картка + список
        rule.onNodeWithText("Непідтверджених тривог: 2", substring = true).assertIsDisplayed()
    }

    @Test fun drawer_navigatesToAnalytics() {
        rule.onNodeWithContentDescription("Меню").performClick()
        rule.onNodeWithText("Аналітика").performClick()
        rule.awaitText("Статистика постів")
        rule.onNodeWithText("Статистика постів за 24 год").assertIsDisplayed()
    }

    @Test fun posts_searchFiltersList() {
        go("posts")
        rule.onNodeWithTag(Tags.SEARCH).performTextInput("сховище")
        rule.onNodeWithText("Знайдено: 1").assertIsDisplayed()
        assertEquals(1, rule.onAllNodesWithTag(Tags.POST_ROW + "S1").fetchSemanticsNodes().size)
    }

    @Test fun addReading_validatesAndSaves() {
        go("post/Z1"); rule.awaitText("Додати вимір")
        rule.onNodeWithText("Додати вимір").performClick()
        rule.onNodeWithTag(Tags.DOSE_FIELD).performTextInput("abc")
        rule.onNodeWithTag(Tags.SAVE).performClick()
        rule.onNodeWithTag(Tags.FORM_ERROR).assertIsDisplayed()
        rule.onNodeWithText("Некоректне число").assertIsDisplayed()
        rule.shot("t_add_error")
        rule.onNodeWithTag(Tags.DOSE_FIELD).performTextClearance()
        rule.onNodeWithTag(Tags.DOSE_FIELD).performTextInput("0,42")
        rule.onNodeWithTag(Tags.SAVE).performClick()
        rule.awaitText("вручну")
        rule.onNodeWithText("вручну", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test fun alarms_acknowledgeAll() {
        go("alarms"); rule.awaitText("Журнал тривог (2)")
        rule.onNodeWithText("Підтвердити всі").performClick()
        rule.awaitText("Підтверджено")
        go("dashboard")
        rule.awaitText("Найвищий рівень зараз")
        rule.waitUntil(3_000) { rule.onAllNodesWithText("Непідтверджених тривог", substring = true).fetchSemanticsNodes().isEmpty() }
    }

    @Test fun settings_themeIsStored() {
        go("settings")
        rule.onNodeWithText("Темна").performClick()
        assertEquals(ThemeMode.DARK, c.settings.settings.value.theme)
    }
}
