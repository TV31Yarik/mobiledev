package ua.kpi.practical_25.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ua.kpi.npp.ui.NppTheme
import ua.kpi.practical_25.viewmodel.CalculatorViewModel

/**
 * UI-тест ключового екрана (ДЗ): введення тексту, натискання кнопки, перевірка результату.
 * Сценарії: коректний розрахунок, перевищення ліміту, порожні поля, межа 24 год.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
class CalculatorScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun open() = rule.setContent { NppTheme { CalculatorScreen(CalculatorViewModel()) } }

    @Test fun validInput_showsDoseAndShare() {
        open()
        rule.onNodeWithTag(Tags.RATE).performTextInput("2,5")
        rule.onNodeWithTag(Tags.HOURS).performTextInput("4")
        rule.onNodeWithTag(Tags.CALC).performClick()
        rule.onNodeWithTag(Tags.RESULT).assertIsDisplayed()
        rule.onNodeWithText("Доза: 10.00 мкЗв").assertIsDisplayed()
        rule.onNodeWithText("Частка денного ліміту: 13%").assertIsDisplayed()
        rule.saveScreenshot("calculator_ok")
    }

    @Test fun distanceAndShield_reduceDose() {
        open()
        rule.onNodeWithTag(Tags.RATE).performTextInput("40")
        rule.onNodeWithTag(Tags.HOURS).performTextInput("3")
        rule.onNodeWithTag(Tags.DIST_TO).performTextClearance()
        rule.onNodeWithTag(Tags.DIST_TO).performTextInput("2")
        rule.onNodeWithText("Свинець").performClick()
        rule.onNodeWithTag(Tags.THICK).performTextClearance()
        rule.onNodeWithTag(Tags.THICK).performTextInput("1,3")
        rule.onNodeWithTag(Tags.CALC).performClick()
        // 40 / 4 (відстань) / 4 (два шари свинцю) = 2.5 мкЗв/год × 3 год = 7.5 мкЗв
        rule.onNodeWithText("Доза: 7.50 мкЗв").assertIsDisplayed()
        rule.saveScreenshot("calculator_shield")
    }

    @Test fun overLimit_showsWarning() {
        open()
        rule.onNodeWithTag(Tags.RATE).performTextInput("30")
        rule.onNodeWithTag(Tags.HOURS).performTextInput("8")
        rule.onNodeWithTag(Tags.CALC).performClick()
        rule.onNodeWithText("Перевищення ліміту! Скоротіть час або збільште відстань").assertIsDisplayed()
        rule.saveScreenshot("calculator_over_limit")
    }

    @Test fun emptyFields_showError() {
        open()
        rule.onNodeWithTag(Tags.CALC).performClick()
        rule.onNodeWithTag(Tags.ERROR).assertTextContains("Заповніть усі поля числами")
    }

    @Test fun shiftLongerThanDay_isRejected() {
        open()
        rule.onNodeWithTag(Tags.RATE).performTextInput("0.2")
        rule.onNodeWithTag(Tags.HOURS).performTextInput("25")
        rule.onNodeWithTag(Tags.CALC).performClick()
        rule.onNodeWithTag(Tags.ERROR).assertTextContains("24 год", substring = true)
        rule.saveScreenshot("calculator_error")
    }
}
