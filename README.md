# Check-in Family

[![CI](https://github.com/bhavesh24/check-in-sos-family/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/bhavesh24/check-in-sos-family/actions/workflows/ci.yml?query=branch%3Adevelop)

> **Being rebuilt.** This started as a copy of [Check-in SOS](https://github.com/bhavesh24/Check-in-SOS)
> and is becoming a family-only app. [`docs/screens.md`](docs/screens.md) describes the finished app and
> [`intent.md`](intent.md) the steps to get there. Until those are done, **the rest of this README
> describes what the apps do today**. The neighbour and hospital flows are already gone.
>
> It is called "Check-in Family" on the phone and its app ID is `uk.checkinsos.family`, so it installs
> next to the original.

Two native apps built from one design: **iOS** (SwiftUI) and **Android** (Jetpack Compose). The app
lets someone do a daily wellbeing check-in, choose the family who are told when a score is below 70,
and follow loved ones of their own.

This build covers **only the screens after sign-in**. Home has three cards: checking in, my family
and loved ones. Everything runs on **mock data**: there is no backend, no authentication and no real
notifications.

Both apps show the same copy, mock data, test IDs and behaviour. The single source of truth for the
finished app is [`docs/screens.md`](docs/screens.md). Day-to-day working notes for contributors (and Claude) are in
[`CLAUDE.md`](CLAUDE.md).

## What's in the apps

| Home card | Flow |
|---|---|
| Check in | Check-in (physical + mood) → Score. Below 70 it says whether family were told, and where to get urgent help |
| My family | Who is told about you, and removing them → Invite, which makes a code to share |
| Loved ones | Loved ones → Current status (score, last check-in, recent scores, when to be told about a missed check-in, and stopping) → Timeline. Add a loved one takes the code they shared |

Every screen has a back control. Multi-step flows show
"Step N of M". Each screen takes the colour of its flow: teal for "About me" and purple for
"Loved ones", and every theme passes WCAG AA, touch targets are at least 48 pt/dp, text
scales with the system font size, and dark mode is supported.

### What is mocked
- **Data:** an in-memory `MockDataSource` seeded with three loved ones (Margaret Wilson 76, Arthur
  Patel 38, Edith Clarke with no score yet) and a week of check-ins and alerts, and one family member
  (Priya Shah). Your own check-in gets a score, but isn't added to any history yet. Invite codes can be made
  and shared. Entering `ABCDE-12345` adds a fourth loved one, Joan Price.
- **Notifications:** none are sent. The alerts in the timelines are part of the mock data.
- **Scoring:** the mock data scores check-ins with a **placeholder** formula. The backend will do this later.
  It reproduces the prototype's examples (Good + Pleasant = 76, Ill + Anxious = 38).
- **Test mode:** fresh data, a fixed clock (2026-01-15 09:00 UTC), UTC times and the UK region. This is the
  `-ui-testing` launch argument on iOS and `AppContainer.forTesting()` on Android. Adding `-offline-first-try` or
  `offlineFirstTry = true` makes each kind of request fail once, to test "Try again", and `-small-pages` or `smallPages = true` gives timelines
  5 events at a time.

## Repository layout

```
docs/screens.md                 screen inventory, copy, test IDs, mock data, domain rules
ios/
  project.yml                   XcodeGen spec (app, unit-test and UI-test targets; local package)
  Packages/CheckInCore/         Domain + Data (Swift package) with tests
  CheckInSOS/                   Presentation: App/, DesignSystem/, Features/<Role>/<Screen>/, Previews/
  CheckInSOSTests/              ViewModel tests (Swift Testing, fake repositories)
  CheckInSOSUITests/            XCUITest robots + per-role flows + accessibility audit
android/
  domain/  data/                pure Kotlin/JVM modules with tests
  app/src/main/                 Presentation: navigation/, designsystem/, feature/<role>/<screen>/
  app/src/test/                 ViewModel tests + Robolectric screen tests
  app/src/sharedTest/           robots + end-to-end flows, run on the JVM *and* on the emulator
scripts/check_ios_coverage.py   iOS coverage gate
.github/workflows/              ci.yml
```

## Architecture

Both apps use Clean Architecture with MVVM. Dependencies point inward, and module boundaries enforce
this:

| Layer | iOS | Android | Depends on |
|---|---|---|---|
| Domain: entities, repository interfaces, use cases, `ScoreThreshold` | `CheckInCore/Domain` | `:domain` | nothing |
| Data: `MockDataSource` + repository implementations | `CheckInCore/Data` | `:data` | Domain |
| Presentation: one View + ViewModel per screen, design system, navigation | app target | `:app` | Domain (Data only in `AppContainer`) |

- **Use cases** do one action each (`SubmitCheckIn`, `GetLovedOnes`, `GetTimeline`, …).
- **ViewModels never navigate.** They report outcomes, and the router maps those to screens:
  - iOS: closures, with `AppRouter` and its `[Route]` path.
  - Android: one-off events, with a Navigation Compose `NavHost` and type-safe routes.
- **Dependency injection:** a manual composition root (`AppContainer`) wires everything by
  constructor injection. There's no DI framework.
- **Swapping in a real backend** means writing new Data-layer repositories. Domain and Presentation
  don't change.

## Running the apps

### iOS (Xcode 16 or later, built with Xcode 27; iOS 17+ simulator)
```sh
brew install xcodegen          # once
cd ios && xcodegen generate    # creates CheckInSOS.xcodeproj (git-ignored)
open CheckInSOS.xcodeproj      # run the CheckInSOS scheme on an iPhone simulator
```
To run on your own iPhone, select your personal team (a free Apple ID works) under *Signing &
Capabilities*. Apps signed this way expire after 7 days.

### Android (Android Studio with its bundled JBR, SDK 36)
```sh
cd android
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug         # onto a running emulator or connected device
```
Or open `android/` in Android Studio and run the `app` configuration. The debug APK installs on any
Android 8.0+ (API 26) phone.

## Tests and coverage gates

Every interactive element has the test ID listed in `docs/screens.md`. UI tests use **robot
(page-object)** helpers, so each flow reads like the user journey it tests.

| | iOS | Android |
|---|---|---|
| Domain + data unit tests | `swift test` (Swift Testing) | `./gradlew :domain:test :data:test` |
| ViewModel tests (fake repositories) | `CheckInSOSTests` | `app/src/test/.../viewmodel` |
| Screen tests from a fixed UI state | (covered by the UI tests) | Robolectric `ScreenContentTest` |
| End-to-end flows per role, back navigation, step progress | XCUITest (`CheckInSOSUITests`) | `sharedTest` flows on Robolectric **and** the emulator |
| Accessibility | `performAccessibilityAudit()` on every role's main screens | Accessibility Test Framework checks on every emulator action |
| Largest text size | `LargestTextTests` | Robolectric `LargestTextTest`, with real fonts (JVM only) |
| Landscape (portrait + landscape left/right supported) | `LandscapeTests`: flows and audits in landscape, rotation keeps state | Robolectric `LandscapeFlowTest` + `RotationTest` (JVM only) |

Two **80% line-coverage gates** run on each platform. Neither threshold may be lowered silently.

| Gate | iOS | Android | Current |
|---|---|---|---|
| Overall (all tests, all layers) | merged `All.xcresult` + `scripts/check_ios_coverage.py` | Kover `koverVerify` (merged `all` variant: `:domain`, `:data`, `:app` debug) | iOS 98.9% (app target only, see below), Android 97.2% |
| UI tests only, presentation layer | `UITests.xcresult` + `--scope presentation` | JaCoCo `uiCoverageVerify` (emulator) | iOS 99.3%, Android 97.4% |

The merged iOS bundle does not report the `CheckInCore` package, so the iOS overall gate measures the app
target only. Domain and Data are at 100% when measured with `swift test --enable-code-coverage`.

The exact commands are in [`CLAUDE.md`](CLAUDE.md#commands). In short:
```sh
# iOS (from ios/, after xcodegen generate): unit run, UI run, merge, then both gates
# Android (from android/)
./gradlew lint test koverVerify koverHtmlReport assembleDebug
./gradlew connectedDebugAndroidTest createDebugAndroidTestCoverageReport uiCoverageVerify   # needs an emulator
```

### Coverage exclusions
These are the only files and classes left out of the gates. The lists live in
`scripts/check_ios_coverage.py` (`EXCLUDED_FILES`, `EXCLUDED_PATH_PARTS`), `android/build.gradle.kts`
(`kover { reports { filters } }`) and `android/app/build.gradle.kts` (`uiCoverageClasses`). Keep them
in sync with this list.

| Excluded | Why |
|---|---|
| `CheckInSOSApp.swift`, `MainActivity` | App entry points: they only start the root view |
| `AppContainer` (both) | Composition root: wiring only, exercised by every UI test |
| `ios/CheckInSOS/Previews/`, `uk.checkinsos.app.previews.*`, `@Preview` functions | SwiftUI/Compose previews, never run in tests |
| Test fakes (`/Fakes/`) and test targets | Test-only code |
| `*ComposableSingletons*`, `*$inlined*` (Android) | Compose-compiler and Kotlin-generated classes with no source lines of their own |
| `/.build/`, `/checkouts/` (iOS) | SwiftPM build products and third-party checkouts |

## CI/CD (GitHub Actions)

There's no deployment: nothing is signed, uploaded or published. The pipelines only build and test.

One workflow, **`.github/workflows/ci.yml`**, runs on every pull request and on pushes to `develop`
and `main`:
- `changes` checks which files changed (`dorny/paths-filter`) and only the affected platforms' jobs run:
  `ios/**` or `scripts/check_ios_coverage.py` for iOS, `android/**` for Android, and both when
  `ci.yml` itself changes.
- `ios-unit` (macOS): `swift test`, `xcodegen generate`, then the unit tests on the newest available
  iPhone simulator. Uploads `UnitTests.xcresult`.
- `ios-ui` (macOS): the UI tests, the UI-only gate, then a merge with the unit bundle and the overall
  gate. Uploads the `.xcresult` bundles, which include screenshots of failures.
- `android-unit` (Ubuntu): `lint test koverVerify koverHtmlReport assembleDebug`. Uploads the APK and
  the test, lint and Kover reports.
- `android-ui` (Ubuntu + KVM, API 34 emulator via `reactivecircus/android-emulator-runner`):
  `connectedDebugAndroidTest createDebugAndroidTestCoverageReport uiCoverageVerify`. Uploads the
  instrumented test reports and the JaCoCo report.
- **`Unit tests`** and **`UI tests`** are the two checks the "Protect develop" and "Protect main"
  rulesets require. Each passes when its platform jobs passed or were skipped, and fails if any of them (or
  `changes`) failed or was cancelled, so docs-only PRs aren't blocked.

GitHub Actions is free for public repositories. Private repositories get a monthly minutes allowance,
and macOS minutes use it up about 10× faster. The iOS UI tests take about 15 minutes.

## Platform differences (by design)

| | iOS | Android |
|---|---|---|
| Back | Navigation-bar back button (`nav.back`), plus the edge swipe | Top-app-bar up button (`nav.back`), plus system back |
| Screen title in tests | Navigation bar title | `screen.title` tag |

## Open questions

See also the open questions in [`docs/screens.md`](docs/screens.md).

1. **Scoring formula.** The formula is a placeholder; its thresholds and weights need clinical input.

## Toolchain
- **iOS:** Swift 6 (strict concurrency), SwiftUI with Observation, iOS 17+, XcodeGen.
- **Android:** Gradle 9.4, AGP 9.0.1 (built-in Kotlin), Kotlin 2.3.20, Compose BOM 2026.06.01,
  Navigation 2.9.8, Kover 0.9.9, Robolectric 4.18.1, JaCoCo 0.8.13. minSdk 26, compile/target SDK 36.
- Versions are pinned in `android/gradle/libs.versions.toml`. Compose 1.12, Navigation 2.10 and
  Lifecycle 2.11 need compileSdk 37 and AGP 9.1, so upgrade all of these together.
