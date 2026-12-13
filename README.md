# Driving Theory

A Kotlin Multiplatform app (Android first) and a Telegram bot for practising the German driving theory exam in English, German and Arabic.

## About this project

This started as a personal project and grew into a playground for a few things I wanted to learn and try out:

- **Personal use** — a convenient way to revise for the German driving theory exam, on my phone and through Telegram, with progress tracking and spaced repetition.
- **Testing different LLM models** — comparing models by using them to help write and review the code. The models are used for coding, not for translating questions.
- **Learning Kotlin Multiplatform** — exploring how much code (models, repositories, quiz and exam logic) can be shared across Android, iOS and web, with Android built first and the other targets coming later.

It is a hobby/experimental project, not a production app. Expect rough edges.

## Features

The Android app currently offers:

- Three-step onboarding: app language, licence class and question settings.
- Browse every question, or narrow down by theme or chapter.
- A quiz with single/multiple-choice and numeric answers, explanations, full-screen images and video questions.
- Resume the next unseen question and a dedicated practice-mistakes mode.
- A 30-question mock exam with a 45-minute timer, bookmarks, a question map and a pass/fail review.
- Learning stats: curriculum mastery, answer precision and most-retried questions.
- App language and question language are independent, and Arabic is right-to-left.

Supported languages are English, German and Arabic.

## Repository layout

- **`app/`** — the Kotlin Multiplatform app and the Gradle root. Android is implemented; iOS and web are placeholders.
- **`src/`** — the Telegram bot for practising questions with spaced repetition (see [README_BOT.md](./README_BOT.md)).
- **`scraper_base.py`, `scraper.py`, `scraper_de.py`, `scraper_ar.py`** — the scrapers that download the question data.
- **`export_app_bundle.py` / `generate_app_data.py`** — the pipeline that turns the downloaded data into app-ready Kotlin code, Android string resources and bundled assets.

The question data is downloaded/generated locally and is gitignored — it is not stored in this repository.

## Getting the data

Before building the app or running the bot, download the question data with the scrapers and then export the app bundle:

```sh
python3 scraper.py
python3 scraper_de.py
python3 scraper_ar.py
python3 export_app_bundle.py
```

The scrapers write the data to the repository root and download the associated media; `export_app_bundle.py` writes the app bundle under `data/questions/`. All of this output is gitignored. Images and videos are loaded from URLs at runtime, so the downloaded media is only needed when regenerating the data.

## Building the app

The Android app is built with Gradle and Kotlin Multiplatform. Android Studio is the easiest way to build and run it, but the command line works too.

### Prerequisites

- **JDK 17+** (used by the Gradle 9.1.0 wrapper).
- **Android SDK** with compileSdk/targetSdk 36 and build tools installed. The minimum supported SDK is 26.
- **`python3` on your `PATH`** — the Gradle build runs `generate_app_data.py` automatically before compiling, so a working Python 3 install is required even though the app itself is Kotlin.
- Run the data steps above once before a clean build: Gradle reads the generated app bundle from `data/questions/`.

### Build and test

The Gradle root is the `app/` directory (not the repository root):

```sh
cd app
./gradlew :androidApp:assembleDebug :shared:jvmTest
```

That builds the debug APK and runs the shared-module tests. Useful one-off commands:

```sh
cd app
./gradlew :androidApp:assembleDebug   # build the debug APK only
./gradlew :shared:jvmTest             # shared/KMP tests only
```

The APK is written to `app/androidApp/build/outputs/apk/debug/`.

### Run on a device or emulator

With a device connected (check with `adb devices`):

```sh
cd app
./gradlew :androidApp:installDebug
adb shell am start -n com.moanes.drivingtheory/.IntroActivity
```

### Toolchain versions

- Gradle 9.1.0 (wrapper), Kotlin 2.2.20, Android Gradle Plugin 9.0.1
- compileSdk / targetSdk 36, minSdk 26
- Application id: `com.moanes.drivingtheory`

See [app/README.md](./app/README.md) for more on the multiplatform module layout and the status of each target.

## Telegram bot

The Telegram bot is a separate Python project. See [README_BOT.md](./README_BOT.md) for setup (bot token, question files) and how to run it with `./run.sh` or `uv`.
