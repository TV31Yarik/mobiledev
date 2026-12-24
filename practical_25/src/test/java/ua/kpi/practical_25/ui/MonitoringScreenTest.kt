package ua.kpi.practical_25.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ua.kpi.npp.data.NppData
import ua.kpi.npp.ui.NppTheme
import ua.kpi.practical_25.data.InMemoryReadingsRepository
import ua.kpi.practical_25.viewmodel.MonitoringViewModel

/** Просунутий рівень: UI + асинхронне опитування; граничний випадок — пост із небезпечним рівнем. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
class MonitoringScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun start_pollsAndShowsAlarm() {
        val repo = InMemoryReadingsRepository(NppData.readings(33))   // на 32-й год — пік на сховищі ВЯП
        val vm = MonitoringViewModel(repo, intervalMs = 60_000)
        rule.setContent { NppTheme { MonitoringScreen(vm) } }
        rule.onNodeWithTag(Tags.POLLS).assertTextEquals("Опитувань: 0")
        rule.onNodeWithTag(Tags.START).performClick()
        rule.waitUntil(3_000) { vm.state.value.polls == 1 }
        rule.onNodeWithTag(Tags.POLLS).assertTextEquals("Опитувань: 1")
        rule.onNodeWithText("Події тривоги (1)").assertIsDisplayed()
        rule.onNodeWithText("Небезпечний").assertIsDisplayed()
        rule.saveScreenshot("monitoring_alarm")
        rule.onNodeWithTag(Tags.STOP).performClick()
        rule.onNodeWithTag(Tags.START).assertIsDisplayed()
    }
}
