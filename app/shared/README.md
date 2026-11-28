# shared

Common Kotlin code (`commonMain`) for all targets. The JVM target is set up first so the module can be compiled and tested without Android or iOS tooling.

Currently in `commonMain`:

- `model/` — `Question`, `Chapter`, `Theme`, `QuestionProgress`, `AnswerState`, and `ProgressZone`.
- `model/ProgressZones` — pure predicates for the four overlapping progress tabs.
- `repository/QuestionsRepository` — suspend API used by presentation code.
- `repository/InMemoryQuestionsRepository` — fake implementation that indexes questions by id and category.
- `repository/ProgressRepository` and `InMemoryProgressRepository` — per-question answer history and counts.

Tests live in `commonTest`. Run `./gradlew :shared:jvmTest` from `app/`.

Generated question data lives in `../../data/questions/`, produced by `python3 export_app_bundle.py` from the repo root. There is one `<chapterId>.json` per chapter, with each record carrying `text`/`text_de`/`text_ar`, the matching options, answers and explanations, plus `licenses` and `part1` so class pools can be derived at load time. `manifest.json` lists themes with their chapters, localized names, paths and checksums. Media is referenced by URL only. Run `./gradlew syncQuestionAssets` from `app/` to copy the bundle into Android assets.
