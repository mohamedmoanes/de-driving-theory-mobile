# AGENTS.md

Guidance for coding agents working in this repository.

## Project

German driving-theory app built with Kotlin Multiplatform. Android comes first; iOS (`app/iosApp`) and web (`app/webApp`) come later. Scraped question banks supply the content. The Telegram bot in `src/` reads the same root JSON files.

## Working rules

- Do not commit, amend or push unless the user explicitly asks. Commit messages are short, lowercase and plain (e.g. `add koin and IntroViewmodel`).
- Do not add code comments.
- Do not create new README or doc files unless asked. Editing existing READMEs to keep them accurate is fine.
- When the user asks for "rubber quack" / mentor mode, answer Socratically. Mirror the problem, ask one question, offer a graded hint, and ask before implementing. Otherwise implement directly.
- Delete code that becomes unused after a change, including constants, data classes, extras and imports.
- Verify every change with a build before reporting it as done.

## Build and verify

The Gradle root is `app/`, not the repo root.

```sh
cd app
./gradlew :androidApp:assembleDebug :shared:jvmTest
```

- `python3` must be on `PATH`, because the build runs the data generator.
- Toolchain: Gradle 9.1.0 wrapper, Kotlin 2.2.20, AGP 9.0.1, compileSdk/targetSdk 36, minSdk 26.
- App id is `com.moanes.drivingtheory` and the shared namespace is `com.drivingtheory`.
- Material icons come from `androidx.compose.material:material-icons-extended`, version managed by the Compose BOM.
- `BuildConfig` is enabled for `androidApp`; use `BuildConfig.VERSION_NAME` for the app version instead of hardcoding it.

### Version constraints

- Compose BOM `2026.05.01`. Newer BOMs require compileSdk 37.
- `kotlinx-collections-immutable` `0.4.0`. 0.5.x is built with Kotlin 2.3. Shared composables take `ImmutableList` instead of `List` so their parameters stay stable.
- Koin `4.1.1` (`koin-androidx-compose`, `koin-core-viewmodel`). Koin 4.2.x requires Kotlin 2.3. Use `org.koin.core.module.dsl.viewModel` for the ViewModel DSL.
- The shared module uses `com.android.kotlin.multiplatform.library`. Its Android config lives inside `kotlin { android { ... } }` with `androidResources { enable = true }`.

## Data pipeline

1. The Python scrapers (`scraper_base.py` plus the thin `scraper.py`, `scraper_de.py` and `scraper_ar.py`) write the root `driving_theory_questions*.json` files. The bot loads these through `src/utils/question_loader.py`; keep their format stable.
2. `export_app_bundle.py` writes `data/questions/<chapterId>.json` and `data/questions/manifest.json` (schemaVersion 3, themes → chapters, plus `part1`, `licenses`, `points` and `text` / `text_de` / `text_ar` fields).
3. `generate_app_data.py` runs as the Gradle task `generateQuestionSources`, which executes automatically before compile. It emits:
   - Kotlin into `app/build/generated/source/questions/commonMain/kotlin`: `GeneratedCatalog.kt` with `generatedThemes`, `generatedQuestions` and `generatedLicenseClasses`, plus one file per chapter.
   - Android strings into `app/shared/src/androidMain/res/values{,-de,-ar}/strings.xml`. These are generated and gitignored, so never edit them by hand.
4. `syncQuestionAssets` copies the JSON into the androidMain assets, which are also gitignored.

String resource keys:

- `question_<id>_text`, `question_<id>_option_N`, `question_<id>_answer_N` and `question_<id>_explanation`, where `.` and `-` in `<id>` become `_`.
- `chapter_<id>_text` and `theme_<id>_text`.

When the correct answer is one of the options, its answer key maps to that option key. Numeric questions use `AnswerType.Input`.

## Android architecture

- Every screen consists of an Activity, a ViewModel and a `UiState` data class exposed through `StateFlow`. Files are named `XActivity.kt`, `XViewModel.kt` and `XUiState.kt` in `com.moanes.drivingtheory`.
- Dependency injection uses Koin and is configured in `di/AppModule.kt`. Register all ViewModels, stores, repositories and use cases there, and obtain ViewModels in Compose with `koinViewModel()`.
- Navigation:
  - Every Activity exposes `companion object { fun newIntent(context, ...): Intent }`. Never build an `Intent` at the call site.
  - Extras (`EXTRA_THEME_ID`, `EXTRA_CHAPTER_ID`, `EXTRA_QUESTION_ID`) are read in the ViewModel through `SavedStateHandle`, not in the Activity.
  - Pass only IDs. The quiz receives just a question ID, loads the questions for the current licence class and starts at that ID.
- Read the language and licence class from the Koin `SettingsStore`. Never pass them as intent extras. AppCompat `autoStoreLocales` owns the app language.
- Shared logic lives in `app/shared/src/commonMain/kotlin/com/drivingtheory`, organised into `model`, `repository`, `usecase` (`QuizSessionUseCase`, `ExamSessionUseCase`, `ProgressSummaryUseCase`) and `platform`. The Android implementations (`AndroidSettingsStore`, `AndroidProgressStore`, `AndroidStringResolver`) live in `shared/src/androidMain`.

## UI

- Compose with Material 3 and the Stitch palette. `dynamicColor` defaults to `false`.
- Reuse the components in `ui/components/AppComponents.kt` (`AppTopBar`, `AppCard`, `IconBadge`, `StatusPill`, `SearchField`, `FilterChipRow`, `ChoiceButton`, `ChoiceDialog`, `FullScreenDialog`, `SectionCard`, `ProgressHeader`, `SelectionCard`, `PrimaryButton`) and the spacing values in `ui/theme/Dimen`.
- `AppTopBar(title, onBack, actions)` renders a back arrow and optional actions; sub-screens pass `finish()` from the Activity.
- Use `Scaffold` as the screen root, without an extra `Surface` wrapper.
- Split large screens into small private composables. Model UI data as typed classes (e.g. `QuizOption(key, label)`), not `Pair`s.
- Every user-facing string goes in `androidApp/src/main/res/values{,-de,-ar}/strings.xml`, with all three languages kept in sync. The only supported languages are en, de and ar, and ar is RTL.
- Designs live in Stitch project `5802935726275284224`; follow them when building or restyling a screen.

## Current flows

- Intro (3-step onboarding: language, licence class, settings) → Home.
- Home → All questions → `QuestionsListActivity` → `QuizActivity`.
- Home → By theme → `BrowseActivity` (theme cards, filtered by theme) → `QuestionsListActivity` → `QuizActivity`.
- Home → By chapter → `BrowseActivity` (chapters grouped by theme, filtered by chapter) → `QuestionsListActivity` → `QuizActivity`.
- Home → Resume → `QuizActivity` at the next unseen question, falling back to the first question; Home → Practice mistakes → `QuestionsListActivity` filtered to `NeedsRetry`.
- Home → profile icon → `SettingsActivity` (app language, question language and licence class are editable).
- Home → Mock Exam → `ExamActivity` (30 sampled questions, 45-minute timer, bookmark/mark for review, question map); finishing sends the attempt id to `ExamResultActivity` (pass mark, fault points, missed-question review with explanation, retry wrong questions). The attempt is held in `InMemoryExamAttemptRepository` keyed by id; only the id is passed between activities.
- Home → Learning Stats → `StatsActivity` (curriculum mastery, answer precision, attempts-to-right buckets, theme performance, most-retried questions, drill mistakes and export summary). Metrics are computed from `ProgressRepository` and `ProgressSummaryUseCase`.
- Knowledge base is a placeholder.
- The quiz shows images full screen. For video questions, options stay hidden until the user opens the video player; once opened, the video is locked on return to the question and the options are shown. The player plays in landscape with no seek bar or controls, has a replay button that does not consume another view, and counts at most one view per question per quiz session; the counter is held in the ViewModel and is not persisted.
