# Screens (CURRENT, v0.6.13)

What each tab shows as built, read from the code on 2026-12-09. Why things are this way is in
`Decisions.md`; the math is in `Scoring Model.md` and `XP Simplification Spec.md`.

Bottom nav, left to right: **Hero, Train, Trophies, Log, Energy**. Launch opens a tap-to-enter
title screen, then Hero.

---

## Hero ("ASCENDANT / Progress sheet")

1. **Portrait** with a rank-colored frame, rank letter and "RANK x · LV n".
2. **Rings** beside it:
   - **Goals**: today's completion % (rounded down), with today's XP under it.
   - **All burn**: today's activity kcal against the daily burn target (the same number as
     the skipped-day cost and the daily burn quest).
   - **Steps**: shown when there are steps; Health Connect steps plus logged walking at
     2,000 steps a mile.
3. **Choose your character**: Portrait 1 to 4.
4. **Level n**, title (tap the info icon for the rank and title tiers), total XP and
   "(-n for skipped days)" when skipped days have cost XP, then the level progress bar.
5. **Attributes** (tap the info icon for how each grows): Strength, Endurance, Agility,
   Discipline, Consistency, on one shared scale.
6. **Records**: current and longest strength streak, activity streak, days trained (days with
   any activity), lifetime strength reps (all five lifts), lifetime miles walked, lifetime
   cardio (walk-equivalent miles).
7. **About** (the two links), then **Backup & Export**: Export spreadsheet (CSV), Export full
   backup (JSON), Restore backup. Restore asks first, then merges: the backup's days replace the same days, and
   nothing else on the phone is deleted.

## Train ("Training", title under it)

1. Rank badge, level progress bar, then the **XP-loss warning** (always shown): "Skipped days
   cost XP" and one line, "5 skipped days: −3,675 XP" (or "You're current"). Its ⓘ explains
   the cost of a skipped or partial day.
2. Streak chips: Strength, Activity, Perfect.
3. **Daily Quests** and **Weekly Quests** (collapsible). Badges only, no XP.
4. **Today's Training** (ⓘ: how a day is scored), four collapsible sections, collapsed by default, each with its total:
   - **Upper Body** (x / 200): **Push-ups** (x / 100; Pushups and its variants all count) and
     **Curls** (x / 100), then your customs counting toward Upper Body.
   - **Core** (x / 100): Leg Lifts and variants, then customs counting toward Core.
   - **Lower Body** (x / 200): Squats and Calf Raises, then customs.
   - **Cardio** (x / target kcal): Walking (tracked steps plus treadmill/manual miles,
     optional time), Bike and Swim minutes (kcal shown once minutes are entered), cardio
     customs.
   - Every exercise: Videos, +10, -10, a typed entry with Add, and Reset (an "Undo" bar
     shows for 8 seconds after). Customs add a pin marker and a **Counts toward: x** chip that
     opens the category picker (Done or Cancel).
5. **Extra Work**: customs that count toward nothing, plus today's **One-off** activities
   (name, reps, distance, minutes, calories; optional pin as a daily option).
6. **Quick-Log Full Day** (asks first; sets each lift to 100 and tops walking up to 5 miles),
   then **Reset Today** (asks first).

## Trophies ("Trophies", "n / 82 unlocked")

Grouped by category. Every achievement shows its name and rarity on one line, then its
requirement and a full-width progress bar; earned ones show "✓ EARNED". Nothing is hidden.

## Log ("Workout Log", "n days recorded · tap any day to view or fix it")

1. **Month calendar**, Sunday first. Tile color = completion (gold 100%+, cyan 80%+, purple
   20-79%, dark gray under 20%, darker fill for days with no record). Legend below.
2. **"<Month> stats"**: Lowest week and Highest week (finished Sun-Sat weeks), or "Only
   finished week" when there is one, then the month total. Each card:
   - **Cardio**: App goal (kcal a day vs the cardio goal), then Doctor (minutes vs 150 a week).
   - **Strength**: Reps per lifting day (vs 500), then Full-body days (vs 2 a week).
   - Doctor rows read under / meeting / over (strength has no "over").
3. **Recent**: Last 7 days (the 7 finished days before today), same card.
4. The stats heading's ⓘ explains App goal, Doctor, a full-body day (30+ reps each of upper
   body, lower body and core) and Sun-Sat weeks. No captions under the cards.
5. **Day editor** (tap a day): date ("Fri, Dec 5"), completion and XP (a past day with no
   record shows its cost, "−735 XP (skipped day)"); then Train's groups with their totals:
   Upper Body (Push-ups and Curls), Core, Lower Body, Cardio, each with its custom exercises,
   using Train's controls (+10, −10, typed amount, Add; minutes in 15s); Energy (calories
   burned, doctor minutes, weigh-in, intake); one-offs for that day; extra-only
   customs; **Reset this day** (asks first), **Undo changes**, **Done**. Every tap saves as you
   go.

Today is left out of the stats until it is over; the calendar tile shows today live.

## Energy ("Energy Balance")

1. **Maintenance card**: Maintenance, Intake, Under by / Over by / At maintenance, Food XP.
   The title's ⓘ explains maintenance (resting burn shown there, plus 7%), food XP, and 0 =
   fasted. Activity burn is not on this card (it's Hero's burn ring).
2. **Profile form**: Imperial / Metric toggle, sex, age, height, weight, goal weight, Intake
   today (kcal; 0 = fasted; carries forward from the last entry), Save.
3. **Weight Goal**: start, now, goal, progress, "Set current weight as new start".
4. **Sync steps & activity** (Health Connect toggle).
5. **Daily reminder** toggle: fires at UTC midnight, shown as local time.
