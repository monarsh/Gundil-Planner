# Gundil Planner

Calendar planner for Android with weather for each event's place and time range.

## Targets

| Target | Module | Notes |
|---|---|---|
| Phone, tablet, foldable, ChromeOS | `:app` | Jetpack Compose. Adaptive layout: bottom bar on narrow screens, navigation rail and two panes on wide screens. |
| Android Auto | `:app` | Car App Library templates (`PlannerCarAppService`). |
| Android Automotive OS | `:automotive` | Same car screens, runs in the car. |

Shared code: `:core` (data, weather, places) and `:car` (car screens).

## Features

- Month calendar with daily weather for the default place (16 days ahead).
- Events with start and end time, place, colour and notes.
- Weather for the event's time range: condition, temperature range, rain chance, rain amount, wind, hourly strip.
- Weather advice: umbrella, wind, heat, cold, snow, fog, thunderstorm.
- Live weather preview while you edit an event.
- Saved places with "next 3 hours" weather. A default place drives the calendar weather.
- Car: next 7 days agenda with weather, event detail, hourly weather, navigation, saved places.
- °C or °F.

Weather and place search: [Open-Meteo](https://open-meteo.com) (free, no API key).

## Build

Requires JDK 17+ and the Android SDK (platform 35).

```
./gradlew :core:testDebugUnitTest :app:assembleDebug :automotive:assembleDebug
```

## Test in a car

- Android Auto: install the Desktop Head Unit (DHU), enable developer mode in Android Auto, then run `desktop-head-unit`.
- Android Automotive: use an Automotive emulator image in Android Studio, then install `automotive-debug.apk`.

## Releases

CI builds every push to `main`. A new version in `VERSION` creates tag `v<VERSION>` and a GitHub release with APKs. Versions with `-` are pre-releases.
See `releases.md` and `handover.md`.
