package ua.kpi.practical_14

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.geo.EnergyObjects
import ua.kpi.geo.MapMode
import ua.kpi.geo.ObjectType
import ua.kpi.practical_14.ui.AdvancedListMapScreen
import ua.kpi.practical_14.ui.HomeworkListScreen
import ua.kpi.practical_14.ui.MediumListScreen
import ua.kpi.practical_14.viewmodel.ObjectsViewModel

/** Знімки ПЗ14. Мапа — у режимі офлайн-схеми (тайли OSM потребують мережі). */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    @Test fun a_homework() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.HOMEWORK, MapMode.SCHEMATIC) } }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.BASIC_LEVEL, MapMode.SCHEMATIC) } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.MIDDLE_LEVEL, MapMode.SCHEMATIC) } }
    @Test fun d_advanced() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.ADVANCED_LEVEL, MapMode.SCHEMATIC) } }

    @Test fun e_medium_details() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { MediumListScreen(ObjectsViewModel(), startDestination = "details/{id}") } }
    }
    @Test fun f_advanced_selected() {
        val vm = ObjectsViewModel().apply { selectExact(2) }
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedListMapScreen(vm, MapMode.SCHEMATIC) } } }
    }
    @Test fun g_homework_empty() {
        // Колекція без ВЕС при фільтрі «ВЕС» → порожній результат і повідомлення користувачу
        val vm = ObjectsViewModel(EnergyObjects.all.filter { it.type != ObjectType.WIND_FARM })
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { HomeworkListScreen(vm) } } }
    }
}
