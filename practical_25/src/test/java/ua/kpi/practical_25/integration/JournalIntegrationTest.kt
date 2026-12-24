package ua.kpi.practical_25.integration

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ua.kpi.npp.data.DoseReading
import ua.kpi.npp.data.NppTime
import ua.kpi.practical_25.MainDispatcherRule
import ua.kpi.practical_25.data.FileReadingsRepository
import ua.kpi.practical_25.viewmodel.JournalViewModel

/**
 * Інтеграційні тести: ViewModel + справжній файловий репозиторій у тимчасовій теці.
 * Перевіряється весь ланцюжок «введення → валідація → запис у файл → читання → стан UI».
 */
class JournalIntegrationTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val tmp = TemporaryFolder()

    @Test fun addReading_persistsToFile_andAppearsInState() = runTest {
        val file = tmp.root.resolve("readings.csv")
        var t = NppTime.DEMO_START
        val vm = JournalViewModel(FileReadingsRepository(file)) { t.also { t += NppTime.HOUR } }
        assertTrue(vm.add("P1", "0,152"))
        assertTrue(vm.add("S1", "0.410"))
        val state = vm.state.value
        assertEquals(2, state.items.size)
        assertEquals("S1", state.items.first().postId)          // нові зверху
        assertTrue(state.saved)
        // Новий екземпляр ViewModel (наприклад, після перезапуску) читає ті самі дані з файлу
        assertEquals(2, JournalViewModel(FileReadingsRepository(file)).state.value.items.size)
    }

    @Test fun invalidInput_isNotSaved() = runTest {
        val file = tmp.root.resolve("r.csv")
        val vm = JournalViewModel(FileReadingsRepository(file))
        assertFalse(vm.add("P1", "-3"))
        assertNotNull(vm.state.value.error)
        assertFalse(file.exists())
    }

    @Test fun corruptedLines_areSkipped() = runTest {
        val file = tmp.root.resolve("bad.csv")
        file.writeText("${NppTime.DEMO_START};P1;0.15\nрядок без формату\n123;XX;0.1\n${NppTime.DEMO_START};P2;abc\n")
        assertEquals(listOf(DoseReading(NppTime.DEMO_START, "P1", 0.15)), FileReadingsRepository(file).all())
    }
}
