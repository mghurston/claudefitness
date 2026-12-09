package com.mhurston.ascendant.domain

/**
 * The adult activity guideline doctors quote (Kaiser Permanente / CDC Physical Activity
 * Guidelines): 150-300 minutes a week of moderate cardio, where a vigorous minute counts as
 * two, plus muscle-strengthening on 2 or more days. Display only: nothing here feeds XP,
 * completion, stats or achievements, which stay pure calories.
 *
 * Intensity follows the guideline's own MET bands: under 3 is light and does not count,
 * 3 up to 6 is moderate (x1), 6 and up is vigorous (x2). The same rules apply to every user;
 * there is no personal pace setting.
 */
object Guideline {

    const val MIN_MINUTES = 150.0
    const val MAX_MINUTES = 300.0
    const val STRENGTH_DAYS = 2.0

    /** Research cutoff for moderate-intensity walking: about 100 steps a minute, for most
     *  adults regardless of height. Phone step minutes at or above it count as moderate. */
    const val BRISK_STEPS_PER_MINUTE = 100

    const val MODERATE_MET = 3.0
    const val VIGOROUS_MET = 6.0

    /** Typical paces for turning a distance into minutes when no time was entered. */
    const val WALK_MIN_PER_MILE = 20.0   // 3 mph, the standard moderate walk
    const val RUN_MIN_PER_MILE = 10.0    // 6 mph
    const val BIKE_MIN_PER_MILE = 5.0    // 12 mph

    /** Walking this fast or faster is vigorous (Compendium: 4.5 mph is about 7 MET). */
    const val VIGOROUS_WALK_MPH = 4.5

    /** Guideline weight for a minute at [met]: 0 light, 1 moderate, 2 vigorous. */
    fun multiplier(met: Double): Double = when {
        met >= VIGOROUS_MET -> 2.0
        met >= MODERATE_MET -> 1.0
        else -> 0.0
    }

    /** Minutes for typed-in walking miles: the real minutes when entered (doubled at a
     *  vigorous 4.5+ mph), otherwise the miles at a 3 mph moderate pace. */
    fun walkMinutes(miles: Double, minutes: Int): Double {
        if (minutes > 0) {
            val mph = if (miles > 0.0) miles / (minutes / 60.0) else 0.0
            return minutes * if (mph >= VIGOROUS_WALK_MPH) 2.0 else 1.0
        }
        return miles.coerceAtLeast(0.0) * WALK_MIN_PER_MILE
    }

    /** Minutes for a distance at a cardio rate (walking / running / cycling pace). Running is
     *  always vigorous, so it counts double. Cycling counts once: the guideline only calls it
     *  vigorous at 10+ mph, and a logged distance alone doesn't say how hard it was. */
    fun distanceMinutes(miles: Double, rate: CardioRate): Double {
        val m = miles.coerceAtLeast(0.0)
        return when (rate) {
            CardioRate.WALK -> m * WALK_MIN_PER_MILE
            CardioRate.RUN -> m * RUN_MIN_PER_MILE * 2.0
            CardioRate.BIKE -> m * BIKE_MIN_PER_MILE
        }
    }

    /** Guideline weight for a timed custom (elliptical, a class). Goes by the label the user
     *  picked rather than the MET behind it, so "Moderate" always counts once and only
     *  "Vigorous" counts double. */
    fun intensityMultiplier(i: CardioIntensity): Double = when (i) {
        CardioIntensity.LIGHT, CardioIntensity.MODERATE -> 1.0
        CardioIntensity.HARD -> 2.0
    }

    /** Guideline minutes for one pinned Cardio custom's logged amount (miles or minutes). */
    fun customMinutes(ex: CustomExercise, amount: Double): Double = when (ex.cardioMode) {
        CardioMode.DISTANCE -> distanceMinutes(amount, ex.cardioRate)
        CardioMode.MINUTES -> amount.coerceAtLeast(0.0) * intensityMultiplier(ex.cardioIntensity)
    }

    /**
     * Guideline minutes for a one-off. With minutes entered, its intensity comes from its own
     * calories per minute (as a MET at the day's weight). With only a distance, the typical
     * pace for its activity is used. With neither, its calories are counted as the minutes of
     * moderate walking that burn the same.
     */
    fun oneOffMinutes(o: OneOff, weightKg: Double): Double {
        if (weightKg <= 0.0) return 0.0
        if (o.minutes > 0) {
            val met = o.kcal / o.minutes.toDouble() / (3.5 * weightKg / 200.0)
            return o.minutes * multiplier(met)
        }
        if (o.distanceMi > 0.0) {
            val rate = when (DistanceActivity.forId(o.activityId)) {
                DistanceActivity.WALK -> CardioRate.WALK
                DistanceActivity.RUN -> CardioRate.RUN
                DistanceActivity.BIKE -> CardioRate.BIKE
            }
            return distanceMinutes(o.distanceMi, rate)
        }
        val walkKcalPerMin = Calories.walkKcal(weightKg, 1.0) / WALK_MIN_PER_MILE
        return if (walkKcalPerMin <= 0.0) 0.0 else o.kcal.coerceAtLeast(0) / walkKcalPerMin
    }

    /**
     * A day's guideline minutes (moderate-equivalent, vigorous already doubled):
     * brisk phone-step minutes + typed-in walking + bike/swim minutes + Cardio customs +
     * one-offs. Light activity earns its calories and XP elsewhere but adds nothing here.
     */
    fun minutes(p: Profile, day: DayData): Double {
        val wt = Calories.weightFor(p, day)
        // Built-in bike and swim minutes count once. Their METs (8 and 7) are what they burn at
        // a steady effort, but easy pedaling or casual swimming is only moderate, and a minute
        // count can't tell the two apart, so the app doesn't assume vigorous.
        val builtIn = day.cardioMinutes.values.sumOf { it.coerceAtLeast(0) }.toDouble()
        return day.briskStepMinutes.coerceAtLeast(0) +
            walkMinutes(day.miles, day.walkMinutes) +
            builtIn +
            day.customCardioMinutes +
            day.oneOffs.sumOf { oneOffMinutes(it, wt) }
    }

    fun cardioStatus(minutesPerWeek: Double): GuidelineStatus = when {
        minutesPerWeek < MIN_MINUTES -> GuidelineStatus.UNDER
        minutesPerWeek <= MAX_MINUTES -> GuidelineStatus.MEETING
        else -> GuidelineStatus.OVER
    }

    /** Reps a body region needs for a day to count as a guideline strength day: about 2-3
     *  real sets of a bodyweight move. The app has no weight, sets or effort to go on, so
     *  this floor is its stand-in for "worked to the point another rep is hard". */
    const val STRENGTH_DAY_MIN_REPS = 30

    /**
     * The guideline asks for strength work on all major muscle groups, so a day counts only
     * when upper body (push + curls), lower body (squats + calf raises) and core (leg lifts)
     * each got [STRENGTH_DAY_MIN_REPS] or more. Customs pointed at a category are already
     * folded into those columns; "Extra only" customs fill no region and don't count.
     */
    fun isStrengthDay(day: DayData): Boolean =
        day.pushups + day.curls >= STRENGTH_DAY_MIN_REPS &&
            day.squats + day.calfRaises >= STRENGTH_DAY_MIN_REPS &&
            day.legLifts >= STRENGTH_DAY_MIN_REPS

    /** The guideline is "2 or more days", so there is no over: any count from 2 up meets it. */
    fun strengthStatus(daysPerWeek: Double): GuidelineStatus =
        if (daysPerWeek < STRENGTH_DAYS - 1e-9) GuidelineStatus.UNDER else GuidelineStatus.MEETING
}

enum class GuidelineStatus { UNDER, MEETING, OVER }
