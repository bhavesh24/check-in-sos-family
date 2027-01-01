# Check-in SOS Family: screen inventory (single source of truth)

> **Status: agreed, being built.** The apps still show parts of the original four-role version until the steps in
> [`intent.md`](../intent.md) are done.

Anyone can check in, and anyone can follow a loved one. Family are told when a check-in scores below 70 or is missed.
There are no neighbours, hospitals, acknowledgements, countdowns or escalation.

**Name and app ID:** the app is called "Check-in Family" on the phone and in its own text. Its ID is `uk.checkinsos.family` on both
platforms, so it installs next to the original Check-in SOS.

**Who invites whom:** the person who checks in invites their family, never the other way round. Sam gives Priya a code, Priya
enters it, and Priya then sees Sam's scores and is told if Sam may need help. Nobody can follow someone without a code from them.
To follow each other, each gives the other a code.

Both apps (iOS + Android) mirror this file exactly: copy, flow, test IDs and mock data.
If a screen changes, change it here first, then in both apps.
Scores, alerts and missed check-ins are decided by the backend; its rules are in `docs/rules.md` of `check-in-sos-backend`.

## Global rules
- Every screen except Welcome and Home has a back control (iOS nav-bar back, Android top-app-bar up + system back). Test ID `nav.back`.
- Platform-only test IDs: `screen.title` is the Android top-app-bar title (iOS tests read the navigation bar), `keyboard.done` is the iOS keyboard toolbar button (Android uses the IME action), and `actionBar` is the iOS pinned action bar container (used by the landscape audit).
- Multi-step flows show a step indicator "Step N of M" (test ID `stepProgress`). Step counts are listed per flow below.
- Touch targets ≥ 48×48 pt/dp; primary buttons ≥ 56 high, full width.
- **Flow themes:** every screen uses the colour of its flow, which replaces `primary`; the flow's tint replaces `surfaceTint`.
  This covers buttons, answer tiles, the step bar, avatars, the trend line, the back control, links and list panels.
  Status and score-band colours don't change. Each flow's `primary` is ≥4.5:1 on `background` and on its tint, and
  `onPrimary` is ≥4.5:1 on `primary`, in light and dark.

  | Flow | Colour | Screens |
  |---|---|---|
  | About me | teal (`primary`) | Welcome, Code, Name, Home, Check-in, Score, My family, Invite, Settings |
  | Loved ones | purple (`flowFamily`) | Loved ones, Add a loved one, Current status, Timeline, Alerts |

- Text scales with Dynamic Type (iOS) / font scale (Android); no fixed-height text containers.
- All four orientations are supported (Android `fullUser`, so rotation lock is respected). iPhones with Face ID never rotate upside-down, which is an iOS restriction. At short landscape heights content scrolls under the pinned action bar rather than clipping.
- The app **never dials** an emergency number. It only mentions them in text.
- Lists are one grouped panel (`surfaceTint`, rounded) with a divider between rows. Rows about a person start with an initials
  avatar: the first letters of the first and last word of their name ("Margaret Wilson" → "MW", "Edith" → "E").
- Score pill: the number on a tint of its band colour, or "No score". Accessibility text "Score 76" / "No score yet".
- Haptics: primary and secondary buttons give a light tap on press (iOS `sensoryFeedback`, Android `performHapticFeedback`); answer tiles give a selection tick.
- "When" text (`DisplayText.checkIn`): "Today, 08:00", "Yesterday, 08:00", otherwise "13 Jan, 08:00", relative to the injected clock. Times use the device time zone, and UTC in UI-test mode.
- **Loading:** a screen waiting for the server shows a progress indicator `loading` (accessibility label "Loading") while it has nothing to show yet, and after "Try again". Coming back to a screen reloads it quietly, which never undoes something saved in the meantime. Rotating the phone doesn't reload. Buttons are disabled while their action runs, so nothing is sent twice. Leaving a screen while its action runs never moves the screen I went to.
- **Errors** appear in `error.message` on the current screen, which scrolls to show them every time something fails, and what the user entered is kept:

  | Cause | Copy |
  |---|---|
  | No connection, or no answer in time | "Can't connect. Check your internet and try again." |
  | Anything unexpected | "Something went wrong. Please try again." |
  | Sign-in has ended | Goes to Welcome, which shows "Please sign in again." |
  | The person is no longer linked to me | Goes back to Loved ones, which reloads |

- A list or status that failed to load also has a "Try again" button `error.retry`.
- If a reload fails, what was already showing stays and the error is added. Messages such as "No events yet" appear only after a successful load.
- UI-test launch: iOS launch argument `-ui-testing`; Android test `AppContainer`. Both use fresh mock data and the fixed clock below, and start signed in. Adding `-signed-out` (iOS) or the signed-out container (Android) starts at Welcome. Adding `-offline-first-try` (iOS) or `offlineFirstTry` (Android) makes each kind of request fail once with "Can't connect", then work ("Show earlier" counts as its own kind). Adding `-small-pages` (iOS) or `smallPages` (Android) gives timelines 5 events at a time instead of 50, to test "Show earlier".

## Design tokens
| Token | Light | Dark | Notes |
|---|---|---|---|
| `primary` | `#0F766E` | `#2DD4BF` | buttons and titles; white on `#0F766E` = 5.5:1 (AA) |
| `onPrimary` | `#FFFFFF` | `#042F2E` | |
| `background` | `#FFFFFF` | `#0B1214` | |
| `surfaceTint` (list rows) | `#F0FDFA` | `#132326` | |
| `flowFamily` | `#6941C6` | `#B692F6` | `primary` in the Loved ones flow, and its Home icon badges |
| `onFlowFamily` | `#FFFFFF` | `#0B1214` | `onPrimary` in the Loved ones flow |
| `tintFamily` | `#F4F3FF` | `#1C1830` | `surfaceTint` in the Loved ones flow |
| `statusCritical` (red) | `#B42318` | `#F97066` | low scores, alerts, destructive buttons |
| `statusOk` (green) | `#067647` | `#47CD89` | scores of 70 or more |
| `cardBorder` | `#E4E7EC` | `#344054` | 1 pt/dp outline of Home cards |
| `scoreMild` (50–69) | `#F04438` | `#FDA29B` | Score ring, lightest red |
| `scoreModerate` (30–49) | `#D92D20` | `#F97066` | Score ring |
| `scoreSevere` (0–29) | `#912018` | `#F04438` | Score ring, deepest red. Every ring colour is ≥3:1 on `background` |

The score bands only choose a colour. They no longer set any deadline.

**Icons** are decorative (hidden from accessibility) and platform-native: SF Symbols on iOS, Material icons on Android.

| Item | SF Symbol | Material icon |
|---|---|---|
| Check in | `person.fill.checkmark` | `HowToReg` |
| My family | `person.2.fill` | `Groups` |
| Loved ones | `heart.fill` | `Favorite` |
| Alerts | `bell.fill` | `NotificationsActive` |
| Settings | `gearshape.fill` | `Settings` |
| Fine / Good / Ill / Very sick | `hand.thumbsup.fill` / `star.fill` / `thermometer.medium` / `bed.double.fill` | `ThumbUp` / `Star` / `Thermostat` / `Bed` |
| Happy / Pleasant / Anxious / Depressed | `sun.max.fill` / `cloud.sun.fill` / `cloud.bolt.rain.fill` / `cloud.rain.fill` | `WbSunny` / `WbCloudy` / `Thunderstorm` / `Umbrella` |
| Timeline: score | `heart.text.square.fill` | `MonitorHeart` |
| Timeline and Alerts: low score | `bell.fill` | `NotificationsActive` |
| Timeline and Alerts: missed check-in | `clock.badge.exclamationmark` | `AlarmOff` |

## Screens

### Signing in (3 steps: Phone = 1, Code = 2, Name = 3)
People sign in with their mobile number and a texted code, so there is no password to remember. It also gives the
verified number that SMS alerts need. Someone who already has a profile skips Name and goes to Home.

**Welcome**
- Title "Check-in Family". Text "Check in each day, and your family will know if you need them."
- Country button `signIn.country`, e.g. "United Kingdom +44", starting with the phone's region. It opens a searchable list of every country: search field `signIn.countrySearch`, rows `signIn.country.<ISO code>`, e.g. `signIn.country.GB`.
- Field "Mobile number" `signIn.phone`. People can type the number the way they normally write it, with or without a leading "0". Pasting a full number that starts with "+" also sets the country.
- "Text me a code" `signIn.sendCode` is disabled while the field is empty, then goes to Code.
- Error `signIn.error`: "Enter a valid mobile number". Both apps check and format numbers with Google's libphonenumber rules for the chosen country, because the rules differ (Italy keeps the leading "0", for example).

**Code**
- Title "Enter your code". Text "We sent a 6-digit code to +44 7700 900100." `signIn.sentTo`.
- Field "6-digit code" `signIn.code`, filled in from the text message where the phone supports it.
- "Continue" `signIn.verify` is disabled until there are 6 digits.
- "Send a new code" `signIn.resend` is available 30 seconds after the last one was sent.
- Errors `signIn.error`: "That code isn't right. Check it and try again." / "That code has expired. Send a new one." / "Too many tries. Please wait a while and try again."

**Name**
- Title "Your name". Text "Your family will see this name."
- Field "Name" `profile.name`, 1–100 characters. "Continue" `profile.save` is disabled while it is blank, then goes to Home.

### Home
- Title "Home". Heading "Hello, Sam" `home.greeting` (the first word of the name).
- One full-width card per row, in this order. Each card is a single button with a circular icon badge in its flow's colour,
  the label, the description and a trailing chevron. Its accessibility label is the label, and its hint is the description.

| Label | Description | Test ID | Goes to |
|---|---|---|---|
| "Check in" | "You last checked in Yesterday, 08:30", or "You haven't checked in yet" | `home.checkIn` | Check-in |
| "My family" | "Choose who is told if you need help" | `home.family` | My family |
| "Loved ones" | "See how your loved ones are doing" | `home.lovedOnes` | Loved ones |
| "Alerts" | "2 new alerts", "1 new alert" or "No new alerts" | `home.alerts` | Alerts |
| "Settings" | "Your details and sign-out" | `home.settings` | Settings |

- Home reloads each time it is shown. The alert count covers the latest 50, so it shows "50+ new alerts" if all of them are unread.

### Checking in (2 steps: Check-in = 1, Score = 2)
**Check-in**
- Title "Check-in".
- Answers are tiles in a 2-column grid (1 column when text is very large): an icon above the label.
  Unselected tiles are outlined; the selected tile is filled `primary` with a checkmark.
- Section "How do you feel physically?", choose one: "Fine" `checkIn.physical.fine`, "Good" `checkIn.physical.good`, "Ill" `checkIn.physical.ill`, "Very sick" `checkIn.physical.verySick`.
- Section "How is your mood?", choose one: "Happy" `checkIn.mood.happy`, "Pleasant" `checkIn.mood.pleasant`, "Anxious" `checkIn.mood.anxious`, "Depressed" `checkIn.mood.depressed`.
- "Submit" `checkIn.submit` is disabled until both sections are answered, then goes to Score.
- The check-in's id is made when the screen opens and reused if sending fails, so trying again can never check in twice or alert family twice.

**Score**
- Title "Score". There is no way back to the answers: Back goes to Home.
- Score ring `score.value`: a circular gauge filled to score/100, with the number in the middle and "out of 100" under it
  (accessibility label "Score 76 out of 100"). The colour is `statusOk` for ≥ 70, then `scoreMild`, `scoreModerate` and
  `scoreSevere` as the score drops. The number stays in the text colour.
- Below the ring, one of:

  | When | Copy | Test ID |
  |---|---|---|
  | Score ≥ 70 | "You're doing well today." | `score.reassurance` |
  | Score < 70, family were alerted | "We're letting your family know you may need them." | `score.familyNotified` |
  | Score < 70, nobody to alert | "Nobody was told, because you haven't added any family yet." | `score.noFamily` |

- For every score below 70, also `score.urgentHelp`: "If you need urgent help, call 999. For medical advice, call 111." when the phone's region is the UK, otherwise "If you need urgent help, call your local emergency number."
- "Add family" `score.addFamily` appears with `score.noFamily` and goes to My family.
- "Done" `score.done` returns to Home.

**Daily reminder**
- A notification from the phone itself, not the backend: title "Time for your check-in", text "Let your family know how you're doing." Tapping it opens Check-in.
- It starts after the first check-in: "Done" asks for permission to send notifications if that hasn't been asked yet. So people who only follow others never get one.
- It comes every day at 09:00 in the phone's time zone, unless Settings says otherwise. Checking in before then cancels that day's reminder.
- The next 14 days are scheduled, and renewed each time the app opens. Signing out or deleting the account cancels them.

### My family
**My family**
- Title "My family". Text "These people are told if your score is low or you miss a check-in. They can see your scores, but not your answers."
- Rows `family.row.<linkId>`: avatar, name, "Since 1 Jan 2026", and a "Remove" button `family.remove.<linkId>` (label "Remove Priya Shah").
- "Remove" asks first: title "Remove Priya Shah?", message "They won't see your scores or be told if you need help.", buttons "Remove" `family.confirmRemove` (destructive) and "Cancel" `family.cancelRemove`.
  If removing fails, the error is shown and the person stays in the list. Someone who was already removed elsewhere just leaves the list.
- Empty: "You haven't added any family yet." `family.empty`.
- "Invite family" `family.invite` goes to Invite.

**Invite**
- Title "Invite family". Text "Give this code to one family member. They enter it in their app to follow you."
- The code in large letters `invite.code`, e.g. "7KQ2M-X9D4R", read out one character at a time.
- "Works once, until 22 Jan, 09:00" `invite.expires`.
- "Share code" `invite.share` opens the system share sheet with "Follow me on Check-in Family with this code: 7KQ2M-X9D4R".
- "Make another code" `invite.another` replaces the one shown. Earlier codes still work.
- The first code is made when the screen opens, and coming back to it or rotating the phone keeps the same one. Until there is a code, both buttons are disabled. If making another one fails, the current code stays.

### Loved ones
**Loved ones**
- Title "Loved ones".
- Rows `lovedOnes.row.<personId>`: avatar, name, "Last check-in Today, 08:00" (or "No check-in yet"), score pill and chevron. A row opens Current status.
- Empty: "You aren't following anyone yet. Ask your loved one for a code." `lovedOnes.empty`.
- "Add a loved one" `lovedOnes.add` goes to Add a loved one.

**Add a loved one**
- Title "Add a loved one". Text "Ask them to open My family and tap Invite family."
- Field "Code" `redeem.code`. "Add" `redeem.submit` is disabled while it is empty, then goes to that person's Current status, with Back going to Loved ones.
- Errors `redeem.error`, under the field and scrolled into view. Add and the keyboard's Done key do the same, and both close the keyboard so the error can be seen:

  | Cause | Copy |
  |---|---|
  | Unknown, used or expired | "That code doesn't work. Ask for a new one." |
  | My own code | "That's your own code. Give it to a family member." |
  | Too many tries | "Too many tries. Please wait 15 minutes." |

- The code is kept after an error. Capitals, spaces and dashes don't matter; the backend sorts them out.

- After the first loved one is added, the system asks for permission to send notifications if it hasn't already (see Daily reminder). If it is refused, Loved ones shows "Notifications are off, so you may miss an alert." `notifications.off` with "Turn on" `notifications.openSettings`, which opens the phone's settings.

**Current status**
- Title = the person's name.
- Caption "Latest score", then the Score ring `status.score` (160 pt/dp). With no score yet it shows "—" (label "No score yet").
- "Last check-in Today, 08:00" `status.lastCheckIn`, or "No check-in yet".
- Section "Recent check-ins" `status.trend`: a line chart of the last 7 scores, oldest first, on a 0–100 axis with a dashed line at 70. Shown only with 2 or more. Accessibility label "Recent check-ins: 72, 70, 74, 68, 73, 78, 76".
- "Timeline" `status.timeline` goes to Timeline.
- "Tell me if they don't check in for" `status.missedAfter`, showing "24 hours". It opens a picker with 6, 12, 18, 24, 36, 48 and 72 hours `status.missedAfter.<hours>`, and saves when one is chosen. Only I am affected. If saving fails, the error is shown and the old hours stay.
- "Stop following" `status.stopFollowing` asks first: title "Stop following Margaret Wilson?", message "You won't see their scores or be told if they need help.", buttons "Stop following" `status.confirmStop` (destructive) and "Cancel" `status.cancelStop`. Then goes to Loved ones. If it fails, the error is shown and nothing changes.

**Timeline**
- Title "Timeline". A vertical list, oldest first, opened at the newest event. Each row has an icon badge, the copy and the "when" text. A 2 pt/dp line joins the badges.

  | Event | Copy | Colour |
  |---|---|---|
  | Check-in | "Score 76" | `statusOk` if ≥ 70, else `statusCritical` |
  | Low score alert | "You were alerted: low score" | `statusCritical` |
  | Missed check-in alert | "You were alerted: missed check-in" | `statusCritical` |

- Test ID `timeline.event.<index>`, counted from the oldest event shown.
- "Show earlier" `timeline.earlier` at the top loads the previous 50, and is hidden when there are none. What was on screen stays in place. If it fails, the error is shown under the button, which stays. Loading the screen again keeps the earlier events, unless so many are new that they no longer join up.
- Empty: "No events yet" `timeline.empty`.

### Alerts
- Title "Alerts". Newest first. Rows `alerts.row.<index>`: event icon, text, "when" text, and a dot when unread (accessibility text "New").
  - "Arthur Patel's score is low"
  - "Edith Clarke missed a check-in"
- A row marks the alert as read and opens that person's Current status.
- "Show earlier" `alerts.earlier` at the bottom loads the next 50. Empty: "No alerts yet" `alerts.empty`.
- Tapping a push notification does the same as tapping its row: Home, then Current status on top. The push text comes from the backend: "Arthur Patel may need you. Open Check-in Family."

### Settings
- Title "Settings".
- "Name" `settings.name` goes to the Name screen, pre-filled, with "Save" instead of "Continue" and no step bar.
- "Mobile number" `settings.phone`, e.g. "+44 7700 900100". Display only.
- "Email" `settings.email`: the address, or "Add an email to get alerts there too". It opens a field `settings.emailField` with "Send link" `settings.sendLink`. Then: "Open the link we sent to sam.taylor@example.com. Alerts go there once you have." `settings.emailPending`. Error: "Enter a valid email" `settings.emailError`.
- "Daily reminder" `settings.reminder`: a switch, and below it "Remind me at" `settings.reminderTime`, e.g. "09:00", which opens the system time picker. If notifications are off for the app, turning it on shows `notifications.off` and `notifications.openSettings`, worded "Notifications are off, so we can't remind you."
- "Sign out" `settings.signOut` unregisters this phone from push, then goes to Welcome. If that fails it shows the error and stays signed in, so that alerts about loved ones don't keep arriving on a phone that has changed hands.
- "Delete my account" `settings.delete` asks first: title "Delete your account?", message "This erases your check-ins and your family links. Your family won't be told if you need help. You can't undo this.", buttons "Delete" `settings.confirmDelete` (destructive) and "Cancel" `settings.cancelDelete`. Then goes to Welcome.

## Fixed values for tests
- Fixed clock ("now"): **2026-01-15T09:00:00Z**.
- Signed in as `me`: Sam Taylor, +44 7700 900100, no email. Last checked in Yesterday, 08:30, with a score of 76.
- Region: United Kingdom. Daily reminder: on, at 09:00.
- Signing in with any valid number from any country and the code `123456` works. `000000` is a wrong code. The number 07700 900199 has no profile yet; every other number is Sam's.
- New invite code: `7KQ2M-X9D4R`, expiring 2026-01-22T09:00:00Z. "Make another code" gives `3FHT8-W6PZN`.
- Redeeming `ABCDE-12345` adds `p-4` Joan Price, who has no score. `7KQ2M-X9D4R` is my own code, and anything else doesn't work.
- Mock scores use the placeholder points in the backend's `docs/rules.md`: Good + Pleasant = 76, Ill + Anxious = 38.

## Mock data
My family: `l-1` Priya Shah, since 1 Jan 2026.

Loved ones, in this order, all with alerts after 24 hours. Scores are one check-in a day, oldest first, the last one today:

| id | Name | Following since | Scores (6 days ago → today) | Time of day |
|---|---|---|---|---|
| `p-1` | Margaret Wilson | 1 Jan | 72, 70, 74, 68, 73, 78, 76 | 08:00 |
| `p-2` | Arthur Patel | 1 Jan | 74, 71, 66, 60, 52, 45, 38 | 06:00 |
| `p-3` | Edith Clarke | 14 Jan, 03:00 | none | — |

Every score below 70 has a low score alert at the same time. Edith has one missed check-in alert, 24 hours after the link.
So Alerts shows these, and only the first two are unread:

| # | Alert | When |
|---|---|---|
| 0 | Arthur Patel's score is low | Today, 06:00 |
| 1 | Edith Clarke missed a check-in | Today, 03:00 |
| 2 | Arthur Patel's score is low | Yesterday, 06:00 |
| 3 | Arthur Patel's score is low | 13 Jan, 06:00 |
| 4 | Margaret Wilson's score is low | 12 Jan, 08:00 |
| 5 | Arthur Patel's score is low | 12 Jan, 06:00 |
| 6 | Arthur Patel's score is low | 11 Jan, 06:00 |

## Removed from the original app
- The role picker; the Neighbour and Hospital flows; Edit neighbour; the emergency sheet; the countdown; "Simulate alert"; the "missed check-in" demo link and its screen.
- In code: `SimulateAlert`, `AcknowledgeAlert`, `MarkArrived`, `EscalateAlert`, `RecordCareOutcome`, `UpdateNeighbour`, `GetNeighbours`, `GetPatients`, `EscalationPolicy`, `NeighbourValidator`, and the orange and blue tokens.
- `ScoreCalculator` moves into the mock data: the real score comes from the backend.

## Decisions
- **The missed check-in default stays at 24 hours**, and each family member can change it. The wait runs from the last check-in, so checking in later than the day before sets off an alert. The daily reminder helps people keep to the same time.
- **Sign-in works worldwide.**

## Open questions
1. **Scoring formula.** Still a placeholder that needs clinical input.
2. **Adding an email to an account that signed in by phone.** Firebase may end the session when the email is confirmed, so the person might have to sign in again. Check this with the emulator before building Settings.
3. **Which countries at launch?** Texts cost much more in some countries, and sign-in texts are a common fraud target. Firebase and Twilio can each be limited to chosen countries, and that should be set before launch.
4. **Language.** All copy is in English for now.
