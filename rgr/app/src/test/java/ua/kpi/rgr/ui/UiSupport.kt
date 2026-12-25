package ua.kpi.rgr.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import java.io.File

/** Знімок екрана під час UI-тесту: коренева View малюється на Bitmap і зберігається у build/screens. */
fun AndroidComposeTestRule<*, ComponentActivity>.shot(name: String) {
    waitForIdle()
    val dir = File("build/screens").apply { mkdirs() }
    var bmp: Bitmap? = null
    runOnUiThread {
        val v = activity.window.decorView
        bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }
    }
    File(dir, "$name.png").outputStream().use { bmp!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
}

/** Очікування появи тексту (дані з Room надходять асинхронно). */
fun AndroidComposeTestRule<*, ComponentActivity>.awaitText(text: String, substring: Boolean = true, timeoutMs: Long = 5_000) =
    waitUntil(timeoutMs) { onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }
