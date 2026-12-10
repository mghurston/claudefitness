# Scoring Model (CURRENT)

**Authoritative for daily completion, the Cardio goal, custom-exercise categories, and the
five attributes, as shipped in v0.6.2 (2026-08-11), plus the Log tab stats and doctor guideline
(§8, v0.6.9 to v0.6.12, 2026-12).** Updated 2026-12-09. Where a design doc in this folder
disagrees, this file wins. Decisions behind these rules: `Decisions.md`. XP itself is specified in `XP Simplification Spec.md`, which this
does not change.

Every number here is resolved when the log is replayed, never stored per day. Re-pointing an
exercise or correcting a weigh-in re-scores the whole history on the spot.

---

## 1. Daily completion: six goals, cardio worth more

```
completion = ( pushups/100 + squats/100 + legLifts/100
             + calfRaises/100 + curls/100 ) × 0.15
             + cardioFraction × 0.25
```

The six weights sum to exactly 1.0, so a full day still reads 100%.

Uncapped: a 200-rep day scores 2.0 for that slot and the day can exceed 100%.

**Why cardio is 25% and each lift 15% (v0.6.2).** The six goals are not equal work. Filling
cardio (walking 5 miles) burns ~544 kcal at 90 kg; filling one 100-rep lift burns ~30. That is
18:1, and it holds at any body weight because both sides scale with kg. Under six equal sixths
a day of every lift and no cardio read 83% while a 5-mile walk with no lifts read 17%, which is
backwards from what the two days cost. They now read **75%** and **25%**.

Weighting strictly by burn would put cardio at 78% and each lift at 4.3% — that is not a
balance meter any more, it is the XP bar, which already pays the full 18:1 (XP is pure
calories). Completion answers "did you train all six domains today", so cardio gets a bigger
share, not a burn-proportional one. The lifts stay equal to each other because the burn model
charges every rep the same rate, so there is nothing to tell a push-up and a calf raise apart.

Constants: `Progression.LIFT_WEIGHT` / `CARDIO_WEIGHT`.

The five rep slots read the totals *after* category credit (see §3). The sixth used to be
`walkMiles / 5`. Since v0.5.0 it is calories:

```
cardioFraction = cardioKcal / cardioTarget
```

`Progression.completion(day, profile)` takes the profile because two of the calorie sources
below are absolute numbers rather than body-weight-scaled ones.

## 2. The Cardio goal is calories

A mile is not a unit of effort. At 90.7 kg (200 lb), five walked miles is ~544 kcal and five
cycled is ~204. Scoring both as "5 mi" paid the second one the same for less than half the
work, while bike and swim minutes earned XP and moved the goal by nothing at all.

| | |
|---|---|
| **Target** | `walkKcal(weight, 5 mi)` = `1.2 × weight × 5` = **6.0 kcal per kg** (544 at 90.7 kg) |
| **Counts** | Everything the day burned that was not strength reps: walking, tracked steps, bike/swim minutes, Cardio-assigned customs, one-off activities |
| **Excluded** | Reps of any kind. They already have five goals; counting them here would pay them twice |

Because the target is what the 5-mile walking goal burns, **walking 5 miles fills the ring
exactly, at any body weight, forever**. A walking-only log still fills exactly the same
*fraction of the cardio goal* it did under the old miles formula; what that fraction is worth
in the day changed in v0.6.2 (0.25 rather than 1/6), which is why the `completionParity_*`
tests in `ProgressionTest` carry reweighted expected values from v0.6.2 on. The cardio term
itself is untouched.

Implementation: `Calories.cardioKcal` / `cardioTarget` / `cardioFraction`.

## 3. Custom exercises fill a training category

A pinned custom exercise points at one of the four categories the Train tab shows, or at
nothing (`ExerciseGoal.NONE` = calories only, the original behavior).

| Category | Slots it covers | What an assigned exercise contributes |
|---|---|---|
| Upper Body | Push-ups + Curls (200 reps) | reps split evenly across the pair, odd rep to the first |
| Core | Leg Lifts (100 reps) | the full rep count |
| Lower Body | Squats + Calf Raises (200 reps) | reps split evenly across the pair |
| Cardio | the calorie goal above | its distance or time, converted to calories (§4) |

100 reps is therefore 15% of the day in any rep category: a two-slot category is worth 200
reps, so 100 fills half of each of its two slots. Which category you point a custom at never
changes what its reps pay.

Credited reps move out of `DayData.customReps` and into the rep columns, so their calories are
counted exactly once (the per-rep burn is the same either way). Reps left on an exercise that
has since been re-pointed at Cardio stay burn-only rather than vanishing.

Older per-slot goals still resolve: `PUSH`/`CURLS` read as Upper Body, `SQUATS`/`CALF_RAISES`
as Lower Body, in both stored definitions and schema-3 backups.

## 4. A Cardio custom carries how it is measured

Set on the exercise, in the goal picker. Rowing is not cycling is not walking, so the exercise
says what a unit of it is worth:

| Mode | Logged in | Setting | Rate |
|---|---|---|---|
| DISTANCE | miles | Walking pace | 1.2 kcal/kg/mi |
| | | Running pace | 1.6 kcal/kg/mi |
| | | Cycling pace | 0.45 kcal/kg/mi |
| MINUTES | minutes | Easy / Moderate / Vigorous (renamed from Light / Moderate / Hard in v0.6.9) | MET 4 / 6 / 9, burned as `MET × 3.5 × kg / 200` per minute |

Its work is converted to **walk-equivalent miles** — the miles of walking that burn the same —
and lands in `DayData.cardioEquivMiles`. Body weight cancels out of both conversions, so the
ratio is fixed and history never depends on today's weigh-in.

`cardioEquivMiles` is deliberately **not** part of `walkMiles`. A cycled mile is not a walked
one: it must never touch the walking achievements, walk streaks, lifetime walked miles, or the
Hero "Lifetime miles walked" row.

## 5. Attributes as shipped

Supersedes the table in `Leveling System.md` §5.

| Stat | Built from | Formula |
|---|---|---|
| STRENGTH | Push-ups + Squats + Curls, lifetime | `floor(sqrt(reps / 50))` |
| ENDURANCE | **All cardio**, lifetime, as walk-equivalent miles | `floor(sqrt(miles × 0.75))` |
| AGILITY | Leg Lifts + Calf Raises, lifetime | `floor(sqrt(reps / 60))` |
| DISCIPLINE | Days at or above 80% completion | `days` (1 point per day) |
| CONSISTENCY | Strength streaks | `longest + current / 2` |

ENDURANCE changed in v0.5.1. It was lifetime walked miles, so an hour on a bike built no
endurance at all. It now reads `CharacterState.enduranceMiles`, the same walk-equivalent
currency the Cardio goal uses, which for a walking-only log is identical to walked miles — no
existing character moved. The Hero screen shows both totals so the input is never a mystery.

The v0.3.7 (DISCIPLINE) and v0.3.8 (ENDURANCE ×0.75, was ×4) rebalances are also reflected
here; the older multipliers in `Leveling System.md` are design history.

## 6. Storage

Resolved at read time from the day row plus the exercise definitions, never denormalized.

| Where | What |
|---|---|
| `workout_day.customReps` | `"id:reps"` — rep customs (any category, or none) |
| `workout_day.customDistance` | `"id:hundredthsOfAMile"` — DISTANCE-mode cardio customs |
| `workout_day.customMinutes` | `"id:minutes"` — MINUTES-mode cardio customs |
| `workout_day.cardioMinutes` | `"id:minutes"` — the built-in Bike (MET 8) and Swim (MET 7) |
| DataStore `custom_exercises` | `id<\|>name<\|>archived<\|>GOAL<\|>MODE<\|>RATE<\|>INTENSITY` |

Room schema **v13**. v11 added `customDistance`, v12 added `customMinutes`, v13 (v0.6.9) added
`walkMinutes` and `briskStepMinutes`; all are plain `ADD COLUMN` migrations, so no logged day
is ever rewritten.

Backup schema **5**. Days carry `customDistance`, `customMinutes`, `walkMinutes` and
`briskStepMinutes`; custom exercises carry
`goal`, `cardioMode`, `cardioRate`, `cardioIntensity`. Every field is optional on restore and
falls back to its default, so schema 1-4 backups restore with their meaning intact.

CSV export appends `cardiokcal,cardiotarget` after `totalmiles`, since the cardio goal of
completion is no longer readable from the miles column.

## 7. Invariants to keep

- Walking 5 miles = exactly 1.0 cardio, at every body weight. If a change breaks
  `completionParity_*`, it broke this.
- `cardioEquivMiles` never enters `walkMiles`, lifetime walked miles, or walking achievements.
- Reps never count toward Cardio; cardio never counts toward STR or AGI.
- Assigning a custom to a category changes completion and stats but **never** the day's
  calories or XP — the same work burns the same either way.
- No multipliers or bonus layers anywhere. See `XP Simplification Spec.md`; every prior "small
  bonus" was deliberately removed.

## 8. Log tab stats and the doctor guideline (v0.6.9 to v0.6.12)

Display only. None of this changes XP, completion or achievements. Code: `domain/LogStats.kt`,
`domain/Guideline.kt`.

**Periods.** Lowest and Highest week are the month's finished Sunday-to-Saturday weeks, ranked
by average completion (one finished week shows once, as "Only finished week"). Last 7 days is
the 7 finished days before today, in its own "Recent" section that ignores calendar paging.
The month total runs through yesterday. Today and days before the first logged day are left
out.

**Cardio rows.** App goal: average cardio kcal a day vs the average cardio goal. Doctor:
guideline minutes vs 150 a week (Kaiser / CDC: 150 to 300 moderate minutes, vigorous counts
double). Under below 150, meeting 150 to 300, over above 300. Weeks show the week's total;
the month and Last 7 days scale to a week.

**Guideline minutes** (`Guideline.minutes`), the same rules for every user:

| Source | Minutes |
|---|---|
| Health Connect steps | minutes at 100+ steps a minute (`briskStepMinutes`) |
| Typed-in walking | the entered time, doubled at 4.5+ mph; with no time, the miles at 3 mph |
| Bike, swim | the minutes, counted once (effort unknown) |
| Distance customs | at the pace's typical speed; running counts double, cycling once |
| Timed customs | by label: Easy and Moderate once, Vigorous double |
| One-offs | entered minutes, else distance, else calories as a MET |
| Light activity (under 3 MET) | earns XP, adds no minutes |

**Strength rows.** App goal: reps per lifting day (strength reps averaged over days with any
strength reps) vs 500. Doctor: full-body days vs 2 a week. A **full-body day**
(`Guideline.isStrengthDay`) has 30+ reps in each of upper body (push-ups + curls), lower body
(squats + calf raises) and core, after custom-exercise credit. "Extra only" customs fill no
region. Under below 2, meeting at 2 or more (no "over"). Weeks show a whole number; the month
and Last 7 days show one decimal.

**Order and wording.** Every card shows Cardio then Strength, each as app goal then doctor, in
the same units on every card (kcal a day, reps per lifting day, a week). The full-body
definition appears once, under the Last 7 days card.

