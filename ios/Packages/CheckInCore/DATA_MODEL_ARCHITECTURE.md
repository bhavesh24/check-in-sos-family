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

### People — [`People.swift`](Sources/Domain/Entities/People.swift)

| Type | Fields | Notes |
|---|---|---|
| `OlderAdult` | `id`, `name`, `latestScore: Int?`, `lastCheckIn: Date?` | The person who checks in daily. `nil` score/date = never checked in. |

### Roles — [`Role.swift`](Sources/Domain/Entities/Role.swift)

`Role`: `olderAdult`, `family` — the two Home cards.

### Check-in — [`Assessment.swift`](Sources/Domain/Entities/Assessment.swift)

| Type | Values |
|---|---|
| `PhysicalWellbeing` | `fine`, `good`, `ill`, `verySick` |
| `Mood` | `happy`, `pleasant`, `anxious`, `depressed` |
| `Assessment` | `physical` + `mood` (input) |
| `AssessmentResult` | `score`, `familyNotified` (output of `SubmitAssessment`) |

### History — [`ScoreRecord.swift`](Sources/Domain/Entities/ScoreRecord.swift), [`TimelineEvent.swift`](Sources/Domain/Entities/TimelineEvent.swift)

- `ScoreRecord(score, date)` — one past check-in, used for the family trend chart.
- `TimelineEvent(id, olderAdultId, date, kind)` — the per-person audit trail.
- `TimelineEventKind` owns its display copy (`title`) and `severity` (`critical` / `ok`):

| Kind | Title | Severity |
|---|---|---|
| `score(n)` | "Score n" | ok if n ≥ 70, else critical |
| `lowScoreAlert` | "You were alerted: low score" | critical |
| `missedCheckInAlert` | "You were alerted: missed check-in" | critical |

### Errors — [`DomainError.swift`](Sources/Domain/Entities/DomainError.swift)

- `DomainError`: `notFound(id)`.

### Relationships

```
OlderAdult 1 ── * ScoreRecord     (score history)
OlderAdult 1 ── * TimelineEvent   (by olderAdultId)
```

---

## 2. Domain services

Stateless rules in [`Sources/Domain/Services`](Sources/Domain/Services).

| Service | Rule |
|---|---|
| [`ScoreCalculator`](Sources/Domain/Services/ScoreCalculator.swift) | **Placeholder formula.** Physical points (fine 50, good 38, ill 20, verySick 5) + mood points (happy 50, pleasant 38, anxious 18, depressed 5). Good+Pleasant = 76, Ill+Anxious = 38. `isGood` = score ≥ 70. |
| [`TimeProvider`](Sources/Domain/Services/TimeProvider.swift) | Injectable clock: `SystemTimeProvider` (live) and `FixedTimeProvider` (tests). Not named `Clock` to avoid clashing with Swift's protocol. |

---

## 3. Repositories

Protocols in [`Sources/Domain/Repositories/Repositories.swift`](Sources/Domain/Repositories/Repositories.swift);
every method is `async throws`.

| Protocol | Operations |
|---|---|
| `OlderAdultRepository` | `lovedOnes()`, `olderAdult(id:)`, `recordScore(…)`, `scoreHistory(…)` |
| `TimelineRepository` | `events(olderAdultId:)`, `append(…)` |

---

## 4. Use cases

One action each, invoked with `callAsFunction`, in [`Sources/Domain/UseCases`](Sources/Domain/UseCases).

### Older adult — [`OlderAdultUseCases.swift`](Sources/Domain/UseCases/OlderAdultUseCases.swift)

**`SubmitAssessment`**
1. Score the assessment with `ScoreCalculator`.
2. `recordScore` and append a `score(n)` timeline event.
3. If the score is below 70, append `lowScoreAlert`.
4. Return `AssessmentResult(score, familyNotified)`.

### Family — [`FamilyUseCases.swift`](Sources/Domain/UseCases/FamilyUseCases.swift)

| Use case | Behaviour |
|---|---|
| `GetLovedOnes` | All older adults the family can see |
| `GetLovedOneStatus` | One older adult (latest score + last check-in) |
| `GetScoreHistory` | The last `limit` (7) scores, oldest first |
| `GetTimeline` | Events, oldest first |

---

## 5. Data layer

In [`Sources/Data`](Sources/Data).

| File | Role |
|---|---|
| [`MockDataSource.swift`](Sources/Data/MockDataSource.swift) | An `actor` that keeps the in-memory store: older adults, timeline events and score history. Creates IDs `event-N`. Throws `DomainError.notFound` for unknown IDs. Can later be replaced by a real backend without changing Domain or Presentation. |
| [`Repositories.swift`](Sources/Data/Repositories.swift) | `OlderAdultRepositoryImpl`, `TimelineRepositoryImpl`: thin structs that pass calls on to the data source. |
| [`MockFixtures.swift`](Sources/Data/MockFixtures.swift) | Seed data shared with Android and `docs/screens.md`. |

### Seed data

| ID | Name | Latest score |
|---|---|---|
| `oa-1` | Margaret Wilson (current older adult) | 76 |
| `oa-2` | Arthur Patel | 38 |
| `oa-3` | Edith Clarke | none |

- `fixedNow` = 2026-01-15T09:00:00Z. `MockDataSource(now:)` places all seed times relative to `now`.
- Score history: 7 daily scores for Margaret (latest 76) and Arthur (falling to 38). The newest record of
  each list sets `lastCheckIn`.
- Margaret's seed timeline has her latest score. Arthur's has his latest score and its low score alert.

---

## 6. Extending the model

1. Change the spec in [`docs/screens.md`](../../../docs/screens.md) first, then make the same change in the
   Android `domain`/`data` modules.
2. New behaviour gets **one new use case**. Don't add methods to an existing one.
3. Keep entities `Sendable` value types, and keep Foundation as the only import in Domain.
4. Add tests to `DomainTests` / `DataTests`. The overall coverage gate is 80%.
