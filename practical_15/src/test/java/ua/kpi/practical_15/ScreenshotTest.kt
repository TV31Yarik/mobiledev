package ua.kpi.practical_15

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.geo.EnergyObjects
import ua.kpi.geo.ObjectStatus
import ua.kpi.geo.ObjectType
import ua.kpi.practical_15.data.ListQuery
import ua.kpi.practical_15.data.SortKey
import ua.kpi.practical_15.data.applyQuery
import ua.kpi.practical_15.ui.AdvancedFilterScreen
import ua.kpi.practical_15.ui.BasicFilterScreen
import ua.kpi.practical_15.ui.HomeworkFilterScreen
import ua.kpi.practical_15.ui.MediumFilterScreen
import ua.kpi.practical_15.viewmodel.FilterViewModel

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    // ---------- Unit-тести логіки пошуку, фільтрації, сортування ----------
    @Test fun search_isCaseInsensitive() =
        assertEquals(setOf(2), EnergyObjects.all.applyQuery(ListQuery(search = "БОТІЄВ")).map { it.id }.toSet())

    @Test fun multiFilter_andSort() {
        val r = EnergyObjects.all.applyQuery(ListQuery(types = setOf(ObjectType.WIND_FARM), statuses = setOf(ObjectStatus.RUNNING),
            minCapacityMw = 40.0, primary = SortKey.FORECAST, primaryDesc = true))
        assertTrue(r.all { it.type == ObjectType.WIND_FARM && it.status == ObjectStatus.RUNNING && it.capacityMw >= 40 })
        assertEquals(r.map { it.forecastMw }.sortedDescending(), r.map { it.forecastMw })
    }

    @Test fun secondarySort_breaksTies() {
        val r = EnergyObjects.all.applyQuery(ListQuery(primary = SortKey.TYPE, secondary = SortKey.CAPACITY, secondaryDesc = true))
        assertEquals("Сиваська ВЕС", r.first().name) // найбільша ВЕС — першою серед ВЕС
    }

    // ---------- Знімки екранів ----------
    @Test fun a_homework() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { HomeworkFilterScreen(FilterViewModel(initial = ListQuery(types = setOf(ObjectType.WIND_FARM), primary = SortKey.CAPACITY, primaryDesc = true))) } }
    }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { WindAppTheme { BasicFilterScreen(FilterViewModel(initial = ListQuery(search = "вес"))) } } }
    @Test fun c_medium() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { MediumFilterScreen(FilterViewModel(initial = ListQuery(types = setOf(ObjectType.WIND_FARM), minCapacityMw = 50.0, primary = SortKey.FORECAST, primaryDesc = true))) } }
    }
    @Test fun d_advanced() {
        val vm = FilterViewModel(initial = ListQuery(types = setOf(ObjectType.WIND_FARM, ObjectType.STORAGE), statuses = setOf(ObjectStatus.RUNNING),
            primary = SortKey.TYPE, secondary = SortKey.FORECAST, secondaryDesc = true))
        vm.toggleSelected(1); vm.toggleSelected(3)
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedFilterScreen(vm) } } }
    }
    @Test fun e_basic_empty() = paparazzi.snapshot { ScreenshotHost { WindAppTheme { BasicFilterScreen(FilterViewModel(initial = ListQuery(search = "сонячна"))) } } }
    @Test fun f_selector() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.MIDDLE_LEVEL) } }
}
