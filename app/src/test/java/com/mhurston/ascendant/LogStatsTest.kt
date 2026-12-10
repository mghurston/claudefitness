package com.mhurston.ascendant

import com.mhurston.ascendant.domain.Calories
import com.mhurston.ascendant.domain.DayData
import com.mhurston.ascendant.domain.Guideline
import com.mhurston.ascendant.domain.GuidelineStatus
import com.mhurston.ascendant.domain.LogStats
import com.mhurston.ascendant.domain.Profile
import com.mhurston.ascendant.domain.Progression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class LogStatsTest {

    private val profile = Profile(age = 30, heightCm = 183.0, weightKg = 90.0)
    private fun d(s: String) = LocalDate.parse(s)

    @Test fun finishedWeeksAreTheCalendarRowsThatAreOver() {
        // Nov 2026 starts on a Sunday. On Dec 5 (a Saturday) the Nov 29 - Dec 5 row is still open.
        val weeks = LogStats.finishedWeeks(YearMonth.of(2026, 11), d("2026-12-05"))
        assertEquals(4, weeks.size)
        assertEquals(d("2026-11-01") to d("2026-11-07"), weeks.first())
        assertEquals(d("2026-11-22") to d("2026-11-28"), weeks.last())
        // Dec 2026 starts on a Tuesday: its first row reaches back to Nov 29 and keeps all 7 days.
        val dec = LogStats.finishedWeeks(YearMonth.of(2026, 12), d("2026-12-06"))
        assertEquals(listOf(d("2026-11-29") to d("2026-12-05")), dec)
        // The Log shows that single week once, not as both lowest and highest.
        val tracked = listOf(DayData(d("2026-11-01"), weightKg = 90.0))
        assertEquals(1, LogStats.summarize(YearMonth.of(2026, 12), d("2026-12-06"), tracked, profile).weekCount)
        assertEquals(5, LogStats.summarize(YearMonth.of(2026, 11), d("2026-12-06"), tracked, profile).weekCount)
    }

    @Test fun lowestAndHighestWeekAndPerDayGoals() {
        // Week 1: 100 reps of each lift every day (strength full, no cardio). Other weeks: empty.
        val log = (1..7).map { DayData(d("2026-11-0$it"), pushups = 100, squats = 100, legLifts = 100,
            calfRaises = 100, curls = 100, weightKg = 90.0) }
        val s = LogStats.summarize(YearMonth.of(2026, 11), d("2026-12-05"),
            Progression.carryForward(log, 90.0), profile)
        val hi = s.highestWeek!!
        assertEquals(d("2026-11-01"), hi.start)
        assertEquals(500.0, hi.avgStrengthReps, 1e-9)
        assertEquals(500.0, hi.avgStrengthGoalReps, 1e-9)
        assertEquals(Calories.walkKcal(90.0, 5.0), hi.avgCardioGoalKcal, 1e-9)
        assertEquals(0.75, hi.avgCompletion, 1e-9)       // five lifts x 0.15
        assertEquals(0.0, s.lowestWeek!!.avgCompletion, 1e-9)
    }

    @Test fun unloggedDaysStillCarryTheGoal() {
        // Tracking began Nov 1; one 5-mile walk on Dec 5. Viewed Dec 6, Last 7 days is
        // Nov 29 - Dec 5: the goal is 7 days' worth, the cardio is 1 day's.
        val log = listOf(DayData(d("2026-11-01"), weightKg = 90.0),
            DayData(d("2026-12-05"), miles = 5.0, weightKg = 90.0))
        val l7 = LogStats.last7(d("2026-12-06"), Progression.carryForward(log, 90.0), profile)!!
        assertEquals(7, l7.days)
        assertEquals(Calories.walkKcal(90.0, 5.0) * 7, l7.cardioGoalKcal, 1e-6)
        assertEquals(Calories.walkKcal(90.0, 5.0), l7.cardioKcal, 1e-6)
        assertEquals(3500, l7.strengthGoalReps)
    }

    @Test fun last7IsTheSevenFinishedDaysBeforeToday() {
        // Mon Dec 7 2026: Nov 30 through Sun Dec 6. Today is still in progress and left out.
        val log = listOf(DayData(d("2026-11-01"), weightKg = 90.0))
        val l7 = LogStats.last7(d("2026-12-07"), log, profile)!!
        assertEquals(d("2026-11-30") to d("2026-12-06"), l7.start to l7.end)
        assertEquals(7, l7.days)
    }

    @Test fun todayIsLeftOutOfTheMonthTotal() {
        // A near-empty today must not drag the month down: Dec 1-6 full days, Dec 7 empty.
        val full = (1..6).map { DayData(d("2026-12-0$it"), pushups = 100, squats = 100, legLifts = 100,
            calfRaises = 100, curls = 100, weightKg = 90.0) }
        val log = full + DayData(d("2026-12-07"), weightKg = 90.0)
        val m = LogStats.summarize(YearMonth.of(2026, 12), d("2026-12-07"), log, profile).month!!
        assertEquals(d("2026-12-06"), m.end)
        assertEquals(6, m.days)
        assertEquals(0.75, m.avgCompletion, 1e-9)
    }

    @Test fun daysBeforeTrackingStartedAreNotCounted() {
        // Tracking starts Mon Jun 1 2026 at 15% a day. The May 31 - Jun 6 week covers only
        // Jun 1-6, so it averages 15%, not 15% x 6/7 with May 31 as a 0 day.
        val log = (1..6).map { DayData(d("2026-06-0$it"), pushups = 100, weightKg = 90.0) }
        val wk = LogStats.period(d("2026-05-31"), d("2026-06-06"), log, log.associateBy { it.date }, profile)
        assertEquals(d("2026-06-01"), wk.start)
        assertEquals(6, wk.days)
        assertEquals(0.15, wk.avgCompletion, 1e-9)
        // May has no tracked day: no month total, no weekly rows, nothing to mislead.
        val may = LogStats.summarize(YearMonth.of(2026, 5), d("2026-06-30"), log, profile)
        assertNull(may.month)
        assertNull(may.lowestWeek)
        // Before any tracked day there is no Last 7 days either.
        assertNull(LogStats.last7(d("2026-06-01"), log, profile))
    }

    @Test fun futureMonthHasNoTotal() {
        val s = LogStats.summarize(YearMonth.of(2027, 1), d("2026-12-05"), emptyList(), profile)
        assertNull(s.month)
        assertNull(s.lowestWeek)
    }

    @Test fun guidelineWeekFromTheLog() {
        // 8 typed-in miles (160 min at 3 mph) and full-body lifts on 2 days in Nov 1-7. Steps
        // with no brisk minutes add nothing to the guideline. Nov 4 (only pushups) is not a
        // strength day: it misses lower body and core.
        val log = listOf(
            DayData(d("2026-11-01"), miles = 4.0, pushups = 50, squats = 30, legLifts = 30,
                weightKg = 90.0, passiveSteps = 9000),
            DayData(d("2026-11-03"), miles = 4.0, weightKg = 90.0, passiveSteps = 9000),
            DayData(d("2026-11-04"), pushups = 100, weightKg = 90.0),
            DayData(d("2026-11-05"), curls = 30, calfRaises = 30, legLifts = 40, weightKg = 90.0)
        )
        val wk = LogStats.summarize(YearMonth.of(2026, 11), d("2026-12-05"),
            Progression.carryForward(log, 90.0), profile).highestWeek!!
        assertEquals(160.0, wk.minutesPerWeek, 1e-6)
        assertEquals(2.0, wk.strengthDaysPerWeek, 1e-9)
        // Reps average over the 3 days with lifts (110 + 100 + 100), not all 7 days.
        assertEquals(3, wk.liftingDays)
        assertEquals(310.0 / 3, wk.avgRepsPerSession, 1e-9)
        assertEquals(GuidelineStatus.MEETING, Guideline.cardioStatus(wk.minutesPerWeek))
        assertEquals(GuidelineStatus.MEETING, Guideline.strengthStatus(wk.strengthDaysPerWeek))
    }

    @Test fun repsPerSessionIgnoresRestDays() {
        // 400 reps on one day of a week is 400 a session, whether read as a week or a month.
        val log = listOf(DayData(d("2026-11-02"), pushups = 100, squats = 100, legLifts = 100,
            curls = 100, weightKg = 90.0))
        val byDate = log.associateBy { it.date }
        val wk = LogStats.period(d("2026-11-01"), d("2026-11-07"), log, byDate, profile)
        val mo = LogStats.period(d("2026-11-01"), d("2026-11-30"), log, byDate, profile)
        assertEquals(400.0, wk.avgRepsPerSession, 1e-9)
        assertEquals(400.0, mo.avgRepsPerSession, 1e-9)
        // No lifting at all: no sessions, nothing to average.
        val empty = LogStats.period(d("2026-11-03"), d("2026-11-07"), log, byDate, profile)
        assertEquals(0, empty.liftingDays)
        assertEquals(0.0, empty.avgRepsPerSession, 1e-9)
    }
}
