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
│ models, services,        │      │ MockDataSource,          │
│ repository interfaces,   │      │ MockFixtures,            │
│ use cases                │      │ …RepositoryImpl          │
└──────────────────────────┘      └──────────────────────────┘
```

| Module | Depends on | Rule |
|---|---|---|
| `:domain` | Kotlin stdlib + `java.time` only | Pure Kotlin/JVM: no Android, no coroutines library, no `:data` |
| `:data` | `api(project(":domain"))` | Implements Domain's repository interfaces |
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
| `LovedOne` | `id`, `name`, `lastCheckIn: ScoreRecord?`, `missedAfterHours` | Someone the user follows. `null` = never checked in. The user is alerted after that many hours without a check-in. |
| `LovedOneStatus` | `lovedOne`, `recentScores` | What Current status shows. Scores are the last few, oldest first. |

### Family — [`Models.kt`](domain/src/main/kotlin/uk/checkinsos/domain/model/Models.kt)

| Type | Fields | Notes |
|---|---|---|
| `FamilyMember` | `id`, `name`, `since` | Someone who is told about the user. `id` is the link between them. |
| `Invite` | `code`, `expiresAt` | A single-use code that lets one family member follow the user. |

### Check-in

| Type | Values |
|---|---|
| `PhysicalWellbeing` | `FINE`, `GOOD`, `ILL`, `VERY_SICK` |
| `Mood` | `HAPPY`, `PLEASANT`, `ANXIOUS`, `DEPRESSED` |
| `CheckInAnswers` | `physical` + `mood` |
| `CheckInResult` | `score`, `familyNotified`: what the server decided |

### History — [`Models.kt`](domain/src/main/kotlin/uk/checkinsos/domain/model/Models.kt), [`Timeline.kt`](domain/src/main/kotlin/uk/checkinsos/domain/model/Timeline.kt)

- `ScoreRecord(score, date)` — one past check-in, used for the family trend chart.
- `TimelineEvent(id, date, kind)` — a check-in, or an alert the user got.
- `TimelinePage(events, before)` — some of a timeline. `before` asks for the events before these; without it there are none.
- `TimelineEventKind` is a sealed interface that owns its display copy (`title`) and `severity`
  (`TimelineSeverity.CRITICAL` / `OK`).

| Kind | Title | Severity |
|---|---|---|
| `Score(n)` | "Score n" | OK if n ≥ 70, else CRITICAL |
| `LowScoreAlert` | "You were alerted: low score" | CRITICAL |
| `MissedCheckInAlert` | "You were alerted: missed check-in" | CRITICAL |

### Errors — [`Errors.kt`](domain/src/main/kotlin/uk/checkinsos/domain/model/Errors.kt)

- `DomainException` (sealed, extends `Exception`): `NotFound(id)`, `Offline` for no connection or no answer in time, and for codes `InviteNotFound`, `OwnInvite` and `TooManyTries`.

### Relationships

```
LovedOne 1 ── * ScoreRecord     (recentScores)
LovedOne 1 ── * TimelineEvent   (fetched by personId)
```

---

## 2. Domain services

Stateless rules in `domain/…/service`, written as Kotlin `object`s.

| Service | Rule |
|---|---|
| [`ScoreThreshold`](domain/src/main/kotlin/uk/checkinsos/domain/service/ScoreThreshold.kt) | `isGood` = score ≥ 70. Only chooses colours and copy: the server works out scores and alerts. |
| [`TimeProvider`](domain/src/main/kotlin/uk/checkinsos/domain/service/TimeProvider.kt) | `fun interface` clock: `SystemTimeProvider` (live) and `FixedTimeProvider` (tests). |

---

## 3. Repositories

Interfaces in [`domain/…/repository/Repositories.kt`](domain/src/main/kotlin/uk/checkinsos/domain/repository/Repositories.kt);
every method is `suspend`.

| Interface | Operations |
|---|---|
| `LovedOneRepository` | `lovedOnes()`, `status(personId)`, `timeline(personId, before)`, `follow(code)`, `setMissedAfter(personId, hours)`, `stopFollowing(personId)` |
| `CheckInRepository` | `submit(id, answers)` |
| `FamilyRepository` | `family()`, `remove(linkId)`, `createInvite()` |

---

## 4. Use cases

One action each, invoked with `suspend operator fun invoke`, in `domain/…/usecase`.

In [`CheckInUseCases.kt`](domain/src/main/kotlin/uk/checkinsos/domain/usecase/CheckInUseCases.kt), [`FamilyUseCases.kt`](domain/src/main/kotlin/uk/checkinsos/domain/usecase/FamilyUseCases.kt) and [`LovedOneUseCases.kt`](domain/src/main/kotlin/uk/checkinsos/domain/usecase/LovedOneUseCases.kt):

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

In `data/src/main/kotlin/uk/checkinsos/data`.

| File | Role |
|---|---|
| [`MockDataSource.kt`](data/src/main/kotlin/uk/checkinsos/data/MockDataSource.kt) | A class that stands in for the server, built from `MockFixtures`. Every score below 70 gets an alert at the same time. Throws `DomainException.NotFound` for unknown IDs. Alerts are only reported while there is family. A check-in's result is kept by its id, but it isn't added to any history yet. `offlineFirstTry` makes each kind of request fail once and `timelinePageSize` (50) sets how many events come at a time, for UI tests. Codes work once, and capitals, spaces and dashes don't matter. |
| [`ScoreCalculator.kt`](data/src/main/kotlin/uk/checkinsos/data/ScoreCalculator.kt) | **Placeholder formula**, used only by the mock data. Physical points (fine 50, good 38, ill 20, very sick 5) + mood points (happy 50, pleasant 38, anxious 18, depressed 5). Good+Pleasant = 76, Ill+Anxious = 38. |
| [`Repositories.kt`](data/src/main/kotlin/uk/checkinsos/data/Repositories.kt) | `LovedOneRepositoryImpl`, `CheckInRepositoryImpl`, `FamilyRepositoryImpl`: thin classes that pass calls on to the data source. |
| [`MockFixtures.kt`](data/src/main/kotlin/uk/checkinsos/data/MockFixtures.kt) | Seed data shared with iOS and `docs/screens.md`. |

### Seed data

| ID | Name | Scores (6 days ago → today) | Time |
|---|---|---|---|
| `p-1` | Margaret Wilson | 72, 70, 74, 68, 73, 78, 76 | 08:00 |
| `p-2` | Arthur Patel | 74, 71, 66, 60, 52, 45, 38 | 06:00 |
| `p-3` | Edith Clarke | none; missed check-in alert today at 03:00 | — |

- Family: `l-1` Priya Shah, since 1 Jan 2026. Invite codes: `7KQ2M-X9D4R`, then `3FHT8-W6PZN`, each lasting a week.
- Joan Price (`p-4`) has never checked in. Entering her code `ABCDE-12345` follows her.
- `FIXED_NOW` = 2026-01-15T09:00:00Z. `MockDataSource(now)` places all seed times relative to `now`.

---

## 6. Extending the model

1. Change the spec in [`docs/screens.md`](../docs/screens.md) first, then make the same change in the
   iOS `CheckInCore` package.
2. New behaviour gets **one new use case**. Don't add methods to an existing one.
3. Keep models immutable, and keep `:domain` free of Android and third-party imports.
4. Add tests to `domain/src/test` / `data/src/test`. The overall Kover gate (`koverVerify`) is 80%.
