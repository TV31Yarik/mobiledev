pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MobileDev_PR1"

// Спільний модуль: тема, перемикач режимів, спільні компоненти
include(":core")
// Окремий застосунок для кожного практичного заняття
include(":practical_1")
include(":practical_2")
include(":practical_3")
include(":practical_4")
// Практична робота №2
include(":practical_5")
include(":practical_6")
include(":practical_7")
include(":practical_8")
// Практична робота №3
include(":network")
include(":practical_9")
include(":practical_10")
include(":practical_11")
include(":practical_12")
// Практична робота №4
include(":geo")
include(":practical_13")
include(":practical_14")
include(":practical_15")
include(":practical_16")
// Практична робота №5
include(":sensors")
include(":practical_17")
include(":practical_18")
include(":practical_19")
include(":practical_20")
// Практична робота №6 (варіант 4 — АЕС з радіаційним моніторингом)
include(":npp")
include(":practical_21")
include(":practical_22")
include(":practical_23")
include(":practical_24")
include(":practical_25")
include(":practical_26")
include(":practical_26")
include(":practical_27")
