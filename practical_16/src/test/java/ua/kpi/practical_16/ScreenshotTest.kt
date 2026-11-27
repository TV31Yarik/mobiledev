package ua.kpi.practical_16

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.geo.GeoPos
import ua.kpi.geo.MapMode
import ua.kpi.geo.ObjectStatus
import ua.kpi.geo.ObjectType
import ua.kpi.practical_16.ui.AdvancedGeoScreen
import ua.kpi.practical_16.ui.BasicGeoScreen
import ua.kpi.practical_16.ui.HomeworkGeoScreen
import ua.kpi.practical_16.ui.MediumGeoScreen
import ua.kpi.practical_16.viewmodel.GeoFilter
import ua.kpi.practical_16.viewmodel.GeoSort
import ua.kpi.practical_16.viewmodel.GeoViewModel
import ua.kpi.practical_16.viewmodel.LocationState

/**
 * Знімки ПЗ16. Позиція користувача фіксована (Миколаїв), мапа — офлайн-схема
 * (тайли OSM і GPS-приймач доступні лише на реальному пристрої).
 */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val here = LocationState(GeoPos(46.97, 31.99), updates = 3)

    @Test fun a_homework() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { HomeworkGeoScreen(GeoViewModel(initialLocation = here, initialSelected = 3), MapMode.SCHEMATIC, gps = false) } }
    }
    @Test fun b_basic() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { BasicGeoScreen(GeoViewModel(initialLocation = here), MapMode.SCHEMATIC, gps = false) } }
    }
    @Test fun c_medium() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { MediumGeoScreen(GeoViewModel(initialLocation = here, initialSelected = 2), MapMode.SCHEMATIC, gps = false) } }
    }
    @Test fun d_advanced() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { AdvancedGeoScreen(GeoViewModel(initialLocation = here, initialSelected = 1,
            initialFilter = GeoFilter(types = setOf(ObjectType.WIND_FARM), statuses = setOf(ObjectStatus.RUNNING), sort = GeoSort.DISTANCE)), MapMode.SCHEMATIC, gps = false) } }
    }
    @Test fun e_denied() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { BasicGeoScreen(GeoViewModel(initialLocation = LocationState(permissionDenied = true)), MapMode.SCHEMATIC, gps = false) } }
    }
    @Test fun f_selector() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.MIDDLE_LEVEL, MapMode.SCHEMATIC, gps = false) } }
}
