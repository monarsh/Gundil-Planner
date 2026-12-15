<p align="center"><img src="docs/logo.png" width="160" alt="Gundil Planner logo"></p>

# Gundil Planner

Calendar planner for Android, focused on Malaysia. Each event can have many places. The app shows the weather for every place over the event's time range.

## Targets

| Target | Module | Notes |
|---|---|---|
| Phone, tablet, foldable, ChromeOS | `:app` | Jetpack Compose. Adaptive layout: bottom bar on narrow screens, navigation rail and two panes on wide screens. |
| Android Auto | `:app` | Car App Library templates (`PlannerCarAppService`). |
| Android Automotive OS | `:automotive` | Same car screens, runs in the car. |

Shared code: `:core` (data, weather, places, backup, update check) and `:car` (car screens).

## Features

- Malaysia focus:
  - OpenStreetMap map limited to Malaysia (Peninsular, Sabah, Sarawak).
  - Place search with current OpenStreetMap data, limited to Malaysia (malls, parks, stations, streets).
  - 40 built-in Malaysian places (all state capitals and popular destinations). They work offline.
  - Long-press the map to add a place.
- Many places per event. Pick saved places, search results or map points.
- Weather for each place over the event's time range, plus a combined view: worst condition, full temperature range, highest rain chance, worst place.
- Weather advice per place: umbrella, thunderstorm, heat ("feels like"), wind, fog, cold.
- Month calendar with daily weather for the default place (16 days ahead).
- Car: next 7 days with weather, event detail, weather by place, hourly weather, navigation to any place.
- Self update from GitHub releases (stable or pre-release channel).
- Export and import of settings, saved places and events (JSON file).
- °C or °F.

Data: [Open-Meteo](https://open-meteo.com) weather (CC BY 4.0), [OpenStreetMap](https://www.openstreetmap.org/copyright) maps and places (ODbL).

## Build

Requires JDK 17+ and the Android SDK (platform 35).

```
./gradlew :core:testDebugUnitTest :app:assembleDebug :automotive:assembleDebug
```

## Install in a car

See [docs/car-install.md](docs/car-install.md). Most Android head units need the **phone APK**, not the automotive APK.

## Test in a car

- Android Auto: install the Desktop Head Unit (DHU), enable developer mode in Android Auto, then run `desktop-head-unit`.
- Android Automotive: use an Automotive emulator image in Android Studio, then install the automotive APK.

## Releases

CI builds every push to `main`. A new version in `VERSION` creates tag `v<VERSION>` and a GitHub release with APKs. Versions with `-` are pre-releases.
See `releases.md` and `handover.md`.
