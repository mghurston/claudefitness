# Changelog

Behavior changes by version, newest first. Reconstructed from the commit history, so the
dates and version numbers are the ones actually shipped. Design rationale lives in the docs
this points at; `Scoring Model.md` and `XP Simplification Spec.md` are the two authoritative
specs for how a day is scored.

Rule for this file: **anything that changes a number the user sees gets an entry**, with what
it was before. That is the whole point of keeping it.

---

## v0.6.16 - 2026-12-13
**Choices look like buttons.** Energy's US / Metric and Male / Female, and Hero's Portrait 1-4,
are now pills side by side: the selected one filled purple, the others outlined. Unselected
choices used to be filled with the background color, so they read as plain text.

## v0.6.15 - 2026-12-13
**Less text on every screen.** Explanations moved behind ⓘ dialogs; screens show results only.
Energy's card is now Maintenance, Intake, Under by, Food XP (was Calories consumed, a resting-burn
sub-row, Under maintenance, Activity burned today and a four-line paragraph). The subtitle, the
resting burn and the scoring rules are in the title's ⓘ. Train's skipped-days warning is one
line ("5 skipped days: −3,675 XP", was six); the "Today's Training" paragraph and the quests
caption moved to an ⓘ or were cut; empty Extra Work reads "Nothing logged". Log's full-body
caption and the weekly-rows note moved to the stats heading's ⓘ. Hero drops the About and
Backup paragraphs; buttons read Export spreadsheet, Export full backup, Restore backup; "Lifetime
cardio (walk-equivalent)" is "Lifetime cardio". Sync and reminder captions are one short line.
No numbers or scoring changed.

## v0.6.14 - 2026-12-13
**Readable at large text sizes.** With the phone's font size turned up, Energy's "resting burn"
row printed its number one character per line. Labels now wrap and numbers stay on one line on
the Energy card, Hero's Records and the day editor. Hero's two rings keep "/ 735 kcal" inside the
circle (it spilled past the edge). No numbers changed.

## v0.6.13 - 2026-12-09
**One-tap actions ask first or can be undone.** Quick-Log Full Day and Restore from JSON backup
now confirm first (Restore says that days in the backup replace the same days on the phone).
An exercise's Reset on the Train tab shows an "Undo" bar for 8 seconds.
**A skipped day shows what it cost.** A past day with no record read "0% · +0 XP" in the day
view while the Hero total charged it. It now reads "0% · −735 XP (skipped day)".
**The day editor matches the Train tab.** Same groups (Upper Body, Core, Lower Body, Cardio)
with the same totals, each group's custom exercises inside it, and Train's controls (+10, −10,
a typed amount, Add; +15 / −15 for minutes). It used to head the upper-body group "Push-ups"
and list Squats, Calf Raises and Curls under Core. Dates read "Fri, Dec 5" (was 2026-12-05).
**Labels.** Upper Body shows "Push-ups 0 / 100" and "Curls 0 / 100" as its two goals. The
Trophies tab's screen is titled Trophies (was Achievements). "Guideline minutes" is "Doctor
minutes"; Hero's "(−735 idle)" is "(−735 for skipped days)"; achievements spell out Strength,
Discipline and the rest (was STR, DIS); "Ten-Thousand Reps" is "Ten-Thousand Push-ups";
"Change goal" shows the current choice ("Counts toward: Core") and the picker has Cancel;
"Under maintenance −6 kcal" reads "Under maintenance 6 kcal"; "1 skipped day(s)" reads
"1 skipped day"; "Extra Work 0" reads "0 items". Help text drops the formulas and terms
(square roots, Mifflin-St Jeor, BMR x 1.07, UTC midnight, "original spreadsheet columns").
**Layout.** The Energy tab opens on the maintenance card, with the profile form below it.
Hero's level card shows the level progress bar instead of a third rank badge. Achievement
progress bars all run the full card width (rarity moved to the title line). Big numbers have
thousands separators everywhere ("27,943 XP").
**Found in full QA.** Trophies counted today's empty placeholder as a logged day ("191 / 1,000"
while the Log said 190 days recorded); it now counts stored days only. Metric weight and height
showed raw decimals ("96.16158244212751"); they round to one place ("96.2"). Quest titles group
numbers ("Burn 4,410 calories this week"). An exercise's Undo bar stays 8 seconds.
**No long dashes in app text.** Fourteen lines (Train banner, quests, reminder, About, Energy,
videos) use a colon, a period or parentheses instead.
Display only: XP, completion and achievement unlocks are unchanged.

## v0.6.12 - 2026-12-09
**Strength reads the same on every Log card.** Two lines, in the same order as Cardio (app
goal, then doctor): "Reps per lifting day" (X / 500) and "Full-body days" (X / 2 a week, the
doctor guideline), with a note saying what a full-body day is. Before, the rep line averaged over every day including rest days and
switched between "reps a day" on week cards and a straight total on the month card (e.g.
"1,120 / 4,000 reps"), so the same training read as 28% on one card and 32% on another. Reps
now average over the days you lifted only. Display only: XP and completion are unchanged.
**Month cardio is a daily average too.** The month card showed a straight total ("2,900 /
4,616 kcal") while every other card showed kcal a day. It now shows kcal a day like the rest.
**No more hidden achievements.** Double Overdrive and The Collector showed as "???" until
earned. Every achievement now shows its name, what it takes and its progress bar.

## v0.6.11 - 2026-12-09
**Doctor strength days now need a full-body session.** A day counts toward the "2 days a week"
strength guideline only when upper body (push + curls), lower body (squats + calf raises) and
core each got 30 or more reps. Before, any strength rep at all counted, so 10 pushups made a
strength day. The CDC guideline asks for all major muscle groups, and the app has no weight or
effort to go on, so the 30-rep floor per region is its stand-in. "Extra only" customs don't
count. Display only: XP, completion and the rep goal are unchanged.

## v0.6.10 - 2026-12-07
**Last 7 days is its own section** on the Log tab, under a "Recent" header below the month stats, and no longer
changes when the calendar pages to another month. The
month section (Lowest week, Highest week, month total, weeks Sun-Sat) gets its own header.
**Stats cards grouped by Cardio and Strength.** Each block shows the app goal, then the doctor
guideline for that same thing, so strength days no longer sit in a list right under cardio.
**Strength guideline has no "over".** The guideline is 2 or more days a week, so 3+ days now
reads "meeting" (was gold "over"). Cardio keeps over above 300 min.
**One finished week shows once.** A month with a single finished week (early in the month)
shows it as "Only finished week" instead of the same week as both Lowest and Highest.
**Today is left out of the stats until it's over.** Last 7 days is now the 7 finished days
before today (was today and the 6 before), and the month total runs through yesterday, so a
half-logged today no longer drags both averages down. The calendar tile still shows today live.
**Days before tracking started don't count.** Days before the first logged day were scored as
0% days (June's first week read 12% though every tracked day was 15%). They are now left out,
and a month with no tracked day shows no stats instead of borrowing the next month's week.
**Screens agree with each other.** The Hero burn ring is labeled "All burn" (every activity,
735 kcal target), so it no longer reads as the Log/Train cardio goal (577). The daily walking
quest is 5 miles, matching the cardio goal (was 4); the weekly 25-mile quest now says it is
5 miles on 5 days (was "about three and a half a day").
**An empty today doesn't break a streak.** Strength, activity and perfect-day streaks now
hold through today until it's over (activity streak read 0 at 1 PM after 189 straight days).
A past day with nothing logged still breaks them.
**Day editor has Undo changes.** Every tap still saves as you go; Undo puts the day back to
how it was when the editor opened (Health Connect steps are kept).
**Reminder time in local time.** The Energy tab shows the real local time of the UTC-midnight
reminder (4:00 PM Pacific in winter; it said "about 5 PM" year-round).
**Calendar legend:** "<20%, 20-79%, 80%+, 100%+" (was "partial" and "100%"), and days with no
record share the empty future-day fill instead of looking like a logged day under 20%.
**Calorie surplus/deficit line removed** from the month total card. It counted activity burn
while the Energy tab's food comparison does not, so its "lb lost" disagreed with the scale.
The month stats header reads "<Month> stats" so it no longer repeats the calendar's title.
**Brisk-minute backfill covers every step day.** v0.6.9's one-time backfill only reached 30
days back, so the first days of the oldest month (Nov 1-4 in the Dec 5 backup) showed 0 brisk
minutes despite 6,000+ steps, which undercounted that week's guideline minutes. The backfill
now runs once more for every day that has steps but no brisk minutes (up to a year back).
XP, levels, completion and achievements are unchanged.

## v0.6.9 - 2026-12-05
**Log tab stats.** Under the calendar: Lowest week and Highest week (the month's finished
Sun-Sat weeks, ranked by average completion), Last 7 days, and the month total. Each shows
cardio kcal and strength reps against goal (daily average, or totals for the month); the month
adds calorie surplus/deficit (eaten minus maintenance minus activity, food-logged days only)
and its rough lb/kg equivalent. Display only; `domain/LogStats.kt`.
**Doctor guideline row** on each card: cardio minutes vs 150 a week and strength days vs 2
(Kaiser / CDC: 150-300 moderate minutes, vigorous counts double, plus 2+ strength days).
Under / meeting / over. Minutes come from `domain/Guideline.kt`, the same rules for every user:
Health Connect minutes at 100+ steps/min (new one-minute step read, plus a one-time 30-day
backfill); typed-in walking at 3 mph, or the entered time (4.5+ mph counts double); bike and
swim minutes once (effort unknown); running double; timed customs by label; one-offs by entered
minutes, distance, or calories. Light activity still earns XP but adds no minutes.
**New optional inputs:** time for typed-in walking miles (Train tab walking card, Log day
editor) and a Minutes field on one-offs. DB v13 adds `walkMinutes` and `briskStepMinutes`;
backups carry both. **Timed custom intensity labels** renamed Light / Moderate / Hard to
Easy / Moderate / Vigorous (same METs, so calories and XP are unchanged).
**XP, levels, completion, achievements and the 10,000-step ring are unchanged.**

## v0.6.8 - 2026-11-16
**Activity is paid once; food is scored against maintenance.** Diet XP was
`(BMR + activity burn) - eaten`, so every burned calorie paid twice: once as activity XP and
again as "deficit" (three times on a past day under the burn target, since it also shrank the
shortfall). Diet XP is now `maintenance - eaten`, where maintenance = BMR x 1.07
(`Calories.MAINTENANCE_FACTOR`; about 2,000 kcal at 210 lb, age 47). Eating at maintenance, a
past day breaks even at half a full day's burn. **Levels drop on install** because the whole log
is replayed: the Nov 16 backup goes from about level 20 to about level 11.
**Energy tab:** the card used to read "Calories burned / resting / activity / Deficit (net)". It
now reads "Maintenance / Calories consumed / Under or Over maintenance / Activity burned today",
so the bottom line is the same number the day's diet XP uses. Full reasoning in
`XP Simplification Spec.md` (v0.6.8 amendment).

## v0.6.7 - 2026-09-30
**Hero Steps ring counts logged walking too.** It used to show only Health Connect steps. It now
adds hand-logged walking miles at 2,000 steps/mi, and the miles line under it is the full walked
total. Display only: scoring and XP are unchanged.

## v0.6.6 - 2026-09-30
**Completion percent rounds down.** The Log and Hero labels used to round, so a 99.83% day
(Sep 7) read "100%" while its color, and the 100% badges, correctly treated it as short. Now it
reads 99%. **Rank & title dialog lists every title:** it used to show only the 8 rank levels, so
Breath Adept (15), Iron Will (25), Crimson Resolve's real start (30, not 35) and Beyond Limits (40)
were missing. It now shows all 12 breakpoints.

## v0.6.5 — 2026-08-11
**No behavior change.** Version-only bump so the delivered APK carries a fresh `versionCode`
(48 → 49) and installs over whatever is on the phone. Everything in it shipped in v0.6.2–v0.6.4;
the only code touched since was a stale comment in `Progression.kt` and the docs catch-up.

## v0.6.4 — 2026-08-11
**A skipped day now costs a full day's work.** The daily burn target was ~25% of BMR — **475**
at 208 lb — while the Cardio goal alone was **566** and a full six-goal day burned **~722**. So
skipping a day cost 66% of what a day was designed to earn, and 4.2 walked miles with no lifts
(21% completion) already cleared the whole penalty. The target is now defined from the goals
themselves: `7.65 kcal/kg` = the 5-mile cardio goal (6.0) plus 500 reps (1.65). **475 → 722**
at 208 lb, 450 → 612 at the 80 kg default. Skip a day then have a perfect day and you now net
exactly zero.

It is floored rather than rounded, so a 100% day always clears it instead of owing a stray
calorie, and it keys off body weight alone because every goal in the model is weight-scaled —
that is what makes the match exact.

**One number, three jobs.** The same target drives the Hero **Burn** ring, the daily burn
quest, and the penalty. Leaving the ring at 475 while the penalty moved would have recreated
the exact mismatch this fixes, so they all move together. The Burn ring and the burn quest are
correspondingly harder.

**This re-scores history**, like every scoring change — XP is replayed from the log, never
stored. Every past day that fell short of the old target now falls further short, so total XP
and level drop. Nothing about completion %, stats, or the calorie model changed.

## v0.6.3 — 2026-08-11
**The XP-loss warning is always on the Train tab.** It used to appear only when you already
had a trailing gap, so the one time it mattered most (before you skip a day) it was invisible.
With no gap it now states the rule and says you're current; with a gap the numbers are exactly
what they were, still counting only the live trailing gap and not locked-in past decay.

**The journal is gone.** The free-text note is removed from the Train tab and from the Log
tab's day editor. Never used once, and it was the same write-only problem that retired mood
tracking in v0.2.2. The two note badges (Field Notes, Dear Diary) went with it: **84 trophies
→ 82**, and the "Journal" achievement category is renamed **Milestones** for the two badges
left in it (Beyond the Sheet, The Collector), neither of which was ever about notes.

The `notes` database column and its backup/export field are deliberately kept, so a backup
written before this version still restores cleanly. Notes already saved are simply not shown.
Nothing else about scoring, XP, or stats changed.

*Checked, not changed:* ENDURANCE. `END = floor(√(miles × 0.75))`, so 269 walk-equivalent
miles gives √201.75 = 14.2 → **14**, and the info dialog's anchors (1 point at 1.3 mi, 10 at
133 mi) are both right. It is a square-root curve: doubling the miles multiplies the stat by
√2, not by 2.

## v0.6.2 — 2026-08-11
**Cardio is now worth 25% of the day, each lift 15%.** The six goals were an equal sixth
(16.7%) apiece, which ignored that they are wildly unequal work: filling cardio (walking 5
miles) burns ~544 kcal at 90 kg while filling one 100-rep lift burns ~30, an 18:1 gap that
holds at any body weight. So a day of every lift and no cardio read **83%** and now reads
**75%**; a 5-mile walk with no lifts read **17%** and now reads **25%**. The weights still
sum to 1.0, so a full day is still exactly 100%, and every goal is still uncapped.

Not weighted strictly by burn (that would be 78% cardio / 4.3% per lift), because XP already
pays the full 18:1 — XP is pure calories. Completion is the balance meter, not a second XP
bar. The five lifts stay equal to each other since the burn model charges every rep the same
rate regardless of exercise.

**This re-scores history.** Completion is replayed from the log, never stored, so past days
move too: Log calendar colors shift, and a perfect-day streak now needs cardio to carry a
quarter of the day rather than a sixth. Nothing about XP, levels, stats, or the calorie model
changed. Details in `Scoring Model.md` §1.

## v0.6.1 — 2026-08-11
**Log calendar colors now match the Discipline bar.** The cyan "good day" tile was awarded at
**60%**; it now needs **80%**, the same completion that earns a Discipline point, so the color
means something. The dark-purple "partial" tile started at anything above **0%**, which meant
every single day (one step is enough); it now starts at **20%**, and days below that show the
empty gray tile. Legend labels updated: "none" → "<20%", "60%+" → "80%+". Display only — no
scoring, XP, or stat math changed.

## v0.6.0 — 2026-08-06
**Whole toolchain to latest stable.** Gradle 8.14.3 → 9.7.0, AGP 8.13.2 → **9.3.1** (a major
version), Kotlin 2.3.21 → 2.4.10, KSP 2.3.9 → 2.3.11, core-ktx 1.18.0 → 1.19.0, lifecycle
2.10.0 → 2.11.0, and `compileSdk` 36 → 37 (platform android-37.1), which is what the two
AndroidX bumps require.

AGP 9 has **Kotlin support built in**: applying `org.jetbrains.kotlin.android` now fails the
build outright, so that plugin is gone from both build files. The Compose compiler plugin
stays and is what pins the Kotlin version AGP compiles with.

`targetSdk` deliberately stays at **36**. Raising it opts the app into new OS behaviors and
wants testing on an API 37 device; that is an app-behavior decision, not a library update.

Everything else was already current stable — Room 2.8.4, Compose BOM 2026.06.01, activity
1.13.0, navigation 2.9.8, datastore 1.2.1, browser 1.10.0, work 2.11.2, health-connect 1.1.0.
Several of those have newer **pre-release** lines that a "latest version" query will report;
they are skipped on purpose.

Lint cleanup rode along: warnings 24 → 3. The `modifier` parameter now sits first-optional on
all four screens, bitmap drawables moved to `drawable-nodpi`, and the two test dependencies
moved into the version catalog. The three left are a deliberate `targetSdk` gap, a launcher
icon that fills its square (needs new artwork), and a `mipmap-anydpi-v26` folder that lint
says to rename — **do not**: dropping the `-v26` qualifier makes AAPT fail to resolve
`mipmap/ic_launcher` and breaks the build.

## v0.5.2 — 2026-08-06
Docs sweep for the cardio rework plus a QA pass: new `Scoring Model.md` and this changelog,
superseded banners on the design docs, first-ever tests for backup **restore** (org.json on
the test classpath), and a lint error fixed in the Calendar month header.

## v0.5.1 — 2026-08-06
**ENDURANCE counts every kind of cardio, not just walking.**
END was lifetime walked miles, so an hour on a bike built none of it. It now reads lifetime
cardio as walk-equivalent miles, the same currency the Cardio goal uses. Formula and scale
unchanged (`sqrt(miles × 0.75)`), and a walking-only log feeds it the identical input, so no
existing character moved (verified: 269 walked miles, 269 walk-equivalent, END 14 either way).
Walking keeps its own identity: lifetime walked miles, walk streaks, and walking achievements
still read walking only. Hero screen now shows both totals.

## v0.5.0 — 2026-08-06
**Cardio is a calorie goal, not a mile goal.** See `Scoring Model.md` §2.
Five walked miles is ~544 kcal at 90.7 kg; five cycled is ~204. The old `walkMiles / 5` paid
them the same, and bike/swim minutes moved the goal by zero. The sixth of completion is now
non-strength calories over what walking 5 miles burns (6 kcal per kg), so every kind of cardio
counts for what it burns and walking 5 miles still fills it exactly at any body weight.
Verified against the real 67-day log: zero days changed.
A Cardio custom now carries how it is measured (distance at walk/run/bike pace, or minutes at
light/moderate/hard), fixing a v0.4.2 bug where its miles burned at the walking rate whatever
the exercise was. `Progression.completion` now takes a Profile. Room v12, backup schema 5.

## v0.4.2 — 2026-08-06
**Custom exercises pick a training category.** The goal picker was five per-slot options; it
is now the four categories the Train tab shows plus extra-only. Upper and Lower cover two
100-rep slots each, so an assigned exercise's reps split across the pair. Old assignments fold
in (PUSH/CURLS → Upper Body, SQUATS/CALF_RAISES → Lower Body). Room v11, backup schema 4.

## v0.4.1 — 2026-08-05
Goal controls drawn as buttons rather than text links.

## v0.4.0 — 2026-08-05
**Custom exercises can fill a daily goal**, instead of only earning calories. Credit is
resolved at read time, so re-pointing one re-scores its whole history. Backup schema 3.

## v0.3.9 — 2026-07-28
Attribute bars share one scale, topped by the best stat.

## v0.3.8 — 2026-07-27
**ENDURANCE rebalanced: `sqrt(miles × 0.75)`, was `× 4`.**

## v0.3.7 — 2026-07-23
**DISCIPLINE scores 1 point per 80% day, was 1.5.**

## v0.3.6 — 2026-07-21
Emulator and target moved to Android 16 (API 36). QA pass.

## v0.3.4-0.3.5 — 2026-07-17
**Walking counts step-tracked miles everywhere** — achievements, END, lifetime miles,
quick-log — not just manually logged ones. An all-steps day used to earn no walking
achievement. CSV export gained `steps,totalmiles`.

## v0.3.3 — 2026-07-12
Attributes info modal; lifetime reps count all five exercises.

## v0.3.1-0.3.2 — 2026-07-06 → 07-12
Toolchain upgrade (SDK 36, current stable stack); Train tab layout fixes.

## v0.2.4 — 2026-07-06
Train tab: section headers own the group names; per-exercise form videos.

## v0.2.2 — 2026-07-05
**Daily mood tracking removed** — logged with nothing ever reading it back.

## v0.2.1 — 2026-07-05
Intake carry-forward restored: the last entered calorie figure stays in effect until changed.

## v0.2.0 — 2026-07-05
**XP simplification.** `dayXp = burn − target-shortfall + uncapped diet`. Every multiplier
deleted; quests and achievements pay no XP and are badges only. See
`XP Simplification Spec.md`. Docs swept to match in the same session.

## v0.1.20-0.1.21 — 2026-07-04
Per-day scoring, fasting day support (caloriesConsumed sentinel -1 vs 0), completion tier
colors (gold = 100%, cyan = 60%+).

## v0.1.14 — 2026-06-29
Flexible one-offs, Sunday-first weeks, rank tiers, unified typography.

## v0.1.9 — 2026-06-22
**All activity calories unified on one gross, body-weight-scaled MET model.** Gross rather
than net was a deliberate call, to match what Google Fit and a treadmill report.

## v0.1.3-0.1.7 — 2026-06-18
Passive activity tracking via Health Connect; walking redesign.

## v0.1.0-0.1.2 — 2026-06
Initial build: journal, custom exercises, achievements, splash and branding, calorie-based XP,
one-off and cardio activities, collapsible Train tab, burn goals. Version policy established
(bump versionCode +1 and versionName on every delivered build).
