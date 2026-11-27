package ua.kpi.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Світла кольорова схема Material 3, побудована на палітрі ВЕС
private val WindColorScheme = lightColorScheme(
    primary = WindBlue,
    onPrimary = Color.White,
    primaryContainer = SkyLight,
    onPrimaryContainer = WindBlueDark,
    secondary = EnergyGreen,
    onSecondary = Color.White,
    secondaryContainer = EnergyGreenLight,
    tertiary = WarningAmber,
    error = ErrorRed,
    background = Color(0xFFF7FAFD),
    onBackground = TextDark,
    surface = Color.White,
    onSurface = TextDark
)

/**
 * Тема застосунку. Обгортає вміст у MaterialTheme, тож усі кнопки,
 * тексти й картки автоматично отримують узгоджені кольори та шрифти.
 */
@Composable
fun WindAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WindColorScheme,
        typography = WindTypography,
        content = content
    )
}
