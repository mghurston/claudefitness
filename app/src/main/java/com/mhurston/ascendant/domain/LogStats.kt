package com.mhurston.ascendant.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Cardio and strength totals over a run of calendar days, each against its goal. Every day
 *  in the range from the first logged day on counts toward the goal, logged or not, so a
 *  skipped day pulls the average down the same way it does on the calendar. [start] is the
 *  first counted day (later than the range start when tracking began mid-range). */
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
    /** Doctor-guideline minutes (vigorous counted double). See Guideline.minutes. */
    val guidelineMinutes: Double = 0.0,
    /** Full-body strength days by the guideline rule (Guideline.isStrengthDay). */
    val strengthDays: Int = 0,
    /** Days with any reps in the five lifts: the sessions [avgRepsPerSession] averages over. */
    val liftingDays: Int = 0
) {
    /** Per-week rates for the doctor's guideline. A 7-day period is its own week; a month
     *  is averaged over its weeks. */
    val minutesPerWeek: Double get() = if (days == 0) 0.0 else guidelineMinutes * 7 / days
    val strengthDaysPerWeek: Double get() = if (days == 0) 0.0 else strengthDays * 7.0 / days

    val avgCardioKcal: Double get() = if (days == 0) 0.0 else cardioKcal / days
    val avgCardioGoalKcal: Double get() = if (days == 0) 0.0 else cardioGoalKcal / days
    val avgStrengthReps: Double get() = if (days == 0) 0.0 else strengthReps.toDouble() / days
    val avgStrengthGoalReps: Double get() = if (days == 0) 0.0 else strengthGoalReps.toDouble() / days
    /** Reps per lifting day. Rest days are left out, so the number reads the same on a week,
     *  a month or the last 7 days, always against the same 500-rep session goal. */
    val avgRepsPerSession: Double get() = if (liftingDays == 0) 0.0 else strengthReps.toDouble() / liftingDays
}

/** The month rows under the Log calendar. Weekly rows are null when the month has no
 *  finished Sun-Sat week with tracked days; [month] is null when the month has no finished,
 *  tracked day yet. The last 7
 *  days are not part of this: they are their own section ([LogStats.last7]). */
data class LogSummary(
    val lowestWeek: PeriodStats?,
    val highestWeek: PeriodStats?,
    val month: PeriodStats?,
    /** Finished Sun-Sat weeks in the month with tracked days. At 1, lowest and highest are
     *  the same week. */
    val weekCount: Int = 0
)

object LogStats {

    /** Strength goal per day: five lifts x 100 reps. */
    const val STRENGTH_GOAL_PER_DAY = Progression.REP_TARGET * 5

    /**
     * Only finished days count: today is still in progress, so every row ends at yesterday at
     * the latest. Days before the first logged day are not counted at all (tracking hadn't
     * started), while a skipped day after it still counts as a 0 day.
     *
     * @param days the carried-forward log (Progression.carryForward output), so each day
     *   already holds the weight and intake in effect for it.
     */
    fun summarize(month: YearMonth, today: LocalDate, days: List<DayData>, profile: Profile): LogSummary {
        val sorted = days.sortedBy { it.date }
        val byDate = sorted.associateBy { it.date }
        val yesterday = today.minusDays(1)

        // A week counts for this month only if some of its tracked days fall inside the month,
        // so a straddling week whose tracked days are all next month isn't shown here.
        val weeks = finishedWeeks(month, today)
            .map { (s, e) -> period(s, e, sorted, byDate, profile) }
            .filter { it.days > 0 && !maxOf(it.start, month.atDay(1)).isAfter(minOf(it.end, month.atEndOfMonth())) }
        val monthStats = period(month.atDay(1), minOf(month.atEndOfMonth(), yesterday), sorted, byDate, profile)
            .takeIf { it.days > 0 }

        return LogSummary(
            lowestWeek = weeks.minByOrNull { it.avgCompletion },
            highestWeek = weeks.maxByOrNull { it.avgCompletion },
            month = monthStats,
            weekCount = weeks.size
        )
    }

    /** The 7 finished days before today (today is still in progress). Its own section on the
     *  Log tab, the same whichever month the calendar shows. Null before any tracked day. */
    fun last7(today: LocalDate, days: List<DayData>, profile: Profile): PeriodStats? {
        val sorted = days.sortedBy { it.date }
        return period(today.minusDays(7), today.minusDays(1), sorted, sorted.associateBy { it.date }, profile)
            .takeIf { it.days > 0 }
    }

    /** The Sunday that starts [date]'s week. */
    fun weekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))

    /** Sun-Sat weeks that touch [month] (the calendar's rows) and are fully over before
     *  [today]. A week that straddles two months keeps all seven days, so it reads the same
     *  from either month. The week in progress is left out. */
    fun finishedWeeks(month: YearMonth, today: LocalDate): List<Pair<LocalDate, LocalDate>> {
        val out = mutableListOf<Pair<LocalDate, LocalDate>>()
        var sun = weekStart(month.atDay(1))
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
        var minutes = 0.0
        var strengthDays = 0
        var liftingDays = 0
        // Tracking starts at the first logged day; earlier days are left out, not scored 0.
        val firstTracked = sorted.firstOrNull()?.date ?: end.plusDays(1)
        val from = maxOf(start, firstTracked)
        var d = from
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
            if (Guideline.isStrengthDay(day)) strengthDays++
            if (day.strengthReps > 0) liftingDays++
            completion += Progression.completion(day, profile)
            d = d.plusDays(1)
        }
        return PeriodStats(
            start = from, end = end, days = n,
            cardioKcal = cardio, cardioGoalKcal = cardioGoal,
            strengthReps = reps, strengthGoalReps = STRENGTH_GOAL_PER_DAY * n,
            avgCompletion = if (n == 0) 0.0 else completion / n,
            guidelineMinutes = minutes, strengthDays = strengthDays,
            liftingDays = liftingDays
        )
    }
}
