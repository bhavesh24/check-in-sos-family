# Check-in SOS Family: plan for the app changes

## Goal

Turn this copy of the four-role demo into the family-only app in `docs/screens.md`, working with `check-in-sos-backend`, on iOS and Android. The original `Check-in-SOS` repo is not touched.

`docs/screens.md` says **what** the apps do. This file says **how and in what order** we get there.

## Approach

- **Both apps together.** Each step below is one pull request that changes iOS and Android the same way, with matching tests.
- **Remove first, then build.** Deleting the neighbour and hospital flows first means nothing new depends on them.
- **Mock data first, real server last.** Every screen is finished on mock data, which the UI tests keep using. The server then plugs in behind the same repository interfaces, without changing the screens.
- **`develop` always works.** After each step both apps build, all tests pass and both 80% coverage gates hold.

## Architecture

The layers and rules in `CLAUDE.md` stay. What changes:

| Layer | Now | After |
|---|---|---|
| Domain | `OlderAdult`, `Neighbour`, `Patient`, `Alert`, escalation rules | `Profile`, `LovedOne`, `FamilyMember`, `Invite`, `CheckInResult`, `TimelineEvent`, `AlertItem`; score bands only choose a colour |
| Repositories | Shaped around the demo | `SessionRepository`, `ProfileRepository`, `CheckInRepository`, `FamilyRepository`, `LovedOneRepository`, `AlertRepository`, each matching a group of backend endpoints |
| Data | `MockDataSource` | Mock versions, plus API versions: `URLSession` on iOS, OkHttp and kotlinx.serialization on Android |
| Sign-in and push | None | Interfaces in Domain. Firebase lives in its own package (`ios/Packages/CheckInFirebase`) and module (`android/firebase`), so Domain, Data and their fast tests never load it |
| Navigation | Home is always the root | Signed out → Welcome; signed in → Home. Opening a push leads to Home, then Current status |
| Themes | By role (4) | By flow (2: teal and purple) |

- **Errors** become a small set the screens can show: offline, signed out, not found, too many tries, and one each for a bad code, my own code and an invalid phone number. Anything else is "something went wrong".
- **Scores come from the server.** The formula stays only in the mock data.
- **Phone numbers** use libphonenumber on Android and PhoneNumberKit on iOS, behind a Domain interface.
- **Three ways to run:** `mock` (default, and for tests), `local` (the backend in Docker with the Firebase emulator) and later `test`. Only `local` may use unencrypted HTTP.
- **Nothing sensitive is logged or stored in plain text**: no tokens, phone numbers, answers or scores. Firebase keeps the session itself.

## Steps

| # | Pull request | What you can see afterwards |
|---|---|---|
| 1 | **Own identity.** App ID `uk.checkinsos.family`, updated README and `CLAUDE.md`, and the Git hook fixed to check the folder a command runs in | Installs next to the original app |
| 2 | **Remove the neighbour and hospital flows**, Edit neighbour, the countdown, the emergency sheet and the demo links | A smaller app with two Home cards |
| 3 | **New domain and mock data** and two flow themes (3a), then the new errors with "Try again" and loading states (3b) | Loved ones show the new mock people |
| 4 | **Checking in and My family**: Check-in, Score, My family, Invite. Home gets its final first three cards; its greeting, the last check-in and Alerts come in step 6 | Check in, make a code, remove someone |
| 5 | **Loved ones**: list, add by code, Current status, missed check-in hours, stop following, Timeline with "Show earlier". Asking for notification permission comes in step 9 | Follow someone with a code |
| 6 | **Alerts and the new Home** | All five cards except Settings |
| 7 | **Signing in and Settings** on mock data, including sign-out and deleting the account | The full app, on mock data |
| 8 | **Connect to the backend**: API repositories, Firebase sign-in with the emulator | Two simulators or emulators linked through the local backend |
| 9 | **Notifications**: push registration, opening a push, the daily reminder, asking for permission | Reminders work; push needs a real Firebase project |

Step 8 may be split in two if it gets too big to review.

## Testing

- **Tests first (TDD), from step 3 on:**
  - If behaviour changes, update `docs/screens.md` first.
  - Write the tests on both platforms before the code, run them, and check they fail for the right reason.
  - Write just enough code to make them pass, then tidy up with the tests still passing.
  - For domain rules, use cases and ViewModels, write unit tests first. For UI, write one test per user journey.
  - For bugs, write a test that reproduces the bug before fixing it.
  - Finish each failing-then-passing cycle within one turn, so the stop hook only sees passing tests.
  - In each step's PR, list which tests were written first and how they failed.
- The existing setup stays: view model tests, robots and UI flows on both platforms, and the accessibility and landscape checks on every new screen.
- **Contract test:** a copy of the backend's `openapi.json` is kept in the repo, and the API repositories are tested against sample answers that are checked against it. This catches the apps and backend drifting apart.
- **Retry test:** a check-in that times out and is sent again must reuse its id, so family are never alerted twice.
- **Time tests:** reminders across midnight, clock changes and a new time zone, using a fixed clock.
- **Step 8 by hand:** two people on two devices, one iOS and one Android: invite, redeem, a low check-in, and the alert appearing in the other person's inbox.

## What needs a real account

Steps 1–8 need nothing. For step 9 and real phones:

- a Firebase project, with phone sign-in switched on and limited to the launch countries;
- an Apple Developer account, for push and for installing on other people's iPhones;
- the backend's Test environment (its step 6).

Until then, push is tested with simulated messages.

## Risks

- **CI time.** One iOS run takes about 40 minutes of macOS time, on each pull request and again after merging. It is free while the repo is public; if it becomes private, a month's allowance covers only a few runs.
- **Phone sign-in on iOS** checks with Apple or a web page that the request comes from a real app. The emulator skips that, so it is only proven with a real project.
- **Adding an email** may end the session. Test it in the emulator early in step 8, and change the Settings design if needed.
- **UI test coverage** counts presentation code only, so the Firebase code is covered by its own tests and by hand. Any coverage exclusion is listed in the README.

## Decisions

- **The app is called "Check-in Family"** on the phone, so it can be told apart from the original.
- **The repo is public**, as the original is, so GitHub's standard runners are free and the iOS UI tests run on each pull request and again after merging.
