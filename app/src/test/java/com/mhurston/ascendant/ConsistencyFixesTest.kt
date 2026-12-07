package com.mhurston.ascendant

import com.mhurston.ascendant.domain.DayData
import com.mhurston.ascendant.domain.Profile
import com.mhurston.ascendant.domain.Progression
import com.mhurston.ascendant.domain.Quests
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** v0.6.10: numbers that showed the same thing differently on different screens. */
class ConsistencyFixesTest {

    private val profile = Profile()
    private fun d(s: String) = LocalDate.parse(s)

    @Test fun anEmptyTodayDoesNotBreakAStreak() {
        // Six active strength days, then today with nothing logged yet.
        val days = (1..6).map { DayData(d("2026-12-0$it"), pushups = 50) } + DayData(d("2026-12-07"))
        val (state, _) = Progression.rebuild(days, today = d("2026-12-07"), profile = profile)
        assertEquals(6, state.activityStreak)
        assertEquals(6, state.strengthStreak)
        // Logging today extends it.
        val logged = days.dropLast(1) + DayData(d("2026-12-07"), pushups = 10)
        assertEquals(7, Progression.rebuild(logged, today = d("2026-12-07"), profile = profile).first.activityStreak)
        // A past empty day still breaks it.
        val (later, _) = Progression.rebuild(days + DayData(d("2026-12-08")), today = d("2026-12-08"), profile = profile)
        assertEquals(0, later.activityStreak)
    }

    @Test fun walkingQuestsMatchTheFiveMileGoal() {
        val today = d("2026-12-07")
        val q = Quests.generate(today, DayData(today), listOf(DayData(today)), profile).associateBy { it.id }
        assertEquals(5, q.getValue("d_walk").target)               // was 4
        assertEquals("Walk 5 miles", q.getValue("d_walk").title)
        assertEquals(25, q.getValue("w_miles25").target)           // 5 miles x 5 days
    }
}
