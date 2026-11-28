# Android app

Compose + Material 3 client for `com.moanes.drivingtheory` (min SDK 26). It consumes `../shared/` and the generated question bundle.

`IntroActivity` (launcher) asks for app language, question language and licence class, then shows a walkthrough. It is skipped once both question language and class are saved. `HomeActivity` is currently a stub showing the saved settings. Build with `./gradlew :androidApp:assembleDebug` from `app/`.
