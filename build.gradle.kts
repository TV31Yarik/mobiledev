// Кореневий build-файл: лише оголошення плагінів (apply false),
// конкретні налаштування задаються у build.gradle.kts кожного модуля.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.paparazzi) apply false
    alias(libs.plugins.ksp) apply false
}
