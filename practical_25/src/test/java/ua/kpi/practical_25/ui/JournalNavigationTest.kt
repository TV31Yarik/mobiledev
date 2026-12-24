package ua.kpi.practical_25.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.ui.NppTheme
import ua.kpi.practical_25.data.InMemoryReadingsRepository
import ua.kpi.practical_25.viewmodel.JournalViewModel

/**
 * Середній рівень: UI-тести кількох екранів і навігації між ними. Дані — фейковий
 * репозиторій у пам'яті (mocked data), тож тест не залежить від файлів і мережі.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
class JournalNavigationTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun list_add_details_flow() {
        val repo = InMemoryReadingsRepository.demo()
        val vm = JournalViewModel(repo) { NppTime.DEMO_START + 40 * NppTime.HOUR }
        rule.setContent { NppTheme { JournalNav(vm) } }
        rule.onNodeWithText("Записів: 48").assertIsDisplayed()
        rule.saveScreenshot("journal_list")

        rule.onNodeWithTag(Tags.ADD).performClick()
        rule.onNodeWithText("Новий вимір").assertIsDisplayed()
        rule.onNodeWithText("ПРК-5").performClick()
        rule.onNodeWithTag(Tags.DOSE).performTextInput("0,777")
        rule.saveScreenshot("journal_add")
        rule.onNodeWithTag(Tags.SAVE).performClick()

        // Повернулися до списку, новий запис — першим
        rule.onNodeWithText("Записів: 49").assertIsDisplayed()
        rule.onNodeWithText("Вимір збережено").assertIsDisplayed()
        rule.onNodeWithText("0.777").assertIsDisplayed().performClick()
        rule.onNodeWithTag(Tags.DETAILS).assertIsDisplayed()
        rule.onNodeWithText("Підвищений").assertIsDisplayed()
        rule.saveScreenshot("journal_details")
        rule.onNodeWithText("‹ Назад").performClick()
        rule.onNodeWithText("Записів: 49").assertIsDisplayed()
    }

    @Test fun invalidDose_staysOnFormWithError() {
        val vm = JournalViewModel(InMemoryReadingsRepository())
        rule.setContent { NppTheme { JournalNav(vm) } }
        rule.onNodeWithTag(Tags.ADD).performClick()
        rule.onNodeWithTag(Tags.DOSE).performTextInput("1000")
        rule.onNodeWithTag(Tags.SAVE).performClick()
        rule.onNodeWithText("Новий вимір").assertIsDisplayed()
        assertTrue(rule.onAllNodesWithText("Поза діапазоном", substring = true).fetchSemanticsNodes().isNotEmpty())
        rule.saveScreenshot("journal_invalid")
        rule.onNodeWithText("Скасувати").performClick()
        rule.onNodeWithText("Записів: 0").assertIsDisplayed()
    }

    @Test fun converter_reactsToInput() {
        rule.setContent { NppTheme { ConverterScreen() } }
        rule.onNodeWithText("≈ 15.0 мкР/год").assertIsDisplayed()
        rule.onNodeWithTag(Tags.CONV_INPUT).performTextInput("0")   // дописуємо нуль — значення не змінюється
        rule.onNodeWithText("≈ 15.0 мкР/год").assertIsDisplayed()
        rule.saveScreenshot("converter")
        assertEquals(1, rule.onAllNodesWithText("Норма").fetchSemanticsNodes().size)
    }
}
