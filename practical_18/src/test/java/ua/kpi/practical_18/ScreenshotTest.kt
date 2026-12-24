package ua.kpi.practical_18

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_18.notifications.AppNotification
import ua.kpi.practical_18.notifications.Category
import ua.kpi.practical_18.notifications.FakeNotifier
import ua.kpi.practical_18.notifications.NotifStatus
import ua.kpi.practical_18.notifications.NotificationStore
import ua.kpi.practical_18.ui.AdvancedNotifScreen
import ua.kpi.practical_18.ui.BasicNotifScreen
import ua.kpi.practical_18.ui.HomeworkNotifScreen
import ua.kpi.practical_18.ui.MediumNotifScreen
import ua.kpi.practical_18.viewmodel.NotifUiState
import ua.kpi.practical_18.viewmodel.NotificationsViewModel
import ua.kpi.sensors.SimulatedSensorSource

/** Знімки ПЗ18: список сповіщень у застосунку (шторку Android у тестовому середовищі не відображено). */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val notifier = FakeNotifier()
    private val sensors = SimulatedSensorSource()
    private val t0 = 1_766_585_400_000L

    @Before fun seed() {
        NotificationStore.replaceAll(listOf(
            AppNotification(5, Category.PUSH, "Диспетчер ВЕС", "Штормове попередження: вітер до 27 м/с, турбіни перейдуть у захисний режим", NotifStatus.SHOWN, t0 + 50_000, true),
            AppNotification(4, Category.TEMPERATURE, "Перегрів батареї СНЕ", "Поточна температура: 37.2 °C. Підтвердіть отримання або відкладіть.", NotifStatus.CONFIRMED, t0 + 40_000, true),
            AppNotification(3, Category.MAINTENANCE, "Нагадування ТО", "Завтра о 09:00 — огляд лопатей Т-12", NotifStatus.SCHEDULED, t0 + 30_000),
            AppNotification(2, Category.POWER, "Потужність ВЕС", "Виробіток перевищив прогноз на 12 %", NotifStatus.SNOOZED, t0 + 20_000, true),
            AppNotification(1, Category.TEMPERATURE, "Температура обладнання", "Температура інвертора 68 °C", NotifStatus.SHOWN, t0 + 10_000)
        ))
    }

    private fun vm(s: NotifUiState = NotifUiState()) = NotificationsViewModel(notifier, sensors, s)

    @Test fun a_homework() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { HomeworkNotifScreen(notifier, sensors, false, vm(NotifUiState(monitoring = true, temperature = 37.2f, threshold = 36f, message = "Нагадування заплановано через 1 хв"))) } }
    }
    @Test fun b_basic() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { BasicNotifScreen(notifier, sensors, false, vm(NotifUiState(countdown = 3))) } }
    }
    @Test fun c_medium() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { MediumNotifScreen(notifier, sensors, false, vm(NotifUiState(categories = setOf(Category.TEMPERATURE, Category.POWER, Category.PUSH), message = "Заплановано сповіщень: 2 (через 5, 10, 15 с)"))) } }
    }
    @Test fun d_advanced() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { AdvancedNotifScreen(notifier, sensors, false, vm(NotifUiState(monitoring = true, temperature = 37.2f, threshold = 36f))) } }
    }
    @Test fun e_selector() = paparazzi.snapshot { ScreenshotHost { AppContent(notifier, sensors, DisplayFor.BASIC_LEVEL, askPermission = false) } }
}
