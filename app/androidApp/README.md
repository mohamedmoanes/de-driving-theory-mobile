# Android app

Compose + Material 3 client for `com.moanes.drivingtheory` (min SDK 26). It consumes `../shared/` and the generated question bundle.

`IntroActivity` (launcher) asks for app language, question language and licence class, then shows a walkthrough. It is skipped once both question language and class are saved. `HomeActivity` is currently a stub showing the saved settings.

The Material 3 theme lives in `ui/theme/`: complete color roles with light/dark tonal surfaces, MD3 type scale, shapes and 8dp spacing tokens, plus `DrivingTheoryTheme`. It follows the system light/dark setting and uses dynamic color on Android 12+; pass `dynamicColor = false` to keep the brand palette. Intro uses `Scaffold`, top app bar, progress indicators, tonal cards and an adaptive two-column layout on wider windows. Build with `./gradlew :androidApp:assembleDebug` from `app/`.
