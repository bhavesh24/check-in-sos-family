# CheckInCore — Data Model Architecture

`CheckInCore` is the local Swift package holding the **Domain** and **Data** layers of the iOS app.
The presentation layer (`CheckInSOS` app target) is described in
[`../../CheckInSOS/VIEW_HIERARCHY_ARCHITECTURE.md`](../../CheckInSOS/VIEW_HIERARCHY_ARCHITECTURE.md).
Copy, flows, mock data and domain rules are specified in [`docs/screens.md`](../../../docs/screens.md);
the Android `domain` and `data` modules mirror everything here
([`android/DATA_MODEL_ARCHITECTURE.md`](../../../android/DATA_MODEL_ARCHITECTURE.md)).

```
┌──────────────────────────┐
│ CheckInSOS (Presentation)│  imports Domain; Data only in AppContainer
└────────────┬─────────────┘
             ▼
┌──────────────────────────┐      ┌──────────────────────────┐
│ Domain                   │ ◄─── │ Data                     │
│ entities, services,      │      │ MockDataSource (actor),  │
│ repository protocols,    │      │ MockFixtures,            │
│ use cases                │      │ …RepositoryImpl          │
└──────────────────────────┘      └──────────────────────────┘
```

| Target | Depends on | Rule |
|---|---|---|
| `Domain` | Foundation only | No UI frameworks, no Data imports |
| `Data` | `Domain` | Implements Domain's repository protocols |
| `DomainTests`, `DataTests` | the target under test | Swift Testing; fakes in [`Tests/DomainTests/Fakes.swift`](Tests/DomainTests/Fakes.swift) |

Defined in [`Package.swift`](Package.swift) (Swift tools 6.0, strict concurrency; iOS 17 / macOS 14).

---

## 1. Entities

All entities are `Sendable` value types in [`Sources/Domain/Entities`](Sources/Domain/Entities).

### People — [`LovedOne.swift`](Sources/Domain/Entities/LovedOne.swift)

| Type | Fields | Notes |
|---|---|---|
| `LovedOne` | `id`, `name`, `lastCheckIn: ScoreRecord?`, `missedAfterHours` | Someone the user follows. `nil` = never checked in. The user is alerted after that many hours without a check-in. |
| `LovedOneStatus` | `lovedOne`, `recentScores` | What Current status shows. Scores are the last few, oldest first. |

### Family — [`Family.swift`](Sources/Domain/Entities/Family.swift)

| Type | Fields | Notes |
|---|---|---|
| `FamilyMember` | `id`, `name`, `since` | Someone who is told about the user. `id` is the link between them. |
| `Invite` | `code`, `expiresAt` | A single-use code that lets one family member follow the user. |

### Check-in — [`CheckIn.swift`](Sources/Domain/Entities/CheckIn.swift)

| Type | Values |
|---|---|
| `PhysicalWellbeing` | `fine`, `good`, `ill`, `verySick` |
| `Mood` | `happy`, `pleasant`, `anxious`, `depressed` |
| `CheckInAnswers` | `physical` + `mood` |
| `CheckInResult` | `score`, `familyNotified`: what the server decided |

### History — [`ScoreRecord.swift`](Sources/Domain/Entities/ScoreRecord.swift), [`TimelineEvent.swift`](Sources/Domain/Entities/TimelineEvent.swift)

- `ScoreRecord(score, date)` — one past check-in, used for the family trend chart.
- `TimelineEvent(id, date, kind)` — a check-in, or an alert the user got.
- `TimelinePage(events, before)` — some of a timeline. `before` asks for the events before these; without it there are none.
- `TimelineEventKind` owns its display copy (`title`) and `severity` (`critical` / `ok`):

| Kind | Title | Severity |
|---|---|---|
| `score(n)` | "Score n" | ok if n ≥ 70, else critical |
| `lowScoreAlert` | "You were alerted: low score" | critical |
| `missedCheckInAlert` | "You were alerted: missed check-in" | critical |

### Errors — [`DomainError.swift`](Sources/Domain/Entities/DomainError.swift)

- `DomainError`: `notFound(id)`, `offline` for no connection or no answer in time, and for codes `inviteNotFound`, `ownInvite` and `tooManyTries`.

### Relationships

```
LovedOne 1 ── * ScoreRecord     (recentScores)
LovedOne 1 ── * TimelineEvent   (fetched by personId)
```

---

## 2. Domain services

Stateless rules in [`Sources/Domain/Services`](Sources/Domain/Services).

| Service | Rule |
|---|---|
| [`ScoreThreshold`](Sources/Domain/Services/ScoreThreshold.swift) | `isGood` = score ≥ 70. Only chooses colours and copy: the server works out scores and alerts. |
| [`TimeProvider`](Sources/Domain/Services/TimeProvider.swift) | Injectable clock: `SystemTimeProvider` (live) and `FixedTimeProvider` (tests). Not named `Clock` to avoid clashing with Swift's protocol. |

---

## 3. Repositories

Protocols in [`Sources/Domain/Repositories/Repositories.swift`](Sources/Domain/Repositories/Repositories.swift);
every method is `async throws`.

| Protocol | Operations |
|---|---|
| `LovedOneRepository` | `lovedOnes()`, `status(personId:)`, `timeline(personId:before:)`, `follow(code:)`, `setMissedAfter(personId:hours:)`, `stopFollowing(personId:)` |
| `CheckInRepository` | `submit(answers, id:)` |
| `FamilyRepository` | `family()`, `remove(linkId:)`, `createInvite()` |

---

## 4. Use cases

One action each, invoked with `callAsFunction`, in [`Sources/Domain/UseCases`](Sources/Domain/UseCases).

In [`CheckInUseCases.swift`](Sources/Domain/UseCases/CheckInUseCases.swift), [`FamilyUseCases.swift`](Sources/Domain/UseCases/FamilyUseCases.swift) and [`LovedOneUseCases.swift`](Sources/Domain/UseCases/LovedOneUseCases.swift):

| Use case | Behaviour |
|---|---|
| `SubmitCheckIn` | Sends the two answers; returns the score and whether family were alerted. The same `id` gives the first result again |
| `GetFamily` | Who is told if the user may need help, longest-standing first |
| `RemoveFamilyMember` | Stops sharing with someone. Already removed counts as removed |
| `CreateInvite` | Makes a new code. Earlier ones still work |
| `GetLovedOnes` | Everyone the user follows |
| `GetLovedOneStatus` | One loved one with their recent scores |
| `FollowLovedOne` | Starts following whoever made the code; returns their id |
| `SetMissedAfter` | Changes how long without a check-in before the user is alerted |
| `StopFollowing` | Stops following someone. Already stopped counts as stopped |
| `GetTimeline` | One page of events, the newest unless `before` is given. Oldest first. Events at the same time keep their order, so a check-in comes before its alert |

---

## 5. Data layer

In [`Sources/Data`](Sources/Data).

| File | Role |
|---|---|
| [`MockDataSource.swift`](Sources/Data/MockDataSource.swift) | An `actor` that stands in for the server, built from `MockFixtures`. Every score below 70 gets an alert at the same time. Throws `DomainError.notFound` for unknown IDs. Alerts are only reported while there is family. A check-in's result is kept by its id, but it isn't added to any history yet. `offlineFirstTry` makes each kind of request fail once and `timelinePageSize` (50) sets how many events come at a time, for UI tests. Codes work once, and capitals, spaces and dashes don't matter. |
| [`ScoreCalculator.swift`](Sources/Data/ScoreCalculator.swift) | **Placeholder formula**, used only by the mock data. Physical points (fine 50, good 38, ill 20, very sick 5) + mood points (happy 50, pleasant 38, anxious 18, depressed 5). Good+Pleasant = 76, Ill+Anxious = 38. |
| [`Repositories.swift`](Sources/Data/Repositories.swift) | `LovedOneRepositoryImpl`, `CheckInRepositoryImpl`, `FamilyRepositoryImpl`: thin structs that pass calls on to the data source. |
| [`MockFixtures.swift`](Sources/Data/MockFixtures.swift) | Seed data shared with Android and `docs/screens.md`. |

### Seed data

| ID | Name | Scores (6 days ago → today) | Time |
|---|---|---|---|
| `p-1` | Margaret Wilson | 72, 70, 74, 68, 73, 78, 76 | 08:00 |
| `p-2` | Arthur Patel | 74, 71, 66, 60, 52, 45, 38 | 06:00 |
| `p-3` | Edith Clarke | none; missed check-in alert today at 03:00 | — |

- Family: `l-1` Priya Shah, since 1 Jan 2026. Invite codes: `7KQ2M-X9D4R`, then `3FHT8-W6PZN`, each lasting a week.
- Joan Price (`p-4`) has never checked in. Entering her code `ABCDE-12345` follows her.
- `fixedNow` = 2026-01-15T09:00:00Z. `MockDataSource(now:)` places all seed times relative to `now`.

---

## 6. Extending the model

1. Change the spec in [`docs/screens.md`](../../../docs/screens.md) first, then make the same change in the
   Android `domain`/`data` modules.
2. New behaviour gets **one new use case**. Don't add methods to an existing one.
3. Keep entities `Sendable` value types, and keep Foundation as the only import in Domain.
4. Add tests to `DomainTests` / `DataTests`. The overall coverage gate is 80%.
