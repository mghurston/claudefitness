# Decisions (CURRENT)

Every product decision Michael made, with the date and his words where we have them. Built
2026-12-09 from the changelog, the saved session notes (June to August 2026) and the full chat
logs (Nov 16 to Dec 9, 2026).

**Use this before judging any feedback, bug report or review finding.** If the finding argues
against something listed here, the behavior is intended: drop the finding, or raise it as
"you decided X on <date>; here is a reason to revisit" only if there is new information.
Shipped behavior per screen is in `Screens.md`; the math is in `Scoring Model.md` and
`XP Simplification Spec.md`.

---

## 1. Who the app is for

| Decision | When | Notes |
|---|---|---|
| Single user, Android only, offline, no backend, no Play Store | 2026-06-13 | Personal sideload. Debug APK, uploaded to Google Drive by him. No release keystore by design. |
| It must work for other people too | 2026-12-06 | "this all seems very specific to me and I want this to be able to be used by others." Rules are the same for every user; nothing is tuned to his own walking habits. |
| Each phone is its own profile; a fresh install starts empty at Level 1 / Rank E | 2026-06-13 | Seeding was disabled. His wife may use it on her own phone. |
| Imperial units by default (lb, ft/in), metric toggle | 2026-06-13 | Storage stays metric. |
| Four portraits with neutral labels | 2026-06-13 | He asked for neutral names, not race- or gender-based ones. Shipped as "Portrait 1" to "Portrait 4". Art is original, JoJo-inspired (he knows the style; generic anime looked wrong). |
| Hero is the first tab; a tap-to-enter title screen on launch; "ASCENDANT / Progress sheet" heading on Hero | 2026-06-13/14 | |
| Borrowed franchise terms renamed (Aura Wielder, Breath Adept, National-Class, Hundred-Day Legend, Well-Rounded Warrior) | 2026-07-04 | |
| Every delivered build bumps versionCode +1 and versionName | 2026-06-17 | Sideloads reject an equal or lower versionCode. |

## 2. XP

| Decision | When | His words / reason |
|---|---|---|
| Gain XP when you train, lose it when you don't | Original intent, restated 2026-11-16 | "gain xp as you workout and lose xp when you dont." |
| 1 kcal burned = 1 XP; calories are gross, body-weight scaled (walking about 115 kcal/mi at 96 kg) | 2026-06-22 | Gross, to match Google and a treadmill. Do not switch to net. |
| No multipliers, bonuses, caps or special cases. Quests and achievements pay no XP (badges only) | 2026-07-05 | "stop trying to make more arbitrary rules." Any new XP rule needs his approval first. |
| `dayXp = burn - shortfall + diet` | 2026-07-05 | Spec: `XP Simplification Spec.md`. |
| A skipped day costs exactly what a full day earns (7.65 kcal/kg: the 5-mile cardio goal plus 500 reps) | 2026-08-11 (v0.6.4) | "whatever a full day is designed to earn should be what you lose if nothing was logged." Skip then perfect day nets zero. |
| One number for three jobs: the Hero burn ring goal, the daily burn quest, and the skipped-day cost | 2026-08-11 | So they can never drift apart again. |
| Penalties are permanent | 2026-06-30 | Earn it back, don't get it back. Level can drop and stay dropped. |
| Today is never charged until midnight | 2026-07-04 | |
| Food XP = maintenance - eaten, maintenance = BMR x 1.07; activity is paid once | 2026-11-16 (v0.6.8) | He picked 1.07 over 1.0, 1.1 and 1.2 after replays. Eating at maintenance, half a full day's burn breaks even ("if I do 50% I gain enough to break even"). |
| Food and weight carry forward until changed | 2026-07-05 (v0.2.1) | "when I enter 2k calories today it should show that tomorrow unless I change it, same as if I entered 0." 0 = a logged fast. 2,000 kcal is accurate for him most days. |
| Scoring changes wait for an explicit go-ahead | 2026-11-16 | Agreeing with an idea is not "build it". |

## 3. Daily completion (the Goals ring and calendar colors)

| Decision | When | Notes |
|---|---|---|
| Six goals: push-ups, squats, core, calf raises, curls (100 reps each) and cardio | 2026-08-05 | He kept six slots rather than four equal categories. Train groups them into Upper Body / Core / Lower Body / Cardio for display only. |
| Cardio is 25% of the day, each lift 15%; goals are uncapped | 2026-08-11 (v0.6.2) | The goals are unequal work (5 walked miles burn about 18x one 100-rep lift). |
| Cardio is a calorie goal: what walking 5 miles burns (6 kcal/kg), filled by all non-strength burn | 2026-08-06 (v0.5.0) | A mile is not a unit of effort. The goal moves with body weight. |
| Walking is manual plus step-tracked miles everywhere | 2026-07-17 | |
| The 10,000-step ring stays | 2026-12-06 | "I used to hear people and doctors say to get 10k steps a day." |
| Calendar colors: gold 100%+, cyan 80%+ (the Discipline bar), purple 20-79%, dark gray under 20%; a day with no record gets the darker empty fill | 2026-08-11 (v0.6.1), legend 2026-12-07 | Purple starts at 20% so one stray step is not a "partial" day. |
| Completion percent rounds down | 2026-09-30 | A 99.8% day reads 99%, matching its color. |

## 4. Exercises and logging

| Decision | When | Notes |
|---|---|---|
| Per-exercise controls: +10, -10, a typed entry with Add, and Reset | 2026-06-15 | +25/+100 buttons were removed as redundant with typed entry. |
| Train sections are collapsible and start collapsed | 2026-06 | |
| One-offs log to one day only; pin to make one a daily option | 2026-06 | "running a marathon today shouldn't make it an option every day, but must stay in my data." Customs can be added from the Log too. |
| Custom exercises count toward a category (Upper / Core / Lower / Cardio) or nothing | 2026-08-05/06 | Re-pointing one re-scores every past day it was logged; the picker says so. Upper and Lower split a custom's reps between their two slots. |
| A Cardio custom says how it is measured (distance at a pace, or minutes at an effort) | 2026-08-06 | |
| Bike and swim minutes count once for the doctor guideline; running counts double | 2026-12-06 | Effort on a bike is unknown, so it is not doubled. |
| Typed-in walking time is optional; 4.5+ mph counts double for the guideline | 2026-12-06 | |
| Reset Today and Reset this day ask first; the day editor has Undo changes | 2026-06-13, 2026-12-07 | |
| Quick-Log Full Day and Restore ask first; an exercise's Reset offers Undo instead of a dialog | 2026-12-09 (v0.6.13) | Keeps the controls he chose fast. |
| The day editor uses Train's groups, totals and controls | 2026-12-09 (v0.6.13) | One way to log, wherever you log. |
| Same thing, same name on every screen (Trophies, Doctor, skipped days, full stat names) and plain-word help text | 2026-12-09 (v0.6.13) | |

## 5. Log tab stats

| Decision | When | His words / reason |
|---|---|---|
| Stats under the calendar: lowest week, highest week, last 7 days, month total | 2026-12-05 | He asked for these rows to fill unused space. |
| Weeks run Sunday to Saturday | 2026-12-07 | "weeks are Sunday to Saturday." |
| Last 7 days is its own section and means the last 7 days | 2026-12-07 | "I called it last 7 days as I wanted it to show me last 7 days." |
| Doctor guideline row: 150 minutes of moderate cardio and 2 strength days a week (Kaiser / CDC) | 2026-12-05 | "a quick way to show and answer when my doc asks me if Im meeting the requirements." Under / meeting / over. |
| Light activity earns XP but adds no guideline minutes | 2026-12-06 | He confirmed this. |
| A strength day needs 30+ reps each of upper body, lower body and core | 2026-12-09 | "10 reps of something isn't actually strength training." |
| Every card answers "what I did and why it matters" at a glance: same order everywhere (app goal, then doctor), the same units on every card, one explanatory caption, not repeated | 2026-12-09 | "if I can't answer that with a quick glance then it's wrong." "too much text." |
| Less text: screens show results, not rules. Labels 1 to 3 words with no parentheses; no paragraphs on a screen (explanations go behind an ⓘ dialog); no subtitle that repeats the title; at most one short caption per card. Food intake is called "Intake" | 2026-12-13 (v0.6.15) | "way too much going on here and this seems to be a recurring problem." "Eaten is not a good choice." |
| Calorie surplus / deficit line removed | 2026-12-07 | "seems useless right now." |
| Today is left out of the stats until it is over | 2026-12-07 | |

## 6. Features removed, and why

| Removed | When | Rule it set |
|---|---|---|
| Mood tracking | 2026-07-05 | "I think it's a worthless feature." No logging feature without a way to see it back. |
| Notes journal | 2026-08-11 | Never used once. Same rule. |
| Hidden achievements | 2026-12-09 | "achievements need to be known so you know what to work towards." |

## 7. Lower priority by his call

- Weekly quests: "whatever I don't care so much about that" (2026-12-09).
- Per-rank portrait art, custom-exercise achievements and a system splash screen are optional
  polish, not requested.
