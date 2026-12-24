plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // Paparazzi — знімки екранів Compose без емулятора (запускається у GitHub Actions)
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "ua.kpi.practical_27"
    compileSdk = 34

    defaultConfig {
        applicationId = "ua.kpi.practical_27"
        minSdk = 26
        targetSdk = 34
        versionCode = 6
        versionName = "1.0.0"
    }

    // Підпис release-збірки. Ключ НЕ зберігається в репозиторії: шлях і паролі беруться
    // зі змінних середовища (у GitHub Actions ключ створюється keytool перед збіркою).
    // Якщо ключа немає — release підписується debug-ключем, щоб збірка не падала.
    val releaseKeystore = System.getenv("NPP_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        create("release") {
            if (releaseKeystore != null) {
                storeFile = releaseKeystore
                storePassword = System.getenv("NPP_STORE_PASSWORD")
                keyAlias = System.getenv("NPP_KEY_ALIAS") ?: "npp"
                keyPassword = System.getenv("NPP_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "MINIFIED", "false")
        }
        release {
            // R8: видалення невикористаного коду, обфускація імен і стиснення ресурсів
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("boolean", "MINIFIED", "true")
            signingConfig = if (releaseKeystore != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    // Варіанти збірки (build flavors): демонстраційна і повна версія
    flavorDimensions += "edition"
    productFlavors {
        create("demo") {
            dimension = "edition"
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            resValue("string", "app_name", "АЕС-Монітор Демо")
            buildConfigField("String", "EDITION", "\"Демо\"")
            buildConfigField("int", "POSTS_LIMIT", "4")
            buildConfigField("boolean", "PDF_EXPORT", "false")
        }
        create("full") {
            dimension = "edition"
            resValue("string", "app_name", "АЕС-Монітор")
            buildConfigField("String", "EDITION", "\"Повна\"")
            buildConfigField("int", "POSTS_LIMIT", "8")
            buildConfigField("boolean", "PDF_EXPORT", "true")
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
        buildConfig = true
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

    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
}
