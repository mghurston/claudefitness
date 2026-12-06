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
        // One 5-mile walk in a 7-day window: cardio goal is 7 days' worth, cardio is 1 day's.
        val log = listOf(DayData(d("2026-12-05"), miles = 5.0, weightKg = 90.0))
        val l7 = LogStats.summarize(YearMonth.of(2026, 12), d("2026-12-05"),
            Progression.carryForward(log, 90.0), profile).last7
        assertEquals(7, l7.days)
        assertEquals(Calories.walkKcal(90.0, 5.0) * 7, l7.cardioGoalKcal, 1e-6)
        assertEquals(Calories.walkKcal(90.0, 5.0), l7.cardioKcal, 1e-6)
        assertEquals(3500, l7.strengthGoalReps)
    }

    @Test fun monthNetIsEatenMinusMaintenanceMinusActivity() {
        val day = DayData(d("2026-12-02"), miles = 2.0, caloriesConsumed = 1800, weightKg = 90.0)
        val m = LogStats.summarize(YearMonth.of(2026, 12), d("2026-12-02"),
            Progression.carryForward(listOf(day), 90.0), profile).month!!
        assertEquals(2, m.days)        // Dec 1 (unlogged) and Dec 2
        assertEquals(1, m.foodDays)    // only the logged day has an intake
        val expected = 1800 - Calories.maintenanceFor(profile, day) - Calories.activityBurn(profile, day)
        assertEquals(expected, m.netKcal, 1e-6)
    }

    @Test fun futureMonthHasNoTotal() {
        val s = LogStats.summarize(YearMonth.of(2027, 1), d("2026-12-05"), emptyList(), profile)
        assertNull(s.month)
        assertNull(s.lowestWeek)
    }

    @Test fun guidelineWeekFromTheLog() {
        // 8 typed-in miles (160 min at 3 mph) and lifts on 2 days in Nov 1-7. Steps with no
        // brisk minutes add nothing to the guideline.
        val log = listOf(
            DayData(d("2026-11-01"), miles = 4.0, pushups = 50, weightKg = 90.0, passiveSteps = 9000),
            DayData(d("2026-11-03"), miles = 4.0, weightKg = 90.0, passiveSteps = 9000),
            DayData(d("2026-11-05"), squats = 30, weightKg = 90.0)
        )
        val wk = LogStats.summarize(YearMonth.of(2026, 11), d("2026-12-05"),
            Progression.carryForward(log, 90.0), profile).highestWeek!!
        assertEquals(160.0, wk.minutesPerWeek, 1e-6)
        assertEquals(2.0, wk.strengthDaysPerWeek, 1e-9)
        assertEquals(GuidelineStatus.MEETING, Guideline.cardioStatus(wk.minutesPerWeek))
        assertEquals(GuidelineStatus.MEETING, Guideline.strengthStatus(wk.strengthDaysPerWeek))
    }
}
