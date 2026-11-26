# Kotlin Multiplatform app

Skeleton for a future application built on the question banks in this repository. Nothing here is implemented yet.

## Targets

| Directory | Platform | Status |
| --- | --- | --- |
| `shared/` | Common code used by every target | Placeholder |
| `androidApp/` | Android | To be implemented later |
| `iosApp/` | iOS | To be implemented later |
| `webApp/` | Web | To be implemented later |

## Planned approach

- The scrapers remain the single source of truth for question data.
- A scraper step will emit an app-ready bundle into this directory, and that bundle will be committed so a clean clone can build without the Python toolchain.
- `shared/` will own the data models and loading logic. Each platform target will only supply the bundled files.

See each platform directory for its own README.
