plugins {
    alias(libs.plugins.daio.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":core:database"))
            implementation(project(":core:network"))
            implementation(project(":core:platform"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
