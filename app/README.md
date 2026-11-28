# Kotlin Multiplatform app

Application built on the question banks in this repository. The shared module and the Android client exist so far.

## Targets

| Directory | Platform | Status |
| --- | --- | --- |
| `shared/` | Common code used by every target | JVM target with models, repository and in-memory fake |
| `androidApp/` | Android | Compose + Material 3 intro flow and Home with progress |
| `iosApp/` | iOS | To be implemented later |
| `webApp/` | Web | To be implemented later |

## Build

Run `./gradlew :shared:jvmTest` from this directory for shared tests, or `./gradlew :androidApp:assembleDebug` to build the Android app.

## Planned approach

- The scrapers remain the single source of truth for question data.
- A scraper step will emit an app-ready bundle into this directory, and that bundle will be committed so a clean clone can build without the Python toolchain.
- `shared/` will own the data models and loading logic. Each platform target will only supply the bundled files.

See each platform directory for its own README.
