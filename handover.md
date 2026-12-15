# Handover

## State

- Current version: `0.2.0-alpha.2` (pre-release, tag `v0.2.0-alpha.2`, created by CI).
- Previous: `0.2.0-alpha.1`, `0.1.0-alpha.1`.
- Production version: none.
- Branch: `main`. Work branch `claude/epic-dirac-g2xmfu` mirrors `main`.

## Project

- Kotlin, Jetpack Compose, Room, Car App Library 1.4.0, osmdroid 6.1.20.
- APIs (free, no key): Open-Meteo weather, OpenStreetMap Nominatim search, Open-Meteo geocoding (backup), GitHub releases.
- AGP 8.7.3, Kotlin 2.1.0, KSP 2.1.0-1.0.29, Gradle 8.14.3, compileSdk 35.
- Modules:
  - `:core`: models, Room database, settings, weather, place search, backup, update check, `PlannerGraph` (manual DI).
  - `:car`: `PlannerCarAppService` and car screens (Agenda, EventDetail, PlaceWeatherList, Hourly, Places).
  - `:app`: phone, tablet, foldable UI. Declares the car service for Android Auto. Holds the APK installer.
  - `:automotive`: Android Automotive OS app. Same package id `com.gundil.planner`.

## Key files

- Event model with many places: `core/.../model/Models.kt` (`PlannerEvent.places: List<EventPlace>`).
- Database v2 and migration 1→2: `core/.../data/PlannerDatabase.kt`. Places are stored as JSON.
- Combined weather: `core/.../weather/EventWeather.kt`. One-place summary: `WeatherModels.kt`.
- Malaysia search: `core/.../weather/GeocodingClient.kt` (Nominatim, `countrycodes=my`, 1 request per second).
- Malaysian places list: `core/.../model/MalaysiaPlaces.kt`.
- Map: `app/.../ui/MalaysiaMap.kt` (osmdroid, limited to Malaysia, long-press to add).
- Self update: `core/.../update/UpdateChecker.kt` (SemVer), `app/.../update/ApkInstaller.kt`, `app/.../ui/UpdateDialog.kt`.
- Backup: `core/.../backup/BackupManager.kt`. Import merges and skips duplicates.
- Logo source: `docs/logo.svg`. Android icons: `res/drawable/ic_launcher_*.xml`, `logo_mark.xml`.

## Car install

- User report: the automotive APK does not install on their car.
- Cause: the automotive APK needs Android Automotive OS (`android.hardware.type.automotive`). Normal Android head units do not have it. Cars with Google built-in allow only Google Play installs.
- Fix: head units use the phone APK. Guide: `docs/car-install.md`.
- Phone app `minSdk` is 23, with core library desugaring for `java.time` in all modules.
- Open question: the user's car model and Android version. Ask if the phone APK also fails.

## Signing

- Self update needs the same key for every release.
- CI uses secrets `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` when set.
- Without secrets, CI uses `signing/gundil-dev.jks` (password `gundil-dev-store`). This key is in a public repo, so anyone can sign with it.
- Before a public launch: add the secrets. Users then reinstall once.

## Versioning

- Semantic versioning. The `VERSION` file holds the version. Gradle reads it.
- Every change: bump `VERSION` to a new pre-release, for example `0.2.0-alpha.2`.
- Push to `main`. CI (`.github/workflows/android.yml`, GitHub-hosted runner) creates tag `v<VERSION>` and a GitHub release with APKs.
- The session proxy blocks tag pushes and GitHub API writes. CI creates the tags.
- `versionCode` is the CI run number, so it always goes up.
- On a production request: set `VERSION` to `X.Y.Z`, conclude pre-releases into `releases.md`, push.

## Verified

- `:core:testDebugUnitTest` passes (11 tests).
- `:app:lintRelease` shows no NewApi errors at minSdk 23.
- Release APKs build for `:app` and `:automotive`, signed with the stable key.
- Not verified: run on a device, emulator or DHU (no KVM in the cloud session).

## Next steps

- Test on a phone, a tablet, the Android Auto DHU and an Automotive emulator.
- Add the signing secrets.
- Add event reminders with a weather summary.
- Add a home-screen widget.
- Car category is `POI`. Review Play policy for car apps before submission.
- OSM tile and Nominatim policies allow light use only. For many users, move to a paid tile and search provider.
