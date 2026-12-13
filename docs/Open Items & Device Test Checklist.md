# Open Items & Device Test Checklist

Living status doc (created 2026-06-14). Tracks what's verified, what still needs testing **on a real phone**, and remaining optional work. Tick boxes as you confirm them on-device.

---

## ✅ Current status (2026-12-13, v0.6.15 on the emulator)

- **v0.6.15, less text** (2026-12-13): Energy, Train, Log and Hero screenshotted at 1.0x and
  1.3x; the Energy, Train (skipped days, Today's Training) and Log stats ⓘ dialogs opened and
  read. Energy Food XP +6 matches Hero's Goals ring (+6 XP) with no activity logged.

- **v0.6.14, large-text layout** (2026-12-13): at 1.3x text the old Energy card stacked "1,875 kcal"
  one character per line (his phone screenshot, reproduced on the emulator with the old code). Fixed
  there, in Hero's Records rows and in the day editor's read-only rows (label wraps, number stays on
  one line), and the Hero rings keep their text inside the circle. All five tabs, Train's Cardio
  group and one day in the day editor screenshotted at 1.3x; the Energy card also at 1.5x.
  Large-text screenshots are now a standing QA step (root `CLAUDE.md`, Verification rules).

## v0.6.13 status (2026-12-09)

- **v0.6.13 checked on the emulator**: Quick-Log and Restore confirm and Cancel changes nothing;
  Reset then Undo restored 10 push-ups; the goal picker's Cancel put Core back after picking
  Lower Body; Dec 8 reads "−735 XP (skipped day)"; the day editor shows Train's groups and
  totals (Dec 5: Upper Body 250 / 200, Push-ups 105 / 100, Curls 145 / 100); Energy opens on
  the maintenance card; numbers show separators; no `FATAL EXCEPTION` in logcat.
- **Full QA, v0.6.13** (2026-12-09): every tab swept with all groups and categories expanded;
  export then restore of the same JSON backup left all 190 days and the settings file
  byte-identical; Reset then Undo works for reps, miles and minutes; metric toggle round trip;
  lint 0 errors; 116 unit tests, 0 failures (new: logged-day trophies skip today's empty
  placeholder, fails without the fix).

- **Unit suite: 116 tests, 0 failures, 0 skipped** (`testDebugUnitTest --rerun-tasks`, counted
  from the JUnit XML). A test here is a JVM test of the scoring code, no device.
- **v0.6.8 to v0.6.12 shipped since the last entry**: food scored against maintenance (v0.6.8),
  Log tab stats and the doctor guideline (v0.6.9), the Log stats fixes, Last 7 days section and
  streak fixes (v0.6.10), full-body strength days (v0.6.11), matching strength/cardio layout,
  month cardio as a daily average, and no hidden achievements (v0.6.12). Details in
  `CHANGELOG.md`; rules in `Scoring Model.md` §8.
- **Log stats checked by hand on the emulator** against a computed week, month and last 7 days
  (for example December 1.8 / 2 full-body days, under; 167 / 500 reps per lifting day), and on
  the real 190-day log: XP 27943, level 14, 49 / 82 achievements, the same before and after
  v0.6.12 (display-only change).
- **No Compose UI tests exist.** Screen layout is checked on the emulator only.

## ✅ Verified on emulator (Android 14 / API 34)

- Build green, **10 unit tests pass**, lint clean.
- Launch, one-tap logging, and **persistence across a force-stop** (data survives process death).
- Database migrations **v1 → v2 → v3** on a real in-place upgrade (no data loss).
- Custom-exercise bonus XP (e.g. 75 reps → +38 XP) with core completion unaffected.
- Mood + notes journal; title screen → tap → app flow; native cold-start splash.

### UI fixes verified on emulator (2026-06-15)
- **Hero / character select** — avatar picker is now a single row of 4 compact chips (Male 1 / Male 2 / Female 1 / Female 2) instead of two oversized buttons.
- **Train — exercise controls** — simplified to `+10` / `−10` (walking `+0.5` / `−0.5`) plus a **free-text entry** ("Enter reps"/"Miles") + **Add** + **Reset** per exercise (core, walking, custom). Removed the `+25`/`+100`/`+50`/`+1.0` quick buttons as redundant with custom entry; also fixed the earlier overflow that rendered the 4th button as a blank/stacked "−10". Confirmed: typing `12` adds 12; number-only keyboard; field clears after Add; Reset zeroes that one exercise.
- **Trophies — achievements** — logic was already correct (e.g. "First Blood" unlocks at `activeDays ≥ 1`); the gray COMMON star just didn't read as earned. Earned rows now show a green **✓ EARNED** badge + rarity-tinted card/ring; locked rows keep the 🔒 + progress bar.

## ✅ Verified on emulator (2026-07-04, v0.1.18 hardening pass)

- Full review-fix pass: quest + achievement XP now actually granted (`rebuildFull`), day-write
  mutex (user edits vs passive sync can no longer clobber each other), fasting sentinel
  (DB v10: −1 = unlogged, 0 = logged fast — verified live: a saved 0 sticks and shows the
  full-BMR deficit), locale-pinned CSV/UI number formatting, backup schema 2 (custom
  exercises, favorites, videos, unit, avatar restore), midnight day-rollover ticker,
  reset-day preserves Health Connect steps, one-off remembers walk/run/bike, reminder skips
  already-logged days, distinct per-stat bar colors, AppText adoption sweep.
- Borrowed flavor terms renamed for distribution (Aura Wielder, Breath Adept,
  National-Class, Hundred-Day Legend, Well-Rounded Warrior); quest copy made generic.
- v9→v10 DB migration exercised in-place on the emulator (install over old data, no loss).
- Unit suite green (Progression/Achievements/Quests/OneOff encoding + new fasting, quest-XP
  replay, and achievement-fixpoint tests). Play prep: `docs/privacy-policy.html` +
  RUNBOOK §7G (Health Connect declarations).

## ✅ Verified on emulator (2026-07-05, v0.2.0–v0.2.2 XP simplification)

- **XP model rebuilt** (v0.2.0, user-approved spec in `XP Simplification Spec.md`):
  `dayXp = burn − max(0, dailyBurnTarget − burn) + diet`. ALL multipliers removed
  (completion +25%, streak +50%, deficit +50%, flat surplus penalty), rep/mile shortfall +
  `missedDayPenalty` replaced by the daily-burn-target rule, quest + achievement XP removed
  (badges only; `rebuildFull` fixpoint loop deleted — this supersedes the v0.1.18 "quest XP
  granted" item above). Verified live: burn ring kcal == day XP exactly (658/658); shifting
  intake by 600 kcal moved XP by exactly 600 (uncapped, symmetric); decay banner reconciles
  (11 skipped × 450 = 4950).
- **Burn-ring weight fix**: Hero rings now read the carried-forward day (latest weigh-in),
  so displayed kcal and XP always agree — previously ring used stale profile weight.
- **Intake carry-forward restored** (v0.2.1, user decision): the last entered calories stay
  in effect until changed (fast 0 included); pre-fills Energy tab + Log day editor, feeds
  each day's diet term. Verified: unlogged day inherited 1800 and paid its diet XP.
- **Mood tracking removed** (v0.2.2, user verdict "worthless" — write-only data): emoji
  picker gone from Train + day editor, mood achievements retired → **84 trophies**. DB
  column + backup round-trip preserved. Notes journaling stayed at the time; it went the same
  way in v0.6.3 (never used once) → **82 trophies**.
- Unit suite green (25 tests, rewritten for the flat model; seed month → Level 10 / Rank C).

## ✅ Verified on emulator (2026-08-11, v0.6.2–v0.6.4 scoring-weights + journal-removal pass)

Every claim below was observed this session, not inferred.

- **Unit suite: 84 tests, 0 failures, 0 skipped**, forced rerun (`testDebugUnitTest
  --rerun-tasks`), counted from the JUnit XML rather than a log line. Was 81.
- **Goal weights (v0.6.2)** — cardio 25%, each lift 15%, summing to 1.0. New
  `completionWeights_cardioIsAQuarterOfTheDay_liftsAreFifteenPercentEach` pins 75% for an
  all-lifts-no-cardio day and 25% for a 5-mile-no-lifts day; the three `completionParity_*`
  tests carry reweighted expected values from here on. On-device: 100 leg lifts read 15%,
  adding 5 walked miles read 40%. The Log calendar re-scored as designed (Aug 2: 37% → 46%).
- **Journal removal (v0.6.3)** — note field gone from the Train tab **and** the Log day editor;
  Trophies read **33 / 82** with **Milestones** last and no Journal category. `AchievementsTest`
  asserts `field_notes`/`dear_diary` resolve to null and that no achievement sits in a "Journal"
  category, on days that still carry notes (the `notes` DB column is kept for old backups).
- **XP-loss banner always on (v0.6.3)** — both states seen: the penalty copy at 4 skipped days,
  then the zero state after backfilling those days directly in sqlite, then the rows deleted
  again. **Not covered by an automated test** — the condition lives in a composable and this
  project has no Compose/instrumentation tests, only JVM domain tests. Emulator-only evidence.
- **Burn target = a full day (v0.6.4)** — `burnTarget_isExactlyWhatAFullDayBurns_*` asserts the
  target equals a perfect day's burn at 60/80/94.35/120 kg (and that the same day is exactly
  100% completion); `skippedDayThenPerfectDay_netsZero` asserts the pair nets zero. Both fail
  under the old ~25%-of-BMR target. On-device at 208 lb: banner −721/day and −2884 for 4 days,
  Burn ring `/ 721`, daily quest "Burn 721 active calories", and a quick-logged full day landed
  Goals **100%** with Burn **722 / 721** — both rings full at once.
- **Lint: 3 findings**, unchanged from the v0.6.0 baseline (`OldTargetApi` — targetSdk 36 by
  choice, `ObsoleteSdkInt`, `IconLauncherShape`). No new findings, no Kotlin warnings on a
  forced recompile.
- **Not re-tested this pass:** Room migrations (no schema change) and Health Connect sync.

## ✅ Verified on emulator (2026-08-06, v0.4.2–v0.5.2 cardio + categories QA pass)

Full pass after the Cardio scoring rework. Every claim below was observed this session, not
inferred; the commands and numbers are in the session log.

- **Unit suite: 81 tests, 0 failures**, forced rerun (`testDebugUnitTest --rerun-tasks`). A
  "test" here is a JVM test of the pure scoring engine — no device, no Android framework.
  New this pass: 25 in `CustomExerciseGoalTest` (categories, cardio calories, END) and 7 in
  `BackupRoundTripTest`.
- **Backup restore is now testable off-device.** `org.json` was added to the test classpath,
  because android.jar's stubs made `Exporter.fromJson` throw "not mocked" — restore had never
  had a single test. It now round-trips every day column, every exercise setting, the profile,
  a schema-3 backup, a schema-1 zero-calorie day, and control-char one-off encoding.
- **Fixes proven by mutation** (comment out the fix, watch the named tests fail, restore):
  the rep split (5 fail), the per-mile cardio rate (3), END reading all cardio (2), and the
  restore path dropping `customMinutes`/`cardioRate` (3).
- **Lint: 0 errors**, was 1 (`NonObservableLocale` in the Calendar month header, fixed).
  Warnings 24 → 19; the 5 fixed were `UseKtx` ×4 and an obsolete `SDK_INT >= O` check.
- **Room v10 → v11 → v12 migrated in place** on the real 67-day restored log: no data loss,
  `PRAGMA user_version` = 12, `customDistance` and `customMinutes` present on `workout_day`.
- **Cardio goal live**: 1 walked mile (113 kcal) + 15 bike minutes (198) = 311 / 566 kcal on
  the ring. Bike minutes used to move it by zero.
- **Both cardio-custom modes exercised on-device**: DISTANCE (2.0 mi filled the ring, walking
  card stayed 0.0) and MINUTES (15 min Moderate → 149 kcal, matching MET 6 × 3.5 × 94.3 / 200
  × 15 = 148.5).
- **No history was rescored**: all 67 days keep their old completion (Aug 2 = 37%, matching a
  hand calc of the legacy formula), because the log has no bike/swim minutes, no measured
  Health Connect calories, and two 0-kcal one-offs.
- **END unchanged for a walking-only log**: 269 lifetime walked miles, 269 walk-equivalent,
  ENDURANCE 14 before and after.
- **All five tabs** opened without a crash (no `FATAL EXCEPTION` in logcat, process alive).

### ☐ Not covered by this pass
- Export/restore through the **file picker** (SAF) on a device — the JSON layer is now tested,
  the document-picker plumbing around it is not.
- Health Connect sync against **real step data** — the emulator has none (see CLAUDE.md).
- Reminder notification actually firing at the scheduled time.
- Anything on a physical phone: this was all emulator.

## ✅ Verified on emulator (2026-08-06, v0.6.0 toolchain upgrade QA)

Second full pass, after moving the whole build to latest stable (Gradle 9.7.0, AGP 9.3.1,
Kotlin 2.4.10, compileSdk 37). Observed this session:

- **81 unit tests, 0 failures** on the new compiler (`--rerun-tasks`), unchanged from the
  pre-upgrade run: the scoring engine behaves identically on Kotlin 2.4.
- **Lint: 0 errors, 3 warnings** (was 24 at the start of the day). What is left, and why:
  `targetSdk` 36 under `compileSdk` 37 (deliberate), a launcher icon that fills its square
  (needs new artwork), and `mipmap-anydpi-v26`.
- **Do not take lint's `mipmap-anydpi-v26` advice.** Renaming that folder to `mipmap-anydpi`
  was tried and reverted: AAPT then fails with `resource mipmap/ic_launcher not found` and the
  build dies. The redundant `-v26` qualifier stays.
- **Resolved versions confirmed from the dependency graph**, not from the catalog file:
  kotlin-stdlib 2.4.10, core-ktx 1.19.0, lifecycle 2.11.0, activity 1.13.0, room 2.8.4,
  navigation 2.9.8, datastore 1.2.1, browser 1.10.0, work 2.11.2.
- **KSP 2.3.11 runs on the Kotlin 2.4.10 compiler** — Room's `kspDebugKotlin` is green. There
  is no KSP 2.4 line yet; this is the pairing to check first if a future Kotlin bump breaks.
- **App runs on the new stack** with the real 67-day log: Level 14, 30693 XP, END 14, DB still
  at v12, all five tabs open, no `FATAL EXCEPTION` in logcat.
- **Launcher icon still renders** after moving the bitmap drawables to `drawable-nodpi`
  (checked in the device app drawer, not just at build time).

## ☐ Needs testing on the phone (not exercised on emulator)

These are expected to work but were never run end-to-end on real hardware:

- [ ] Installs and launches on the phone (Android **8.0+** required).
- [ ] **Reminders** — enable on the Energy tab; confirm a notification actually fires at the scheduled time (it's day-aware). Needs notification permission granted.
- [ ] **Form videos** — tap "▶ Videos" on an exercise → opens YouTube in the in-app tab; favorite a video; add your own URL.
- [ ] **Export** — CSV and JSON export via the file picker (Hero tab) actually save a file; then **restore** from a JSON backup.
- [ ] **Energy/calories** — set height/weight, switch units (imperial⇄metric), check the maintenance card (under / over maintenance) and weight-goal progress.
- [ ] Custom exercise add / log / remove; calorie XP displays.
- [ ] Overall UI fits your phone's screen size / aspect (emulator was 1080×2400).

## ☐ Open / not yet built (optional polish, not blocking)

- [ ] Per-rank portrait **art** variants (currently an aura-frame treatment that intensifies with rank, not separate images).
- [ ] Custom-exercise-specific achievements (PR achievements for the core 5 are done; customs don't feed achievements yet).
- [ ] Orbitron on section titles (currently only big headers/HUD elements).
- [ ] True Android-12 `SplashScreen` API via `core-splashscreen` — **blocked**: the library isn't in the offline Gradle cache and the network is restricted here. Current approach = native window-theme splash + an in-app tap-to-enter title screen (works offline on all API levels).

## Known constraints (by design)

- **Fresh install starts empty at Level 1 / Rank E** — seeding is disabled; each phone is its own independent profile.
- **Debug-signed APK** — sideloading shows a one-time "unknown developer" warning; normal.
- Offline-only, no backend, no Play Store; data lives on-device (back up via JSON export).

---

_How to use: when something fails on the phone, note it here (or tell me) and it becomes the next fix list._
