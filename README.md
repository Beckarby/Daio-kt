This is a Kotlin Multiplatform project targeting Android, iOS, and Desktop (JVM).

* [/iosApp](./iosApp/iosApp) contains the iOS application entry point.

* [/shared](./shared/src) is the root shared module across Android, iOS, and Desktop.
  It contains:
  - [commonMain](./shared/src/commonMain/kotlin) for code shared across all targets.
  - [androidMain](./shared/src/androidMain/kotlin), [iosMain](./shared/src/iosMain/kotlin), and [jvmMain](./shared/src/jvmMain/kotlin) for platform-specific code.

* [/core/designsystem](./core/designsystem) contains the DAIO themes, tokens, and decoupled UI components.

* [/catalog](./catalog) is a standalone Desktop (JVM) app showcasing all `:core:designsystem` components across all themes and brightness modes.

### Running the apps

Use the run configurations in your IDE's toolbar, or these Gradle commands:

- Android app: `./gradlew :androidApp:assembleDebug`
- Desktop app: `./gradlew :desktopApp:run`
- Design System Catalog: `./gradlew :catalog:run`
- iOS app: open [/iosApp](./iosApp) in Xcode and run it from there.

### Running tests

- Android tests: `./gradlew :shared:testAndroidHostTest`
- Desktop / JVM tests: `./gradlew :shared:jvmTest :core:designsystem:jvmTest`
- iOS tests (macOS): `./gradlew :shared:iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html) and [Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/).