rootProject.name = "Daio-kt"

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")
include(":baselineprofile")
include(":desktopApp")
include(":shared")
include(":core:common")
include(":core:database")
include(":core:designsystem")
include(":core:network")
include(":core:platform")
include(":core:sync")
include(":feature:academic")
include(":feature:auth")
include(":feature:planning")
include(":feature:settings")
include(":catalog")