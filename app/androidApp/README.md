# Android app

Compose + Material 3 client for `com.moanes.drivingtheory` (min SDK 26). It consumes `../shared/` and the generated question bundle.

`IntroActivity` (launcher) asks for app language, question language and licence class, then shows a walkthrough. It is skipped once both question language and class are saved. `HomeActivity` shows a progress card for the saved class plus entry buttons for all questions, by theme, by chapter, exams (disabled), knowledge base and settings; unimplemented entries show a placeholder. `HomeViewModel` owns a `StateFlow<HomeUiState>` with the summary, loading flag and selected destination.

Koin is started in `DrivingTheoryApp`. `di/appModule` provides `SettingsStore`, `ProgressStore`, both repositories, `ProgressSummaryUseCase`, `IntroViewModel` and `HomeViewModel`. `SettingsStore` is still touched only by `IntroViewModel`. `IntroViewModel` owns a `StateFlow<IntroUiState>` holding the step, walkthrough page, progress fraction and selections; the screen renders that state and sends events. Home receives the chosen class via the `EXTRA_LICENSE_CLASS` intent extra and passes it to `HomeViewModel` as a Koin parameter.

The Material 3 theme lives in `ui/theme/`: complete color roles with light/dark tonal surfaces, MD3 type scale, shapes and 8dp spacing tokens, plus `DrivingTheoryTheme`. It follows the system light/dark setting and uses dynamic color on Android 12+; pass `dynamicColor = false` to keep the brand palette. Intro uses `Scaffold`, top app bar, progress indicators, tonal cards and an adaptive two-column layout on wider windows. Build with `./gradlew :androidApp:assembleDebug` from `app/`.
