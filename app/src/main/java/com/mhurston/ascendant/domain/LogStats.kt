package com.mhurston.ascendant.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Cardio, strength and calorie totals over a run of calendar days, each against its goal.
 *  Every calendar day in the range counts toward the goal, logged or not, so a skipped day
 *  pulls the average down the same way it does on the calendar. */
data class PeriodStats(
    val start: LocalDate,
    val end: LocalDate,
    val days: Int,
    /** Non-strength calories burned (Calories.cardioKcal), summed. */
    val cardioKcal: Double,
    /** The Cardio goal (5 walked miles' worth of kcal at that day's weight), summed. */
    val cardioGoalKcal: Double,
    /** Reps in the five 100-rep lifts (customs pointed at a lift included), summed. */
    val strengthReps: Int,
    val strengthGoalReps: Int,
    /** Mean daily completion, the same score the calendar cells show. */
    val avgCompletion: Double,
    /** Days with food logged (carried forward counts). Net calories only cover these. */
    val foodDays: Int,
    /** Eaten minus (maintenance + activity burn) over [foodDays]. Negative = deficit. */
    val netKcal: Double,
    /** Doctor-guideline minutes (vigorous counted double). See Guideline.minutes. */
    val guidelineMinutes: Double = 0.0,
    /** Days with any strength reps logged. */
    val strengthDays: Int = 0
) {
    /** Per-week rates for the doctor's guideline. A 7-day period is its own week; a month
     *  is averaged over its weeks. */
    val minutesPerWeek: Double get() = if (days == 0) 0.0 else guidelineMinutes * 7 / days
    val strengthDaysPerWeek: Double get() = if (days == 0) 0.0 else strengthDays * 7.0 / days

    val avgCardioKcal: Double get() = if (days == 0) 0.0 else cardioKcal / days
    val avgCardioGoalKcal: Double get() = if (days == 0) 0.0 else cardioGoalKcal / days
    val avgStrengthReps: Double get() = if (days == 0) 0.0 else strengthReps.toDouble() / days
    val avgStrengthGoalReps: Double get() = if (days == 0) 0.0 else strengthGoalReps.toDouble() / days
}

/** The four rows under the Log calendar. Weekly rows are null when the month has no
 *  finished Sun-Sat week yet; [month] is null for a month that hasn't started. */
data class LogSummary(
    val lowestWeek: PeriodStats?,
    val highestWeek: PeriodStats?,
    val last7: PeriodStats,
    val month: PeriodStats?
)

object LogStats {

    /** Strength goal per day: five lifts x 100 reps. */
    const val STRENGTH_GOAL_PER_DAY = Progression.REP_TARGET * 5

    /**
     * @param days the carried-forward log (Progression.carryForward output), so each day
     *   already holds the weight and intake in effect for it.
     */
    fun summarize(month: YearMonth, today: LocalDate, days: List<DayData>, profile: Profile): LogSummary {
        val sorted = days.sortedBy { it.date }
        val byDate = sorted.associateBy { it.date }

        val weeks = finishedWeeks(month, today).map { (s, e) -> period(s, e, sorted, byDate, profile) }
        val monthEnd = minOf(month.atEndOfMonth(), today)
        val monthStats = if (month.atDay(1).isAfter(today)) null
            else period(month.atDay(1), monthEnd, sorted, byDate, profile)

        return LogSummary(
            lowestWeek = weeks.minByOrNull { it.avgCompletion },
            highestWeek = weeks.maxByOrNull { it.avgCompletion },
            last7 = period(today.minusDays(6), today, sorted, byDate, profile),
            month = monthStats
        )
    }

    /** Sun-Sat weeks that touch [month] (the calendar's rows) and are fully over before
     *  [today]. A week that straddles two months keeps all seven days, so it reads the same
     *  from either month. The week in progress is left out; Last 7 Days covers it. */
    fun finishedWeeks(month: YearMonth, today: LocalDate): List<Pair<LocalDate, LocalDate>> {
        val out = mutableListOf<Pair<LocalDate, LocalDate>>()
        var sun = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        while (!sun.isAfter(month.atEndOfMonth())) {
            val sat = sun.plusDays(6)
            if (sat.isBefore(today)) out += sun to sat
            sun = sun.plusWeeks(1)
        }
        return out
    }

    fun period(
        start: LocalDate,
        end: LocalDate,
        sorted: List<DayData>,
        byDate: Map<LocalDate, DayData>,
        profile: Profile
    ): PeriodStats {
        var n = 0
        var cardio = 0.0
        var cardioGoal = 0.0
        var reps = 0
        var completion = 0.0
        var foodDays = 0
        var net = 0.0
        var minutes = 0.0
        var strengthDays = 0
        var d = start
        while (!d.isAfter(end)) {
            // An unlogged day still has a goal: score it as an empty day at the last known weight.
            val day = byDate[d] ?: DayData(
                date = d,
                weightKg = sorted.lastOrNull { it.date.isBefore(d) }?.weightKg ?: profile.weightKg
            )
            n++
            cardio += Calories.cardioKcal(profile, day)
            cardioGoal += Calories.cardioTarget(profile, day)
            reps += day.strengthReps
            minutes += Guideline.minutes(profile, day)
            if (day.strengthReps > 0 || day.customRepsTotal > 0) strengthDays++
            completion += Progression.completion(day, profile)
            if (byDate.containsKey(d) && day.caloriesConsumed >= 0) {
                foodDays++
                net += day.caloriesConsumed -
                    Calories.maintenanceFor(profile, day) - Calories.activityBurn(profile, day)
            }
            d = d.plusDays(1)
        }
        return PeriodStats(
            start = start, end = end, days = n,
            cardioKcal = cardio, cardioGoalKcal = cardioGoal,
            strengthReps = reps, strengthGoalReps = STRENGTH_GOAL_PER_DAY * n,
            avgCompletion = if (n == 0) 0.0 else completion / n,
            foodDays = foodDays, netKcal = net,
            guidelineMinutes = minutes, strengthDays = strengthDays
        )
    }
}
