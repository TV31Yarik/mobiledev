package ua.kpi.practical_25.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import java.io.File

/**
 * Знімок поточного стану екрана під час UI-тесту: коренева View активності малюється
 * програмно на Bitmap (Robolectric з нативною графікою) і зберігається як PNG.
 */
fun AndroidComposeTestRule<*, ComponentActivity>.saveScreenshot(name: String) {
    waitForIdle()
    val dir = File("build/test-screens").apply { mkdirs() }
    var bmp: Bitmap? = null
    runOnUiThread {
        val view = activity.window.decorView
        bmp = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
    }
    File(dir, "$name.png").outputStream().use { bmp!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
