package ua.kpi.practical_22

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.UnitStatus
import ua.kpi.practical_22.data.CsvCodec
import ua.kpi.practical_22.data.DemoJournal
import ua.kpi.practical_22.data.FileFormat
import ua.kpi.practical_22.data.JournalRecord
import ua.kpi.practical_22.data.JournalRepository
import ua.kpi.practical_22.data.JsonCodec

/** Перевірка запису/читання CSV і JSON та обробки помилок. */
class CodecTest {
    @get:Rule val tmp = TemporaryFolder()
    private val rec = JournalRecord(NppTime.DEMO_START, 2, 987.4, 54.3, 0.162, UnitStatus.RUNNING, "Обхід, \"зауважень немає\"")

    @Test fun csv_roundTrip_keepsQuotesAndCommas() {
        val back = CsvCodec.decode(CsvCodec.encode(listOf(rec)))
        assertTrue(back.errors.isEmpty())
        assertEquals(rec, back.records.single())
    }

    @Test fun csv_badLines_areReported() {
        val text = CsvCodec.encode(listOf(rec)) + "01.12.2026 25:00,7,abc,1,0.1,RUNNING,\nбез полів\n"
        val r = CsvCodec.decode(text)
        assertEquals(1, r.records.size)
        assertEquals(2, r.errors.size)
        assertTrue(r.errors[0].startsWith("Рядок 3"))
    }

    @Test fun json_roundTrip_demoJournal() {
        val data = DemoJournal.generate(days = 2)
        val back = JsonCodec.decode(JsonCodec.encode(data))
        assertTrue(back.errors.isEmpty())
        assertEquals(data, back.records)
    }

    @Test fun json_invalid_doesNotCrash() {
        val r = JsonCodec.decode("{\"records\": [ {\"time\": \"01.12.2026 10:00\", \"unit\": 9 ")
        assertTrue(r.records.isEmpty()); assertFalse(r.errors.isEmpty())
        val missing = JsonCodec.decode("{\"records\": [ {\"time\": \"01.12.2026 10:00\", \"unit\": 1} ]}")
        assertEquals("Запис #1: відсутнє або некоректне поле", missing.errors.single())
    }

    @Test fun repository_appendAndMissingFile() {
        val repo = JournalRepository(tmp.newFolder("j"))
        assertFalse(repo.load(FileFormat.CSV).fileExists)
        repo.append(FileFormat.CSV, rec); repo.append(FileFormat.CSV, rec.copy(unit = 3))
        assertEquals(2, repo.load(FileFormat.CSV).records.size)
        repo.append(FileFormat.JSON, rec)
        assertEquals(1, repo.load(FileFormat.JSON).records.size)
    }
}
