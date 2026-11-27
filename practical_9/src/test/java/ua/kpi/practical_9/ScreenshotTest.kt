package ua.kpi.practical_9

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.network.mock.MockData
import ua.kpi.practical_9.data.BasicTaskRepository
import ua.kpi.practical_9.data.Task
import ua.kpi.practical_9.data.TaskRepository
import ua.kpi.practical_9.data.source.InMemoryTaskDataSource
import ua.kpi.practical_9.data.source.RemoteTaskDataSource
import ua.kpi.practical_9.data.toDomain
import ua.kpi.practical_9.ui.HomeworkTasksScreen
import ua.kpi.practical_9.viewmodel.TasksViewModel

/** Віддалене джерело-заглушка з даними mock-сервера (без мережевих викликів). */
private class FakeRemote : RemoteTaskDataSource {
    override suspend fun fetchAll() = MockData.tasks.map { it.toDomain() }
    override suspend fun create(task: Task) = task
    override suspend fun update(task: Task) = task
    override suspend fun delete(id: Long) {}
}

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val serverTasks = MockData.tasks.map { it.toDomain() }

    private fun deps() = AppDependencies(
        basic = BasicTaskRepository(InMemoryTaskDataSource(serverTasks.take(3))),
        tasks = TaskRepository(InMemoryTaskDataSource(serverTasks, lastSync = 1), FakeRemote())
    )

    @Test fun a_homework() = paparazzi.snapshot { ScreenshotHost { AppContent(deps(), DisplayFor.HOMEWORK, autoLoad = false) } }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { AppContent(deps(), DisplayFor.BASIC_LEVEL, autoLoad = false) } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { AppContent(deps(), DisplayFor.MIDDLE_LEVEL, autoLoad = false) } }
    @Test fun d_advanced() = paparazzi.snapshot { ScreenshotHost { AppContent(deps(), DisplayFor.ADVANCED_LEVEL, autoLoad = false) } }

    @Test fun e_homework_edit() {
        val repo = TaskRepository(InMemoryTaskDataSource(serverTasks, lastSync = 1), FakeRemote())
        val vm = TasksViewModel(repo)
        vm.edit(serverTasks[1])
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { HomeworkTasksScreen(repo, autoLoad = false, vm = vm) } } }
    }
}
