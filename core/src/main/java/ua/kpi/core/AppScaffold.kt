package ua.kpi.core

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ua.kpi.core.ui.theme.WindAppTheme

/**
 * Спільний «каркас» для всіх застосунків практичних занять:
 * тема + перемикач режимів + екран обраного режиму.
 * Стан обраного режиму зберігається через rememberSaveable,
 * тому він не скидається при повороті екрана.
 *
 * @param initialMode режим, який відкривається при запуску
 * @param screenFor функція, яка повертає вміст екрана для заданого режиму
 */
@Composable
fun PracticalApp(
    initialMode: DisplayFor = DisplayFor.HOMEWORK,
    screenFor: @Composable (DisplayFor) -> Unit
) {
    WindAppTheme {
        var displayFor by rememberSaveable { mutableStateOf(initialMode) }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.safeDrawingPadding()) {
                DisplayModeSelector(selected = displayFor, onSelectedChange = { displayFor = it })
                HorizontalDivider()
                screenFor(displayFor)
            }
        }
    }
}
