package com.mhurston.ascendant

import com.mhurston.ascendant.data.WorkoutDayEntity
import com.mhurston.ascendant.domain.CardioIntensity
import com.mhurston.ascendant.domain.CardioMode
import com.mhurston.ascendant.domain.CardioRate
import com.mhurston.ascendant.domain.CustomExercise
import com.mhurston.ascendant.domain.DayData
import com.mhurston.ascendant.domain.ExerciseGoal
import com.mhurston.ascendant.domain.Guideline
import com.mhurston.ascendant.domain.GuidelineStatus
import com.mhurston.ascendant.domain.OneOff
import com.mhurston.ascendant.domain.Profile
import com.mhurston.ascendant.domain.Progression
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** The doctor-guideline minutes (Kaiser / CDC: 150 moderate min a week, vigorous x2). */
class GuidelineTest {

    private val kg = 90.0
    private val profile = Profile(age = 30, heightCm = 183.0, weightKg = kg)
    private val date = LocalDate.parse("2026-12-05")
    private fun day(block: DayData.() -> DayData) = DayData(date, weightKg = kg).block()

    @Test fun briskStepMinutesCountButStepsAloneDoNot() {
        assertEquals(0.0, Guideline.minutes(profile, day { copy(passiveSteps = 12_000, passiveKcal = 400) }), 1e-9)
        assertEquals(35.0, Guideline.minutes(profile, day { copy(passiveSteps = 12_000, briskStepMinutes = 35) }), 1e-9)
    }

    @Test fun typedMilesUseThreeMphUnlessTimeEntered() {
        assertEquals(60.0, Guideline.minutes(profile, day { copy(miles = 3.0) }), 1e-9)
        // 3 mi in 60 min = 3 mph: moderate, counts once.
        assertEquals(60.0, Guideline.minutes(profile, day { copy(miles = 3.0, walkMinutes = 60) }), 1e-9)
        // 4.6 mi in 60 min = 4.6 mph: vigorous, counts double.
        assertEquals(120.0, Guideline.minutes(profile, day { copy(miles = 4.6, walkMinutes = 60) }), 1e-9)
    }

    @Test fun bikeAndSwimMinutesCountOnce() {
        // Effort is unknown (easy pedaling is only moderate), so no doubling.
        assertEquals(30.0, Guideline.minutes(profile, day { copy(cardioMinutes = mapOf("bike" to 30)) }), 1e-9)
        assertEquals(20.0, Guideline.minutes(profile, day { copy(cardioMinutes = mapOf("swim" to 20)) }), 1e-9)
        val bike = CustomExercise("b", "Bike", goal = ExerciseGoal.CARDIO, cardioRate = CardioRate.BIKE)
        assertEquals(50.0, Guideline.customMinutes(bike, 10.0), 1e-9)   // 10 mi at 12 mph, once
    }

    @Test fun ellipticalCountsByItsLabel() {
        fun ell(i: CardioIntensity) = CustomExercise("e", "Elliptical", goal = ExerciseGoal.CARDIO,
            cardioMode = CardioMode.MINUTES, cardioIntensity = i)
        assertEquals(30.0, Guideline.customMinutes(ell(CardioIntensity.LIGHT), 30.0), 1e-9)
        assertEquals(30.0, Guideline.customMinutes(ell(CardioIntensity.MODERATE), 30.0), 1e-9)
        assertEquals(60.0, Guideline.customMinutes(ell(CardioIntensity.HARD), 30.0), 1e-9)
        assertEquals("Easy", CardioIntensity.LIGHT.label)
        assertEquals("Vigorous", CardioIntensity.HARD.label)
    }

    @Test fun distanceCustomsUseTypicalPace() {
        val run = CustomExercise("r", "Run", goal = ExerciseGoal.CARDIO, cardioRate = CardioRate.RUN)
        // 3 mi at 10 min/mi = 30 vigorous min = 60 guideline min.
        assertEquals(60.0, Guideline.customMinutes(run, 3.0), 1e-9)
        // Flows through the entity the same way the log is scored.
        val e = WorkoutDayEntity(date = date.toString(), customDistance = "r:300")
        assertEquals(60.0, e.toDayData(mapOf("r" to run)).customCardioMinutes, 1e-9)
    }

    @Test fun oneOffs() {
        // Minutes entered: intensity from its own kcal per minute. 300 kcal in 30 min at 90 kg
        // is about 6.3 MET, vigorous.
        assertEquals(60.0, Guideline.oneOffMinutes(OneOff("Hike", 300, minutes = 30), kg), 1e-9)
        // A slow 30-minute stroll at 60 kcal is about 1.3 MET, light: earns XP, adds no minutes.
        assertEquals(0.0, Guideline.oneOffMinutes(OneOff("Stroll", 60, minutes = 30), kg), 1e-9)
        // Distance only: a 2-mile run at the typical 10 min/mi, doubled. A ride counts once.
        assertEquals(25.0, Guideline.oneOffMinutes(OneOff("Ride", 200, distanceMi = 5.0, activityId = "BIKE"), kg), 1e-9)
        assertEquals(40.0, Guideline.oneOffMinutes(OneOff("Run", 250, distanceMi = 2.0, activityId = "RUN"), kg), 1e-9)
        // Calories only: the minutes of moderate walking that burn the same (5.4 kcal/min at 90 kg).
        assertEquals(108.0 / 5.4, Guideline.oneOffMinutes(OneOff("Yard work", 108), kg), 1e-9)
    }

    @Test fun oneOffMinutesSurviveEncoding() {
        val o = OneOff("Hike", 300, 2.5, 0, "WALK", 45)
        assertEquals(listOf(o), WorkoutDayEntity.decodeOneOffs(WorkoutDayEntity.encodeOneOffs(listOf(o))))
    }

    @Test fun thresholds() {
        assertEquals(GuidelineStatus.UNDER, Guideline.cardioStatus(149.9))
        assertEquals(GuidelineStatus.MEETING, Guideline.cardioStatus(150.0))
        assertEquals(GuidelineStatus.MEETING, Guideline.cardioStatus(300.0))
        assertEquals(GuidelineStatus.OVER, Guideline.cardioStatus(300.1))
        assertEquals(GuidelineStatus.UNDER, Guideline.strengthStatus(1.0))
        assertEquals(GuidelineStatus.MEETING, Guideline.strengthStatus(2.0))
        // "2 or more days": extra strength days still meet it, never "over".
        assertEquals(GuidelineStatus.MEETING, Guideline.strengthStatus(3.0))
        assertEquals(GuidelineStatus.MEETING, Guideline.strengthStatus(7.0))
    }

    @Test fun strengthDayNeedsEveryRegion() {
        // 10 pushups is not strength training.
        assertEquals(false, Guideline.isStrengthDay(day { copy(pushups = 10) }))
        // A big upper-body day still misses lower body and core.
        assertEquals(false, Guideline.isStrengthDay(day { copy(pushups = 200, curls = 100) }))
        // One region just short of the floor fails the day.
        assertEquals(false, Guideline.isStrengthDay(day { copy(pushups = 30, squats = 30, legLifts = 29) }))
        // 30 in each region counts; regions pool their own lifts (curls + push, squats + calves).
        assertEquals(true, Guideline.isStrengthDay(day { copy(pushups = 30, squats = 30, legLifts = 30) }))
        assertEquals(true, Guideline.isStrengthDay(day { copy(pushups = 15, curls = 15, squats = 10, calfRaises = 20, legLifts = 30) }))
        // "Extra only" customs fill no region, so they never make a strength day.
        assertEquals(false, Guideline.isStrengthDay(day { copy(customReps = mapOf("kb_swing" to 500)) }))
    }

    @Test fun guidelineFieldsDoNotChangeXp() {
        val log = listOf(day { copy(miles = 3.0, passiveSteps = 8000) })
        val with = log.map { it.copy(walkMinutes = 40, briskStepMinutes = 50, customCardioMinutes = 30.0) }
        val a = Progression.rebuild(Progression.carryForward(log, kg), profile = profile).first
        val b = Progression.rebuild(Progression.carryForward(with, kg), profile = profile).first
        assertEquals(a.totalXp, b.totalXp)
        assertEquals(a.stats, b.stats)
    }
}
