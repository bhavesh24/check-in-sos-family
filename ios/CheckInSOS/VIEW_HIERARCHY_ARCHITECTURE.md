# CheckInSOS — View Hierarchy Architecture

The `CheckInSOS` app target is the **presentation layer**. It uses SwiftUI with MVVM, and its ViewModels
call Domain use cases. The entities and use cases are described in
[`../Packages/CheckInCore/DATA_MODEL_ARCHITECTURE.md`](../Packages/CheckInCore/DATA_MODEL_ARCHITECTURE.md).
Screen copy, step counts and test IDs come from [`docs/screens.md`](../../docs/screens.md); the Android app
mirrors this structure ([`android/app/VIEW_HIERARCHY_ARCHITECTURE.md`](../../android/app/VIEW_HIERARCHY_ARCHITECTURE.md)).

```
CheckInSOS/
├── App/            entry point, composition root, router
├── DesignSystem/   reusable components and theming
├── Features/       one folder per screen: XView + XViewModel
│   ├── Home/  AboutMe/  LovedOnes/
│   └── Shared/     cross-flow types
└── Previews/       every #Preview (excluded from coverage)
```

---

## 1. App shell

| File | Responsibility |
|---|---|
| [`App/CheckInSOSApp.swift`](App/CheckInSOSApp.swift) | `@main`. Builds the `AppContainer` from the launch arguments. With `-ui-testing` it also turns off animations. |
| [`App/AppContainer.swift`](App/AppContainer.swift) | The composition root, and the **only** presentation file that imports `Data`. It wires repositories → use cases → ViewModels through `make…` factories. `-ui-testing` gives fresh mock data, `FixedTimeProvider(fixedNow)`, UTC and the UK region. |
| [`App/AppRouter.swift`](App/AppRouter.swift) | `Route` (one case per pushed screen), `AppRouter` (owns the `[Route]` path) and `RootView` (maps routes onto screens). |

```
CheckInSOSApp
└── WindowGroup
    └── RootView(container:)
        └── NavigationStack(path: $router.path)
            ├── HomeView                                  ← root
            └── .navigationDestination(for: Route.self)
                └── screen(route).flowTheme(route.flow)   ← one screen per Route
```

### Navigation model

- ViewModels **never** see the router. They report outcomes through closures (`onSubmitted`, `onSelect`,
  `onDone`, …), and `RootView.screen(_:)` maps each one onto `push`, `replace` (Score takes the place of Check-in, so Back goes Home),
  `popToLovedOnes` or `popToRoot`.
- `Route.flow` says which `AppFlow` a screen belongs to, and so which colours it uses.

### Screen pattern

```swift
struct XView: View {
    @State var viewModel: XViewModel                 // @MainActor @Observable
    var body: some View {
        FlowScreen(step:totalSteps:errorMessage:) { content } actions: { buttons }
            .navigationTitle(…)
            .withBackButton()                         // custom back (nav.back), edge swipe kept
            .task { await viewModel.load() }          // when the screen loads data
    }
}
```

Views only render state and forward intents. Every interactive element has the
`accessibilityIdentifier` listed in `docs/screens.md`.

---

## 2. Shared layout: `FlowScreen`

[`DesignSystem/FlowScreen.swift`](DesignSystem/FlowScreen.swift)

```
FlowScreen
├── ScrollView
│   └── VStack
│       ├── StepProgress      (multi-step flows only)
│       ├── content
│       └── ErrorBanner       (when errorMessage != nil)
└── safeAreaInset(.bottom)
    └── "actionBar"           (pinned buttons; omitted when actions is EmptyView)
```

---

## 3. Flows and screens

### 3.1 Home

| Screen | Files | Hierarchy | Outcome |
|---|---|---|---|
| Home | [`HomeView`](Features/Home/HomeView.swift) · [`HomeViewModel`](Features/Home/HomeViewModel.swift) | 3 × `RoleCard`, one for each `HomeCard` | `onSelect(card)` → push `AppRouter.route(for:)` |

### 3.2 About me (teal)

```
Home ─► Check-in ─► Score ─► (Done or Back) Home
                      └────► (Add family) My family
Home ─► My family ─► Invite
```

| Screen | Files | Hierarchy | Use case → outcome |
|---|---|---|---|
| Check-in (1/2) | [`CheckInView`](Features/AboutMe/CheckIn/CheckInView.swift) · [`CheckInViewModel`](Features/AboutMe/CheckIn/CheckInViewModel.swift) | 2 × `ChoiceGrid` of `ChoiceTile` (physical, mood) | `SubmitCheckIn`, with one id per screen → `.score` in its place |
| Score (2/2) | [`ScoreView`](Features/AboutMe/Score/ScoreView.swift) · [`ScoreViewModel`](Features/AboutMe/Score/ScoreViewModel.swift) | `ScoreRing` (coloured by `ScoreBand`), a `MessageText` saying who was told, urgent help | Done → pop to root; Add family → push `.family` |
| My family | [`MyFamilyView`](Features/AboutMe/MyFamily/MyFamilyView.swift) · [`MyFamilyViewModel`](Features/AboutMe/MyFamily/MyFamilyViewModel.swift) | `GroupedList` of `FamilyMemberRow`; an alert asks before removing | `GetFamily`, `RemoveFamilyMember`; push `.invite` |
| Invite | [`InviteView`](Features/AboutMe/Invite/InviteView.swift) · [`InviteViewModel`](Features/AboutMe/Invite/InviteViewModel.swift) | The code (spoken one character at a time), when it expires, `ShareLink` | `CreateInvite` |

### 3.3 Loved ones (purple)

```
Home ─► LovedOnes ─┬─────────────────► Status ─► Timeline
                   └─► Add a loved one ─► Status (in its place)
```

| Screen | Files | Hierarchy | Use case → outcome |
|---|---|---|---|
| Loved ones | [`LovedOnesView`](Features/LovedOnes/List/LovedOnesView.swift) · [`LovedOnesViewModel`](Features/LovedOnes/List/LovedOnesViewModel.swift) | `GroupedList` of `PersonRow`, or `MessageText` when empty | `GetLovedOnes`; tap a row → push `.status(id)`; Add a loved one → push `.addLovedOne` |
| Add a loved one | [`AddLovedOneView`](Features/LovedOnes/Add/AddLovedOneView.swift) · [`AddLovedOneViewModel`](Features/LovedOnes/Add/AddLovedOneViewModel.swift) | The code field, with what is wrong with the code under it | `FollowLovedOne` → `.status(id)` in its place |
| Status | [`StatusView`](Features/LovedOnes/Status/StatusView.swift) · [`StatusViewModel`](Features/LovedOnes/Status/StatusViewModel.swift) | `ScoreRing` (or `ScoreNumeral` when there's no score) + last check-in label; `ScoreTrendChart`; missed check-in menu; Stop following, which asks first | `GetLovedOneStatus`, `SetMissedAfter`, `StopFollowing`; push `.timeline`; stopped → back to Loved ones |
| Timeline | [`TimelineView`](Features/LovedOnes/Timeline/TimelineView.swift) · [`TimelineViewModel`](Features/LovedOnes/Timeline/TimelineViewModel.swift) | `TimelineRow` list (coloured by severity), opening at the newest; Show earlier; `MessageText` when empty | `GetTimeline` |

### Shared presentation types — [`Features/Shared`](Features/Shared)

| Type | File | Purpose |
|---|---|---|
| `FlowSteps` | same | Step counts: check-in 2 |
| `DisplayText` | same | Shared copy: score text, "Today, 08:00" dates, initials, generic error |
| `ScoreBand` | [`ScoreBand.swift`](Features/Shared/ScoreBand.swift) | good / mild / moderate / severe |

---

## 4. Design system

[`DesignSystem/`](DesignSystem)

| Purpose | Components |
|---|---|
| Layout | [`FlowScreen`, `BodyText`, `MessageText`](DesignSystem/FlowScreen.swift) · [`GroupedList`](DesignSystem/GroupedList.swift) · [`TimelineRow`, `AdaptiveStack`](DesignSystem/TimelineRow.swift) · [`StaysInPlace`](DesignSystem/StaysInPlace.swift) |
| Controls | [`RoleCard`](DesignSystem/RoleCard.swift) · [`ChoiceTile`, `ChoiceGrid`](DesignSystem/ChoiceTile.swift) · [`.primary` / `.secondary` button styles](DesignSystem/Buttons.swift) · [`withBackButton()`](DesignSystem/BackNavigation.swift) |
| Data display | [`ScoreRing`](DesignSystem/ScoreRing.swift) · [`ScoreNumeral`](DesignSystem/ScoreNumeral.swift) · [`ScorePill`](DesignSystem/ScorePill.swift) · [`ScoreTrendChart`](DesignSystem/ScoreTrendChart.swift) · [`PersonRow`](DesignSystem/PersonRow.swift) · [`FamilyMemberRow`](DesignSystem/FamilyMemberRow.swift) · [`InitialsAvatar`](DesignSystem/InitialsAvatar.swift) |
| Status | [`StepProgress`](DesignSystem/StepProgress.swift) · [`ErrorBanner`](DesignSystem/ErrorBanner.swift) |
| Theming | [`Theme`, `AppFlow`, `FlowTheme`, `HexPair`](DesignSystem/Theme.swift) |

### Theming

- `Theme` holds the static tokens: text colours, spacing, corner radius, minimum touch target and status colours.
- `FlowTheme.forFlow(_:)` gives each flow's `primary`, `onPrimary` and `surfaceTint` as light/dark `HexPair`s:
  teal for "About me" and purple for "Loved ones".
- `RootView` applies `.flowTheme(route.flow)` to every destination. Components read
  `@Environment(\.flowTheme)`. **Never use a fixed teal `primary` inside a component.**

---

## 5. Testing the presentation layer

| Suite | Location | What it checks |
|---|---|---|
| ViewModel unit tests | [`../CheckInSOSTests`](../CheckInSOSTests), with fakes in [`Fakes/FakeStore.swift`](../CheckInSOSTests/Fakes/FakeStore.swift) | State changes and outcome closures, without any navigation |
| UI flows | [`../CheckInSOSUITests/Flows`](../CheckInSOSUITests/Flows) | Each role's flow end to end, plus navigation, landscape and accessibility audits |
| Robots | [`../CheckInSOSUITests/Robots`](../CheckInSOSUITests/Robots) | Page objects; [`Robot.swift`](../CheckInSOSUITests/Robots/Robot.swift) handles the XCUITest quirks (`tapAboveBar`, `audit()`) |

Gate: UI tests alone must cover ≥ 80% of `Features/`, `DesignSystem/` and `App/AppRouter.swift`
(`scripts/check_ios_coverage.py --scope presentation`).

---

## 6. Adding a screen

1. Specify it in [`docs/screens.md`](../../docs/screens.md) first, and build the same screen on Android.
2. Create `Features/<Flow>/<Screen>/<Screen>View.swift` and `<Screen>ViewModel.swift`.
3. Add a `Route` case, give it a `flow`, and map it in `RootView.screen(_:)`.
4. Add a `make<Screen>` factory to `AppContainer` that takes outcome closures. It must not take the router.
5. Build the screen from `FlowScreen` and existing components, and give every control its test ID.
6. Put its `#Preview` in [`Previews/Previews.swift`](Previews/Previews.swift), then add ViewModel tests
   and a robot and flow test.
