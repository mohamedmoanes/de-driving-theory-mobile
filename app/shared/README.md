# shared

Common Kotlin code (`commonMain`) for all targets. The JVM target is set up first so the module can be compiled and tested without Android or iOS tooling.

Currently in `commonMain`:

- `model/` — `Question` and `Category`.
- `repository/QuestionsRepository` — suspend API used by presentation code.
- `repository/InMemoryQuestionsRepository` — fake implementation that indexes questions by id and category.

Tests live in `commonTest`. Run `./gradlew :shared:jvmTest` from `app/`.

The models are intentionally small; translations, media references and the generated bundle will be added when the scraper export is implemented.
