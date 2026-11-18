plugins {
    `kotlin-dsl`
}

group = "com.beckarby.daio.buildlogic"

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "daio.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "daio.kmp.compose"
            implementationClass = "KmpComposeConventionPlugin"
        }
    }
}
