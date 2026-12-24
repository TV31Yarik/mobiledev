// Спільний модуль практичної роботи №6 (варіант 4 — АЕС з радіаційним моніторингом):
// тема (світла й темна), каркас застосунку, моделі даних АЕС, генератор показників,
// бізнес-логіка аналізу радіаційного фону та спільні Compose-компоненти.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "ua.kpi.npp"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // api — модулі-застосунки отримують core (перемикач режимів, ScreenshotHost) і Compose транзитивно
    api(project(":core"))
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.ui)
    api(libs.androidx.material3)
    implementation(libs.androidx.ui.tooling.preview)
    testImplementation(libs.junit)
}
