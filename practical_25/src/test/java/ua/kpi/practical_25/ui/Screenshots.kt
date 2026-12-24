package ua.kpi.practical_25.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import java.io.File

/** Знімок поточного стану екрана під час UI-тесту (Robolectric з нативною графікою). */
fun ComposeContentTestRule.saveScreenshot(name: String) {
    val dir = File("build/test-screens").apply { mkdirs() }
    val bmp = onRoot().captureToImage().asAndroidBitmap()
    File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
