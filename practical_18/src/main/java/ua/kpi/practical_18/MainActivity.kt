package ua.kpi.practical_18

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_18.notifications.AndroidNotifier
import ua.kpi.practical_18.notifications.NotifStatus
import ua.kpi.practical_18.notifications.NotificationStore
import ua.kpi.practical_18.notifications.Notifier
import ua.kpi.practical_18.ui.AdvancedNotifScreen
import ua.kpi.practical_18.ui.BasicNotifScreen
import ua.kpi.practical_18.ui.HomeworkNotifScreen
import ua.kpi.practical_18.ui.MediumNotifScreen
import ua.kpi.sensors.AndroidSensorSource
import ua.kpi.sensors.SensorSource

/** Практичне заняття №18: локальні сповіщення (і імітація push) для подій ВЕС. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AndroidNotifier.createChannels(this)
        handleOpen(intent)
        val notifier = AndroidNotifier(applicationContext)
        val sensors = AndroidSensorSource(applicationContext)
        setContent { AppContent(notifier, sensors) }
    }

    /** Відкриття застосунку з сповіщення («Деталі») позначає його переглянутим. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOpen(intent)
    }

    private fun handleOpen(intent: Intent?) {
        val id = intent?.getIntExtra(AndroidNotifier.EXTRA_OPEN_ID, -1) ?: -1
        if (id >= 0) NotificationStore.setStatus(id, NotifStatus.OPENED)
    }
}

/** @param askPermission запитувати дозвіл POST_NOTIFICATIONS (у тестах false) */
@Composable
fun AppContent(notifier: Notifier, sensors: SensorSource, initialMode: DisplayFor = DisplayFor.HOMEWORK, askPermission: Boolean = true) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkNotifScreen(notifier, sensors, askPermission)
            DisplayFor.BASIC_LEVEL -> BasicNotifScreen(notifier, sensors, askPermission)
            DisplayFor.MIDDLE_LEVEL -> MediumNotifScreen(notifier, sensors, askPermission)
            DisplayFor.ADVANCED_LEVEL -> AdvancedNotifScreen(notifier, sensors, askPermission)
        }
    }
}
