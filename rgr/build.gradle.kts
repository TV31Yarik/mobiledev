// РГР: мобільний застосунок радіаційного моніторингу АЕС (варіант 4).
// Кореневий build-файл лише оголошує плагіни; налаштування — у app/build.gradle.kts.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
