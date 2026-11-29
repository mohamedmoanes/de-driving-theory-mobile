# shared

Common Kotlin code (`commonMain`) for all targets. The JVM target is set up first so the module can be compiled and tested without Android or iOS tooling.

Currently in `commonMain`:

- `model/` — `Question`, `Chapter`, `Theme`, `Language`, `AnswerType`, `QuestionProgress`, `AnswerState`, and `ProgressZone`.
- `model/inClass` — shared class-pool rule using `part1` and `licenses`.
- `platform/StringResolver` — contract for resolving resource keys per language.
- `androidMain/` — `AndroidSettingsStore`, `AndroidProgressStore` and `AndroidStringResolver` backed by generated Android resources.
- `model/ProgressZones` — pure predicates for the four overlapping progress tabs.
- `repository/QuestionsRepository` — suspend API for themes, chapters, questions, class pools and chapter+class filtering.
- `repository/InMemoryQuestionsRepository` — fake implementation that indexes themes, chapters and questions.
- `repository/ProgressRepository` and `InMemoryProgressRepository` — per-question answer history and counts, written through `ProgressStore` after every answer.
- `repository/SettingsStore` — saved question language and licence class; both set means Intro is complete.
- `usecase/ProgressSummaryUseCase` — answered/total counts and zone counts for one licence class.
- `usecase/QuizSessionUseCase` — scopes questions by class/theme/chapter and picks needs-retry, then unseen, then rest.

Tests live in `commonTest`. Run `./gradlew :shared:jvmTest` from `app/`.

Generated question data lives in `../../data/questions/`, produced by `python3 export_app_bundle.py` from the repo root. There is one `<chapterId>.json` per chapter, with each record carrying `text`/`text_de`/`text_ar`, the matching options, answers and explanations, plus `licenses` and `part1` so class pools can be derived at load time. `manifest.json` lists themes with their chapters, localized names, paths and checksums. Models hold resource keys rather than text. Run `./gradlew generateQuestionSources` from `app/` to emit Kotlin data into `app/build/generated/source/questions/commonMain/kotlin` and Android strings into `shared/src/androidMain/res`; Kotlin compilation runs it automatically. `syncQuestionAssets` copies the JSON into Android assets. Media is referenced by URL only.
