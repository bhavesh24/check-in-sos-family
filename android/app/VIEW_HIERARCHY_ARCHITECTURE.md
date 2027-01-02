# Android app — View Hierarchy Architecture

The `:app` module is the **presentation layer**. It uses Jetpack Compose with MVVM, and its ViewModels
call Domain use cases. The models and use cases are described in
[`../DATA_MODEL_ARCHITECTURE.md`](../DATA_MODEL_ARCHITECTURE.md).
Screen copy, step counts and test IDs come from [`docs/screens.md`](../../docs/screens.md); the iOS app
mirrors this structure ([`ios/CheckInSOS/VIEW_HIERARCHY_ARCHITECTURE.md`](../../ios/CheckInSOS/VIEW_HIERARCHY_ARCHITECTURE.md)).

Paths below are relative to `src/main/java/uk/checkinsos/app/`.

```
uk.checkinsos.app/
├── MainActivity, AppContainer   entry point and composition root
├── navigation/     type-safe routes and the NavHost
├── designsystem/   reusable composables and theming
├── feature/        one package per screen: XScreen + XUiState + XViewModel
│   ├── home/  aboutme/  family/
│   └── shared/     cross-flow types and FlowViewModel
└── previews/       every @Preview (excluded from coverage)
```

---

## 1. App shell

| File | Responsibility |
|---|---|
| [`MainActivity.kt`](src/main/java/uk/checkinsos/app/MainActivity.kt) | Entry point. `enableEdgeToEdge()`, then `setContent { CheckInSosRoot(AppContainer.live) }`. |
| [`AppContainer.kt`](src/main/java/uk/checkinsos/app/AppContainer.kt) | The composition root, and the **only** presentation file that touches `:data`. It wires repositories → use cases → ViewModels through `make…` factories. `AppContainer.live` is one process-wide store on the system clock and zone; `AppContainer.forTesting()` gives fresh mock data, `FixedTimeProvider(FIXED_NOW)`, UTC and the UK region. |
| [`navigation/Routes.kt`](src/main/java/uk/checkinsos/app/navigation/Routes.kt) | `@Serializable` route objects/classes, one per destination. |
| [`navigation/AppNavHost.kt`](src/main/java/uk/checkinsos/app/navigation/AppNavHost.kt) | `CheckInSosRoot` (theme + nav host) and `AppNavHost`, which maps each screen's events onto the back stack. |

```
MainActivity
└── setContent
    └── CheckInSosRoot(container)
        └── CheckInTheme
            └── AppNavHost → NavHost(startDestination = Routes.Home)
                ├── composable<Routes.Home>                 ← root, base theme
                └── themed<Route>(flow) { XScreen(…) }      ← FlowTheme(flow) around each flow screen
```

### Navigation model

- ViewModels **never** see the `NavController` or hold navigation lambdas (they outlive it). Each
  ViewModel sends one-off `Event`s; `XScreen` collects them with `EventEffect` and calls its nav callbacks
  (`onSubmitted`, `onSelect`, …), which `AppNavHost` turns into `navigate`, `navigateUp` or
  `popBackStack<Route>(inclusive = false)`.
- `popBackStack<Routes.Home>` ends a flow. Score takes the place of Check-in (`popUpTo`), so Back goes Home.
- ViewModels are scoped to their back-stack entry and built with `viewModel { container.makeX(…) }`;
  route arguments come from `entry.toRoute<T>()`.
- `Routes.forCard(card)` gives the first screen of each Home card.

### Screen pattern

```kotlin
@Composable
fun XScreen(viewModel: XViewModel, onBack: () -> Unit, onNext: (…) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EventEffect(viewModel.events) { onNext(it.…) }           // one-off navigation events
    XContent(state, onBack = onBack, onAction = viewModel::action)
}

@Composable
fun XContent(state: XUiState, onBack: () -> Unit, onAction: () -> Unit) {   // stateless
    FlowScreen(title = "…", onBack = onBack, step = …, totalSteps = …, errorMessage = state.errorMessage,
        actions = { PrimaryButton("…", "x.action", onClick = onAction) }) { content }
}
```

```kotlin
abstract class FlowViewModel<S, E>(initial: S) : ViewModel() {
    val state: StateFlow<S>     // immutable XUiState
    val events: Flow<E>         // Channel-backed one-off events
}
```

Views only render state and forward intents. Every interactive element has the `Modifier.testTag` listed
in `docs/screens.md`. Robolectric screen tests render `XContent` directly.

---

## 2. Shared layout: `FlowScreen`

[`designsystem/FlowScreen.kt`](src/main/java/uk/checkinsos/app/designsystem/FlowScreen.kt)

```
FlowScreen  (Scaffold, imePadding)
├── topBar: TopAppBar
│   ├── title         (testTag "screen.title", heading)   ← Android-only tag
│   └── navigationIcon "nav.back"                          (omitted when onBack == null, i.e. Home)
├── content: Column (verticalScroll)
│   ├── StepProgress   (multi-step flows only)
│   ├── content
│   └── ErrorBanner    (when errorMessage != null, "error.message")
└── bottomBar          (pinned actions; omitted when actions == null)
```

The same file holds `BodyText` (normal copy), `MessageText` (large body copy) and `ErrorBanner`.

---

## 3. Flows and screens

Each screen package `feature/<flow>/<screen>/` has `XScreen.kt` (`XScreen` + `XContent`), `XUiState.kt`
and `XViewModel.kt`.

### 3.1 Home

| Screen | Package | Hierarchy | Event → navigation |
|---|---|---|---|
| Home | [`feature/home`](src/main/java/uk/checkinsos/app/feature/home) | 3 × `RoleCard`, one for each `HomeCard` | `onSelect(card)` → `navigate(Routes.forCard(card))` |

### 3.2 About me (teal)

```
Home ─► Check-in ─► Score ─► (Done or Back) Home
                      └────► (Add family) My family
Home ─► My family ─► Invite
```

| Screen | Package | Hierarchy | Use case → navigation |
|---|---|---|---|
| Check-in (1/2) | [`aboutme/checkin`](src/main/java/uk/checkinsos/app/feature/aboutme/checkin) | 2 × `ChoiceGrid` of `ChoiceTile` (physical, mood); Submit | `SubmitCheckIn`, with one id per screen → `Routes.Score(score, familyNotified)` in its place |
| Score (2/2) | [`aboutme/score`](src/main/java/uk/checkinsos/app/feature/aboutme/score) | `ScoreRing` (coloured by `ScoreBand`), a `MessageText` saying who was told, urgent help; Add family, Done | Done → `popBackStack<Routes.Home>`; Add family → `Routes.Family` |
| My family | [`aboutme/myfamily`](src/main/java/uk/checkinsos/app/feature/aboutme/myfamily) | `GroupedList` of `FamilyMemberRow`; an `AlertDialog` asks before removing | `GetFamily`, `RemoveFamilyMember`; Invite family → `Routes.Invite` |
| Invite | [`aboutme/invite`](src/main/java/uk/checkinsos/app/feature/aboutme/invite) | The code (spoken one character at a time), when it expires; Share code, Make another code | `CreateInvite`; Share code → the system share sheet, opened by `AppNavHost` |

### 3.3 Loved ones (purple)

```
Home ─► LovedOnes ─┬─────────────────► Status ─► Timeline
                   └─► Add a loved one ─► Status (in its place)
```

| Screen | Package | Hierarchy | Use case → navigation |
|---|---|---|---|
| Loved ones | [`lovedones/list`](src/main/java/uk/checkinsos/app/feature/lovedones/list) | `GroupedList` of `PersonRow`, or `MessageText` when empty | `GetLovedOnes`; tap a row → `Routes.Status(id)`; Add a loved one → `Routes.AddLovedOne` |
| Add a loved one | [`lovedones/add`](src/main/java/uk/checkinsos/app/feature/lovedones/add) | The code field, with what is wrong with the code under it | `FollowLovedOne` → `Routes.Status(id)` in its place |
| Status | [`lovedones/status`](src/main/java/uk/checkinsos/app/feature/lovedones/status) | `ScoreRing` (or `ScoreNumeral` when there's no score) + last check-in label; `ScoreTrendChart`; missed check-in menu; Stop following, which asks first; Timeline button | `GetLovedOneStatus`, `SetMissedAfter`, `StopFollowing`; Timeline → `Routes.Timeline(id)`; stopped → back to Loved ones |
| Timeline | [`lovedones/timeline`](src/main/java/uk/checkinsos/app/feature/lovedones/timeline) | `TimelineRow` list (coloured by severity), opening at the newest; Show earlier; `MessageText` when empty | `GetTimeline` |

### Shared presentation types — [`feature/shared`](src/main/java/uk/checkinsos/app/feature/shared)

| Type | File | Purpose |
|---|---|---|
| `FlowSteps` | same | Step counts: check-in 2 |
| `DisplayText` | same | Shared copy: score text, "Today, 08:00" dates, initials, generic error |
| `FlowViewModel`, `EventEffect` | same | ViewModel base (state + event channel) and the composable that collects events |
| `ScoreBand` | [`ScoreBand.kt`](src/main/java/uk/checkinsos/app/feature/shared/ScoreBand.kt) | good / mild / moderate / severe |

---

## 4. Design system

[`designsystem/`](src/main/java/uk/checkinsos/app/designsystem)

| Purpose | Components |
|---|---|
| Layout | `FlowScreen`, `BodyText`, `MessageText`, `ErrorBanner` (`FlowScreen.kt`) · `GroupedList` · `TimelineRow` |
| Controls | `RoleCard` · `ChoiceTile`, `ChoiceGrid` · `PrimaryButton`, `SecondaryButton` (`Buttons.kt`) |
| Data display | `ScoreRing` · `ScoreNumeral` · `ScorePill` · `ScoreTrendChart` · `PersonRow` · `FamilyMemberRow` · `InitialsAvatar` |
| Status | `StepProgress` |
| Theming | `AppColors`, `Dimens`, `AppTheme`, `CheckInTheme`, `AppFlow`, `FlowTheme` (`Theme.kt`) |

### Theming

- `AppColors` holds the colour tokens (text, background, status colours, flow colours) in light and dark
  sets; `Dimens` holds spacing, corner radius and the minimum touch target.
- `CheckInTheme` picks light or dark `AppColors` and maps them onto a Material 3 colour scheme.
- `FlowTheme(flow)` swaps in `colors.forFlow(flow)`: teal for "About me" and purple for "Loved ones". `AppNavHost` wraps every flow destination in it via `themed<Route>(flow)`.
- Components read `AppTheme.colors` (a `CompositionLocal`). **Never use a fixed teal `primary` inside a
  component.**

---

## 5. Testing the presentation layer

Test sources live under `src/test/kotlin`, `src/sharedTest/kotlin` and (via source sets) `androidTest`.

| Suite | Location | What it checks |
|---|---|---|
| ViewModel unit tests | `src/test/.../viewmodel`, fakes in `src/test/.../fakes/FakeStore.kt` | State changes and emitted events, without any navigation |
| Screen tests (Robolectric) | `src/test/.../screen/ScreenContentTest.kt`, `designsystem/FlowThemeTest.kt` | Stateless `XContent` rendering and theming |
| UI flows | `src/sharedTest/.../flows` | Each role's flow end to end, plus navigation; compiled into both `test` (Robolectric, counts for Kover) and `androidTest` (emulator, JaCoCo, ATF checks via `enableAccessibilityChecks()`). Landscape: `src/test/.../flows/LandscapeFlowTest.kt` |
| Robots | `src/sharedTest/.../robots` | Page objects; `Robot.kt` holds the shared finders and actions |

Gate: UI tests alone must cover ≥ 80% of `feature.**`, `designsystem.**` and `navigation.**`
(`./gradlew uiCoverageVerify`; report in `build/reports/jacoco/uiCoverageReport`).

---

## 6. Adding a screen

1. Specify it in [`docs/screens.md`](../../docs/screens.md) first, and build the same screen on iOS.
2. Create `feature/<flow>/<screen>/` with `XScreen.kt` (`XScreen` + stateless `XContent`), `XUiState.kt`
   and `XViewModel.kt` extending `FlowViewModel<XUiState, Event>`.
3. Add a `@Serializable` route to `Routes`, and register it in `AppNavHost` with `themed<Route>(flow)`,
   mapping its events onto the back stack.
4. Add a `makeX` factory to `AppContainer`. It must not take navigation callbacks.
5. Build the screen from `FlowScreen` and existing components, and give every control its test tag.
6. Put its `@Preview` in [`previews/Previews.kt`](src/main/java/uk/checkinsos/app/previews/Previews.kt), then
   add ViewModel tests, a `XContent` screen test, and a robot and flow test.
