# Android — Data Model Architecture

The `:domain` and `:data` Gradle modules hold the **Domain** and **Data** layers of the Android app.
The presentation layer (`:app`) is described in
[`app/VIEW_HIERARCHY_ARCHITECTURE.md`](app/VIEW_HIERARCHY_ARCHITECTURE.md).
Copy, flows, mock data and domain rules are specified in [`docs/screens.md`](../docs/screens.md);
the iOS `CheckInCore` package mirrors everything here
([`ios/Packages/CheckInCore/DATA_MODEL_ARCHITECTURE.md`](../ios/Packages/CheckInCore/DATA_MODEL_ARCHITECTURE.md)).

```
┌──────────────────────────┐
│ :app (Presentation)      │  depends on :data; touches it only in AppContainer
└────────────┬─────────────┘
             ▼
┌──────────────────────────┐      ┌──────────────────────────┐
│ :domain                  │ ◄─── │ :data                    │
│ models, services,        │      │ MockDataSource (Mutex),  │
│ repository interfaces,   │      │ MockFixtures,            │
│ use cases                │      │ …RepositoryImpl          │
└──────────────────────────┘      └──────────────────────────┘
```

| Module | Depends on | Rule |
|---|---|---|
| `:domain` | Kotlin stdlib + `java.time` only | Pure Kotlin/JVM: no Android, no coroutines library, no `:data` |
| `:data` | `api(project(":domain"))`, `kotlinx-coroutines-core` (for `Mutex`) | Implements Domain's repository interfaces |
| Tests | the module under test | JUnit 4 + kotlin-test + `kotlinx-coroutines-test`; fakes in [`domain/src/test/.../FakeStore.kt`](domain/src/test/kotlin/uk/checkinsos/domain/FakeStore.kt) |

Both modules are `kotlin.jvm` with JVM target 17 (see [`domain/build.gradle.kts`](domain/build.gradle.kts),
[`data/build.gradle.kts`](data/build.gradle.kts)). Each one adds a Kover `all` variant (`jvm`) that feeds the
root coverage gate.

Source roots: `domain/src/main/kotlin/uk/checkinsos/domain/` and `data/src/main/kotlin/uk/checkinsos/data/`
(shortened to `domain/…` and `data/…` below).

---

## 1. Models

All models are immutable `data class`es, `enum`s or sealed types in `domain/…/model`.

### People — [`Models.kt`](domain/src/main/kotlin/uk/checkinsos/domain/model/Models.kt)

| Type | Fields | Notes |
|---|---|---|
| `OlderAdult` | `id`, `name`, `latestScore: Int?`, `lastCheckIn: Instant?` | The person who checks in daily. `null` score/date = never checked in. |

### Roles

`Role`: `OLDER_ADULT`, `FAMILY` — the two Home cards.

### Check-in

| Type | Values |
|---|---|
| `PhysicalWellbeing` | `FINE`, `GOOD`, `ILL`, `VERY_SICK` |
| `Mood` | `HAPPY`, `PLEASANT`, `ANXIOUS`, `DEPRESSED` |
| `Assessment` | `physical` + `mood` (input) |
| `AssessmentResult` | `score`, `familyNotified` (output of `SubmitAssessment`) |

### History — [`Models.kt`](domain/src/main/kotlin/uk/checkinsos/domain/model/Models.kt), [`Timeline.kt`](domain/src/main/kotlin/uk/checkinsos/domain/model/Timeline.kt)

- `ScoreRecord(score, date)` — one past check-in, used for the family trend chart.
- `TimelineEvent(id, olderAdultId, date, kind)` — the per-person audit trail.
- `TimelineEventKind` is a sealed interface that owns its display copy (`title`) and `severity`
  (`TimelineSeverity.CRITICAL` / `OK`).

| Kind | Title | Severity |
|---|---|---|
| `Score(n)` | "Score n" | OK if n ≥ 70, else CRITICAL |
| `LowScoreAlert` | "You were alerted: low score" | CRITICAL |
| `MissedCheckInAlert` | "You were alerted: missed check-in" | CRITICAL |

### Errors — [`Errors.kt`](domain/src/main/kotlin/uk/checkinsos/domain/model/Errors.kt)

- `DomainException` (sealed, extends `Exception`): `NotFound(id)`.

### Relationships

```
OlderAdult 1 ── * ScoreRecord     (score history)
OlderAdult 1 ── * TimelineEvent   (by olderAdultId)
```

---

## 2. Domain services

Stateless rules in `domain/…/service`, written as Kotlin `object`s.

| Service | Rule |
|---|---|
| [`ScoreCalculator`](domain/src/main/kotlin/uk/checkinsos/domain/service/ScoreCalculator.kt) | **Placeholder formula.** Physical points (FINE 50, GOOD 38, ILL 20, VERY_SICK 5) + mood points (HAPPY 50, PLEASANT 38, ANXIOUS 18, DEPRESSED 5). Good+Pleasant = 76, Ill+Anxious = 38. `isGood` = score ≥ `GOOD_THRESHOLD` (70). |
| [`TimeProvider`](domain/src/main/kotlin/uk/checkinsos/domain/service/TimeProvider.kt) | `fun interface` clock: `SystemTimeProvider` (live) and `FixedTimeProvider` (tests). |

---

## 3. Repositories

Interfaces in [`domain/…/repository/Repositories.kt`](domain/src/main/kotlin/uk/checkinsos/domain/repository/Repositories.kt);
every method is `suspend`.

| Interface | Operations |
|---|---|
| `OlderAdultRepository` | `lovedOnes()`, `olderAdult(id)`, `recordScore(…)`, `scoreHistory(…)` |
| `TimelineRepository` | `events(olderAdultId)`, `append(…)` |

---

## 4. Use cases

One action each, invoked with `suspend operator fun invoke`, in `domain/…/usecase`.

### Older adult — [`OlderAdultUseCases.kt`](domain/src/main/kotlin/uk/checkinsos/domain/usecase/OlderAdultUseCases.kt)

**`SubmitAssessment`**
1. Score the assessment with `ScoreCalculator`.
2. `recordScore` and append a `Score(n)` timeline event.
3. If the score is below 70, append `LowScoreAlert`.
4. Return `AssessmentResult(score, familyNotified)`.

### Family — [`FamilyUseCases.kt`](domain/src/main/kotlin/uk/checkinsos/domain/usecase/FamilyUseCases.kt)

| Use case | Behaviour |
|---|---|
| `GetLovedOnes` | All older adults the family can see |
| `GetLovedOneStatus` | One older adult (latest score + last check-in) |
| `GetScoreHistory` | The last `LIMIT` (7) scores, oldest first |
| `GetTimeline` | Events, oldest first |

---

## 5. Data layer

In `data/src/main/kotlin/uk/checkinsos/data`.

| File | Role |
|---|---|
| [`MockDataSource.kt`](data/src/main/kotlin/uk/checkinsos/data/MockDataSource.kt) | A class whose in-memory store (older adults, timeline events and score history) is guarded by a coroutines `Mutex`. Creates IDs `event-N`. Throws `DomainException.NotFound` for unknown IDs. Can later be replaced by a real backend without changing Domain or Presentation. |
| [`Repositories.kt`](data/src/main/kotlin/uk/checkinsos/data/Repositories.kt) | `OlderAdultRepositoryImpl`, `TimelineRepositoryImpl`: thin classes that pass calls on to the data source. |
| [`MockFixtures.kt`](data/src/main/kotlin/uk/checkinsos/data/MockFixtures.kt) | Seed data shared with iOS and `docs/screens.md`. |

### Seed data

| ID | Name | Latest score |
|---|---|---|
| `oa-1` | Margaret Wilson (current older adult, `CURRENT_OLDER_ADULT_ID`) | 76 |
| `oa-2` | Arthur Patel | 38 |
| `oa-3` | Edith Clarke | none |

- `FIXED_NOW` = 2026-01-15T09:00:00Z. `MockDataSource(now)` places all seed times relative to `now`
  (seeds store `minutesBefore`).
- Score history: 7 daily scores for Margaret (latest 76) and Arthur (falling to 38). The newest record of
  each list sets `lastCheckIn`.
- Margaret's seed timeline has her latest score. Arthur's has his latest score and its low score alert.

---

## 6. Extending the model

1. Change the spec in [`docs/screens.md`](../docs/screens.md) first, then make the same change in the
   iOS `CheckInCore` package.
2. New behaviour gets **one new use case**. Don't add methods to an existing one.
3. Keep models immutable, and keep `:domain` free of Android and third-party imports.
4. Add tests to `domain/src/test` / `data/src/test`. The overall Kover gate (`koverVerify`) is 80%.
