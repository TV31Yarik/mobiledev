package ua.kpi.practical_27.release

import android.graphics.pdf.PdfDocument
import ua.kpi.npp.data.NppData
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.data.RadiationLevel
import java.io.File

/**
 * Самоперевірка ключових функцій перед релізом — запускається на тестовому пристрої
 * з release-збірки, щоб переконатися, що після R8-оптимізації нічого не зламалося.
 */
object SelfCheck {
    enum class Status(val title: String) { OK("OK"), FAIL("Помилка"), SKIPPED("Пропущено") }
    data class Item(val name: String, val status: Status, val details: String, val ms: Long)

    fun run(cacheDir: File, pdfAvailable: Boolean = true): List<Item> = listOf(
        check("Генерація даних ПРК") {
            val r = NppData.readings(48); require(r.size == 48 * 8); "${r.size} вимірів за 48 год"
        },
        check("Класифікація рівнів") {
            require(RadiationLevel.of(0.12) == RadiationLevel.NORMAL && RadiationLevel.of(1.5) == RadiationLevel.ALARM); "пороги 0.30 / 1.20 мкЗв/год"
        },
        check("Аналіз тенденцій і дози") {
            val s = NppData.series("S1", 48)
            "тенденція: ${RadiationAnalyzer.trend(s.map { it.doseRate }).title}, доза ${"%.2f".format(RadiationAnalyzer.accumulatedDose(s))} мкЗв"
        },
        check("Запис/читання файлу (CSV)") {
            val f = File(cacheDir, "selfcheck.csv")
            f.writeText(NppData.readings(2).joinToString("\n") { "${it.timeMillis};${it.postId};${it.doseRate}" })
            val n = f.readLines().size; f.delete(); require(n == 16); "$n рядків"
        },
        if (pdfAvailable) check("Генерація PDF (PdfDocument)") {
            val doc = PdfDocument()
            try {
                val p = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                p.canvas.drawText("АЕС-Монітор: самоперевірка", 40f, 60f, android.graphics.Paint().apply { textSize = 16f })
                doc.finishPage(p)
                val f = File(cacheDir, "selfcheck.pdf"); f.outputStream().use(doc::writeTo)
                val size = f.length(); f.delete(); require(size > 0); "$size байт"
            } finally { doc.close() }
        } else Item("Генерація PDF (PdfDocument)", Status.SKIPPED, "недоступно в тестовому середовищі", 0)
    )

    private fun check(name: String, block: () -> String): Item {
        val t = System.nanoTime()
        return runCatching(block).fold(
            { Item(name, Status.OK, it, (System.nanoTime() - t) / 1_000_000) },
            { Item(name, Status.FAIL, it.message ?: it.javaClass.simpleName, (System.nanoTime() - t) / 1_000_000) })
    }
}
