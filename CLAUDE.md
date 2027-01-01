# Check-in Family — working notes for Claude

Two native apps built from one design: an iOS app (SwiftUI) and an Android app (Jetpack Compose).
It started as a copy of Check-in SOS (four roles) and is becoming a family-only app, one step of `intent.md` at a time. The original repo is frozen: never push to `upstream`.
Until the steps are done, the code and the notes below still describe parts of the four-role version. Each step updates the notes it makes out of date.
This build covers only the non-login screens. There is no backend, auth or real notifications; everything runs on mock data.
This file holds what you need day to day.

## Sources of truth
- **`intent.md`** holds the plan: the order of the steps, the target architecture and the testing approach.
- **`docs/screens.md`** holds every screen's copy, flow, step counts, test IDs, design tokens, mock data and domain rules.
  - If behaviour must change, edit `docs/screens.md` first, then update **both** apps the same way.
  - It describes the finished app. For screens not rebuilt yet, the original spec is `git show 8783a94:docs/screens.md`.
- **Identity:** the app ID is `uk.checkinsos.family` and the name on the phone is "Check-in Family". The code keeps its original names on purpose: the Kotlin package and Android namespace `uk.checkinsos.app`, and the iOS target `CheckInSOS`.
- Both apps must show identical copy, mock data, test IDs and domain behaviour, and each side's tests mirror the other's.

## Architecture: Clean Architecture + MVVM (same layout in both apps)
| Layer | iOS | Android | May depend on |
|---|---|---|---|
| Domain | `ios/Packages/CheckInCore/Sources/Domain` | `android/domain` (pure Kotlin/JVM) | nothing (Foundation / `java.time` only) |
| Data | `ios/Packages/CheckInCore/Sources/Data` | `android/data` | Domain |
| Presentation | `ios/CheckInSOS` app target | `android/app` | Domain; Data **only** in `AppContainer` |

Rules:
- Domain never imports UI frameworks or the Data layer. Repositories are protocols/interfaces in Domain, and Data implements them.
- **Use cases do one action each** (`SubmitCheckIn`, `GetFamily`, `RemoveFamilyMember`, `CreateInvite`, `GetLovedOnes`, `GetLovedOneStatus`, `FollowLovedOne`, `SetMissedAfter`, `StopFollowing`, `GetTimeline`).
  - Swift calls them with `callAsFunction`; Kotlin uses `operator fun invoke`.
  - Repositories and use cases are `async throws` on iOS and `suspend` on Android.
- **Domain services:**
  - `ScoreThreshold`: 70 and above is good. It only chooses colours and copy; the server works out scores and alerts.
  - `TimeProvider`: an injectable clock. On iOS it isn't called `Clock`, which would clash with Swift's protocol.
- **Errors:** `DomainError` (Swift) and `DomainException` (Kotlin), each with `notFound`, `offline`/`Offline` and three for codes. `DisplayText.error` turns them into copy; `DisplayText.codeError` does it for the code field.
  - Current status and Timeline report `notFound` as "unlinked", and the router goes back to Loved ones.
- **Loading:** `isLoading` is true only while there is nothing to show yet, or after "Try again"; other reloads are quiet. `FlowScreen` draws `loading`, `error.message` and, when given `onRetry`, `error.retry`. Pass `onRetry` only when loading failed: after a failed action, its own button is the way to try again. Every failure scrolls its error into view: ViewModels count failures in `errorCount` (so the same message twice still scrolls) and pass it to `FlowScreen`; errors drawn in a screen's own content also need `scrolledToOnError`.
- **Data:** `MockDataSource` is an in-memory store (a Swift `actor`; a Kotlin class) that stands in for the server, seeded from `MockFixtures`.
  - `ScoreCalculator` lives here: a **placeholder** formula (Good+Pleasant = 76, Ill+Anxious = 38).
  - `MockFixtures.fixedNow` / `FIXED_NOW` = 2026-01-15T09:00:00Z.
  - The people the user follows are `p-1` to `p-3`. Entering `ABCDE-12345` adds `p-4` Joan Price.
  - The family who are told about the user starts as `l-1` Priya Shah. Without family, a low score alerts nobody.
- **Checking in:** each Check-in screen makes one id and reuses it when sending fails. The server (and the mock) answers a repeated id with the first result, so family are never alerted twice.
- **Presentation:**
  - One View + ViewModel per screen.
  - On iOS, ViewModels are `@MainActor @Observable` and Views hold them in `@State var viewModel`.
  - On Android, ViewModels are `androidx.lifecycle.ViewModel` subclasses exposing `StateFlow<UiState>`, collected with `collectAsStateWithLifecycle()`.
  - Views only render state and forward intents.
  - ViewModels never touch navigation. They report outcomes through closures (`onSubmitted`, `onSelect`, …), and the router maps those onto the path.
    - iOS: `AppRouter` (`[Route]` path) + `RootView` in `App/AppRouter.swift`; `AppContainer.make…` factories build every ViewModel. Answers can arrive after the user has left, so `replace(_:with:)` and `popToLovedOnes(from:)` name the screen they came from and do nothing if it is closed.
  - Shared presentation types live in `Features/Shared` (`FlowSteps`, `DisplayText`, `ScoreBand`).
  - iOS: `#Preview`s go only in `CheckInSOS/Previews/` (excluded from coverage). Back is a custom toolbar button (`withBackButton()`, ID `nav.back`), and the edge-swipe gesture is kept.
  - Android:
    - Navigation Compose with type-safe `@Serializable` routes (`navigation/Routes.kt`).
    - `AppNavHost` maps events to the back stack. ViewModels extend `FlowViewModel<UiState, Event>` (a `StateFlow` plus a one-off event `Channel`), are built with `viewModel { container.makeX() }` and never hold navigation lambdas.
    - Screens load with `LoadOnAppear`, which skips rotation: reloading then would clear error messages.
    - Each screen is `XScreen(viewModel, nav callbacks)`, which collects state and events, plus a stateless `XContent(state, intents)` that the Robolectric screen tests render directly.
    - `@Preview`s go only in `uk.checkinsos.app.previews` (excluded). The top-app-bar title has the Android-only tag `screen.title`.
- **DI:** a manual composition root (`AppContainer`) wires everything through constructor injection; there's no DI framework.
  - Test mode uses fresh mock data, `FixedTimeProvider(fixedNow)`, UTC and the UK region. On iOS that's the `-ui-testing` launch argument; on Android it's a test `AppContainer`.
  - Adding `-offline-first-try` (iOS) or `forTesting(offlineFirstTry = true)` (Android) makes each kind of request fail once, then work.
  - Adding `-small-pages` (iOS) or `forTesting(smallPages = true)` (Android) gives timelines 5 events at a time instead of 50.
- **UI conventions:** every interactive element gets the test ID listed in `docs/screens.md`, via `accessibilityIdentifier` on iOS and `Modifier.testTag` on Android.
  - UI tests use robot (page-object) helpers.
  - Flow themes: each screen belongs to an `AppFlow`, "About me" (teal) or "Loved ones" (purple), and takes its colours (`docs/screens.md`, "Flow themes"). iOS applies `.flowTheme(route.flow)` in `RootView` and components read `@Environment(\.flowTheme)`; Android wraps each destination in `FlowTheme(flow)` (`themed<Route>(flow)` in `AppNavHost`) and components read `AppTheme.colors`. Never use a static teal `primary` in a component.
  - The app must **never** dial an emergency number; it only mentions them in text.
  - iOS XCUITest gotchas, all handled in `CheckInSOSUITests/Robots/Robot.swift`:
    - Choices hidden under the pinned action bar must be scrolled clear first (`tapAboveBar`).
    - The audit fails contrast for content scrolled under the glass navigation bar, so `audit()` scrolls to the top first.
    - Landscape (`LandscapeTests`): the short height cuts choices in half under the opaque pinned bar, and the audit flags that as contrast; `audit(ignoringCutByBar: true)` ignores only elements crossing the top edge of `actionBar` (the bar container), so the bar's own buttons are still audited. Where an element would otherwise never be audited whole, use `auditTopAndEnd()`.
    - Text in rows must wrap (`fixedSize(horizontal: false, vertical: true)`, vertical-axis `TextField`), or the audit reports "Text clipped".

## Commands
Android (use Android Studio's JBR; CI uses Temurin 17):
```sh
# Set JAVA_HOME to a JDK 17+ (Android Studio's bundled JBR works)
cd android && ./gradlew test koverVerify koverHtmlReport
./gradlew lint assembleDebug
# Emulator (local AVD Pixel_6, API 36; CI uses API 34): end-to-end flows with ATF checks + UI-only gate
$ANDROID_HOME/emulator/emulator -avd Pixel_6 -no-window -no-audio &   # wait for sys.boot_completed
./gradlew connectedDebugAndroidTest createDebugAndroidTestCoverageReport uiCoverageVerify
```
iOS:
```sh
cd ios/Packages/CheckInCore && swift test                      # fast local loop
xcodebuild test -scheme CheckInCore-Package -destination 'platform=macOS' \
  -enableCodeCoverage YES -resultBundlePath ../../build/CoreTests.xcresult
cd ../../.. && python3 scripts/check_ios_coverage.py ios/build/CoreTests.xcresult 80
# App (scheme CheckInSOS also runs the CheckInCore package tests). Local simulator: iPhone 17, iOS 27.3.
cd ios && xcodegen generate   # from ios/project.yml: app, unit-test and UI-test targets + local package
D='platform=iOS Simulator,name=iPhone 17,OS=27.3'
xcodebuild test -project CheckInSOS.xcodeproj -scheme CheckInSOS -destination "$D" -derivedDataPath build/DerivedData \
  -skip-testing:CheckInSOSUITests -enableCodeCoverage YES -resultBundlePath build/UnitTests.xcresult CODE_SIGNING_ALLOWED=NO
xcodebuild test -project CheckInSOS.xcodeproj -scheme CheckInSOS -destination "$D" -derivedDataPath build/DerivedData \
  -only-testing:CheckInSOSUITests -enableCodeCoverage YES -resultBundlePath build/UITests.xcresult CODE_SIGNING_ALLOWED=NO
xcrun xcresulttool merge build/UnitTests.xcresult build/UITests.xcresult --output-path build/All.xcresult
cd .. && python3 scripts/check_ios_coverage.py ios/build/UITests.xcresult 80 --scope presentation
python3 scripts/check_ios_coverage.py ios/build/All.xcresult 80
```

## Git and pull requests

- Branch from `develop` as `feature/<name>` or `fix/<name>`, and open PRs against `develop`; `main` takes changes from `develop` by PR. A PreToolUse hook (`.claude/hooks/block-protected-branch.sh`) blocks commits and pushes on `develop`/`main`, checking the folder each command runs in (`cd` and `git -C` are followed). On GitHub, the rulesets "Protect develop" and "Protect main" also require a PR with passing `Unit tests` and `UI tests` checks, and block force pushes and deletion. `develop` takes squash or rebase merges (linear history); `main` takes merge commits only, so `develop` → `main` PRs keep both branches' history joined.
- Commit subjects: imperative, sentence case, no trailing period, ≤72 chars (e.g. "Add stubbed UI tests and CI").
- Before opening a PR: build with no Swift or Kotlin warnings and a clean Android lint, run the unit and UI test suites of each platform the change touches, and run those platforms' coverage gates: `scripts/check_ios_coverage.py` on each iOS result bundle, and `koverVerify` plus `uiCoverageVerify` on Android (see Commands).
- One logical change per PR.

## Stop hook (unit tests)
- `.claude/hooks/run-tests-on-stop.py` runs when Claude ends a turn. If files under `ios/` or `android/` (other than `*.md`) changed, it runs that platform's unit tests: `swift test` plus the app's unit tests on a simulator, or `./gradlew test`. UI tests and coverage gates are not included.
- A failure blocks the turn, up to 3 times per prompt; after that the turn ends with a warning. Fix the source. Change a test only when `docs/screens.md` or the user's request changes the behaviour it checks.
- A missing toolchain only warns. Android needs a JDK 17+: set `JAVA_HOME` under `env` in `.claude/settings.local.json` (git-ignored).
- Logs are in `<git-dir>/claude-stop-tests/`.

## Tests first (TDD)
From step 3 of `intent.md` on:
- If behaviour changes, update `docs/screens.md` first.
- Write the tests on both platforms before the code, run them, and check they fail for the right reason.
- Write just enough code to make them pass, then tidy up with the tests still passing.
- For domain rules, use cases and ViewModels, write unit tests first. For UI, write one test per user journey.
- For bugs, write a test that reproduces the bug before fixing it.
- Finish each failing-then-passing cycle within one turn, so the stop hook only sees passing tests.
- In each step's PR, list which tests were written first and how they failed.

## Coverage gates (never lower 80% silently)
- CI enforces both gates in `.github/workflows/ci.yml`. A `changes` job picks the platforms a change touches; `ios-unit`/`android-unit` (lint, tests, overall gate) feed the required `Unit tests` check, and `ios-ui`/`android-ui` (UI flows, UI-only gate; `ios-ui` also merges bundles for the iOS overall gate) feed `UI tests`. Skipped platforms count as passing.
- **Overall, ≥80% line coverage, all layers.**
  - Android: Kover is aggregated in the **root** project (`android/build.gradle.kts`, `kover(project(":domain"|":data"|":app"))`).
    - Kover's total variant skips Android build variants. Every module therefore adds a custom `all` variant (`jvm` for domain/data, `debug` for app), and the root `koverVerify` / `koverHtmlReport` depend on `koverVerifyAll` / `koverHtmlReportAll`.
  - iOS: `scripts/check_ios_coverage.py` reads the merged xcresult.
- **UI tests only, ≥80% of the presentation layer.**
  - iOS: `--scope presentation`, covering `Features/`, `DesignSystem/` and `App/AppRouter.swift`.
  - Android: JaCoCo `uiCoverageVerify` over `feature.**`, `designsystem.**` and `navigation.**` (`app/build.gradle.kts`; report in `app/build/reports/jacoco/uiCoverageReport`).
    - Robots and flows live in `app/src/sharedTest` and are compiled into both `test` (Robolectric, which counts for Kover) and `androidTest` (emulator, JaCoCo and ATF).
- **Exclusions** (keep these lists in sync: `EXCLUDED_FILES` and `EXCLUDED_PATH_PARTS` in the script, `kover { reports { filters } }` in `android/build.gradle.kts`, and `uiCoverageClasses` in `android/app/build.gradle.kts`):
  - The app entry point (`CheckInSOSApp`, `MainActivity`).
  - Compiler-generated classes (Android): `*ComposableSingletons*`, plus `*$inlined*` in the UI-only gate.
  - `AppContainer`.
  - `#Preview` / `@Preview` (plus the `Previews/` folder on iOS and the `uk.checkinsos.app.previews` package on Android).
  - Test fakes.
  - Every addition must be documented in the README ("Coverage exclusions" table).
- Current coverage figures live in the README's gate table; update them there after a change that moves them.

## Toolchain (pinned)
- Gradle 9.4.0 (wrapper), AGP 9.0.1 (built-in Kotlin plus the `kotlin-compose` plugin), Kotlin 2.3.20, Kover 0.9.9, coroutines 1.10.2, JUnit 4 + kotlin-test. Versions live in `android/gradle/libs.versions.toml`.
- Android app: compileSdk/targetSdk 36 and minSdk 26.
  - Libraries: Compose BOM 2026.06.01 (Compose 1.11.4), Navigation 2.9.8, Lifecycle 2.10.0, Robolectric 4.18.1 and JaCoCo 0.8.13.
  - Compose 1.12, Navigation 2.10 and Lifecycle 2.11 need compileSdk 37 plus AGP 9.1, so bump all of these together.
  - Kover 0.9.5+ is required for AGP 9 build variants.
- Swift tools 6.0 (strict concurrency) with Swift Testing. The package targets iOS 17 and macOS 14; macOS is only there for fast `swift test` runs.
