plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // Paparazzi — знімки екранів Compose без емулятора (запускається у GitHub Actions)
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "ua.kpi.practical_21"
    compileSdk = 34

    defaultConfig {
        applicationId = "ua.kpi.practical_21"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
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
    // Спільний модуль ПР6: тема АЕС, каркас, моделі й аналіз радіаційних даних
    implementation(project(":npp"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // Потоки сенсорів телефону (акселерометр, гіроскоп, магнітометр) з ПР5
    implementation(project(":sensors"))
    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
}
