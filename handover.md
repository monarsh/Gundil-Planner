# Handover

## State

- Current version: `0.1.0-alpha.1` (pre-release, tag `v0.1.0-alpha.1`).
- Production version: none.
- Branch: `main`. Work branch `claude/epic-dirac-g2xmfu` mirrors `main`.

## Project

- Kotlin, Jetpack Compose, Room, Car App Library 1.4.0, Open-Meteo API.
- AGP 8.7.3, Kotlin 2.1.0, KSP 2.1.0-1.0.29, Gradle 8.14.3, compileSdk 35.
- Modules:
  - `:core`: models, Room database, settings, weather and geocoding clients, `PlannerGraph` (manual DI).
  - `:car`: `PlannerCarAppService` and car screens (Agenda, EventDetail, Hourly, Places).
  - `:app`: phone, tablet, foldable UI. Declares the car service for Android Auto.
  - `:automotive`: Android Automotive OS app. Same package id `com.gundil.planner`.

## Key files

- Weather logic: `core/.../weather/WeatherModels.kt` (range summary, advice).
- API client: `core/.../weather/WeatherRepository.kt` (30 min cache per location).
- Phone state: `app/.../PlannerViewModel.kt`.
- Adaptive layout: `app/.../ui/PlannerApp.kt`.

## Versioning

- Semantic versioning. The `VERSION` file holds the version. Gradle reads it.
- Every change: bump `VERSION` to a new pre-release, for example `0.1.0-alpha.2`.
- Push to `main`. CI (`.github/workflows/android.yml`, GitHub-hosted runner) creates tag `v<VERSION>` and a GitHub release with APKs.
- The session proxy blocks tag pushes and GitHub API writes. CI creates the tags.
- Pre-release: version contains `-`. Production: plain `X.Y.Z`.
- On a production request: set `VERSION` to `X.Y.Z`, conclude pre-releases into `releases.md`, push.

## Verified

- `:core:testDebugUnitTest` passes (4 tests).
- Debug and release APKs build for `:app` and `:automotive`.
- Not verified: run on a device, emulator or DHU.

## Next steps

- Test on a phone, a tablet, the Android Auto DHU and an Automotive emulator.
- Replace the debug signing key with a release key for Play Store.
- Add event reminders with a weather summary.
- Add a home-screen widget.
- Car category is `POI`. Review Play policy for car apps before submission.
