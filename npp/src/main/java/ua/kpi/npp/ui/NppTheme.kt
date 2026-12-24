package ua.kpi.npp.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ua.kpi.core.DisplayFor
import ua.kpi.core.DisplayModeSelector

// Палітра АЕС: глибокий бірюзовий (вода першого контуру), жовтий знак радіаційної безпеки
val NppTeal = Color(0xFF0B6E80)
val NppTealDark = Color(0xFF0E3A4F)
val NppTealLight = Color(0xFFD4EEF2)
val RadYellow = Color(0xFFF2C230)
val LevelNormal = Color(0xFF2E9D5B)
val LevelElevated = Color(0xFFE39B1B)
val LevelAlarm = Color(0xFFD23B30)

private val LightScheme = lightColorScheme(
    primary = NppTeal, onPrimary = Color.White,
    primaryContainer = NppTealLight, onPrimaryContainer = NppTealDark,
    secondary = Color(0xFF52606D), secondaryContainer = Color(0xFFE3E8EC),
    tertiary = RadYellow, error = LevelAlarm,
    background = Color(0xFFF5F8F9), onBackground = Color(0xFF18242B),
    surface = Color.White, onSurface = Color(0xFF18242B),
    surfaceVariant = Color(0xFFE7EEF0), onSurfaceVariant = Color(0xFF45555E)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF6FD0E0), onPrimary = Color(0xFF00363F),
    primaryContainer = Color(0xFF124E5C), onPrimaryContainer = Color(0xFFCDEFF5),
    secondary = Color(0xFFB4C2CC), secondaryContainer = Color(0xFF33414A),
    tertiary = RadYellow, error = Color(0xFFFF8A80),
    background = Color(0xFF0F171B), onBackground = Color(0xFFDDE6EA),
    surface = Color(0xFF172228), onSurface = Color(0xFFDDE6EA),
    surfaceVariant = Color(0xFF22313A), onSurfaceVariant = Color(0xFFAFC0C9)
)

private val NppTypography = Typography(
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 22.sp)
)

/** Тема застосунків ПР6. [dark] = true вмикає темну схему (ПЗ26 перемикає її під час роботи). */
@Composable
fun NppTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, typography = NppTypography, content = content)
}

/**
 * Каркас застосунку практичного заняття: тема + перемикач «ДЗ / Базовий / Середній / Просун.».
 * @param dark темна тема (за замовчуванням — світла)
 */
@Composable
fun NppPracticalApp(
    initialMode: DisplayFor = DisplayFor.HOMEWORK,
    dark: Boolean = false,
    screenFor: @Composable (DisplayFor) -> Unit
) {
    NppTheme(dark) {
        var mode by rememberSaveable { mutableStateOf(initialMode) }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.safeDrawingPadding()) {
                DisplayModeSelector(selected = mode, onSelectedChange = { mode = it })
                HorizontalDivider()
                screenFor(mode)
            }
        }
    }
}
