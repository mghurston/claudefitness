package com.mhurston.ascendant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhurston.ascendant.data.WorkoutDayEntity
import com.mhurston.ascendant.ui.theme.AuraCyan
import com.mhurston.ascendant.ui.theme.ManaPurple
import com.mhurston.ascendant.ui.theme.TextDim
import com.mhurston.ascendant.ui.theme.XpGold
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CalendarScreen(
    state: UiState,
    onAddReps: (String, ExerciseKind, Int) -> Unit,
    onAddMiles: (String, Double) -> Unit,
    onResetDay: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRestoreDay: (String, WorkoutDayEntity?) -> Unit = { _, _ -> },
    onSetConsumed: (String, Int) -> Unit = { _, _ -> },
    onSetWeight: (String, Double) -> Unit = { _, _ -> },
    onSetWalkMinutes: (String, Int) -> Unit = { _, _ -> },
    onAddCustomReps: (String, String, Int) -> Unit = { _, _, _ -> },
    onAddCustomDistance: (String, String, Double) -> Unit = { _, _, _ -> },
    onAddCustomMinutes: (String, String, Int) -> Unit = { _, _, _ -> },
    onAddCustomExercise: (String, com.mhurston.ascendant.domain.ExerciseGoal) -> Unit = { _, _ -> },
    onAddPushVariant: (String, String, Int) -> Unit = { _, _, _ -> },
    onAddCoreVariant: (String, String, Int) -> Unit = { _, _, _ -> },
    onAddCardioMinutes: (String, String, Int) -> Unit = { _, _, _ -> },
    onAddOneOff: (String, com.mhurston.ascendant.domain.OneOff) -> Unit = { _, _ -> },
    onUpdateOneOff: (String, Int, com.mhurston.ascendant.domain.OneOff) -> Unit = { _, _, _ -> },
    onRemoveOneOff: (String, Int) -> Unit = { _, _ -> },
    unitSystem: com.mhurston.ascendant.domain.UnitSystem = com.mhurston.ascendant.domain.UnitSystem.IMPERIAL
) {
    val today = LocalDate.now()
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }

    val byDate: Map<String, WorkoutDayEntity> = remember(state.days) {
        state.days.associateBy { it.date }
    }

    selected?.let { date ->
        // Effective (carried-forward) energy values for this day: the most recent weigh-in / intake
        // logged on or before it. Weight falls back to the profile weight before any weigh-in.
        // These show on every day after an entry until the next one — "carry forward unless changed".
        val dateStr = date.toString()
        val sortedDays = state.days.sortedBy { it.date }
        val carriedWeightKg = sortedDays.lastOrNull { it.date <= dateStr && it.weightKg > 0.0 }
            ?.weightKg ?: state.profile.weightKg
        // >= 0 because an explicit 0 is a logged fasting day; -1 is the "not logged" sentinel.
        // The carried value is what the day's diet XP actually used, so the editor shows it.
        val carriedConsumed = sortedDays.lastOrNull { it.date <= dateStr && it.caloriesConsumed >= 0 }
            ?.caloriesConsumed ?: -1
        val ent = byDate[dateStr]
        val anchor = state.decayAnchor
        val skipped = ent == null && anchor != null && !date.isBefore(anchor) && date.isBefore(today)
        // The day as it was when the editor opened, so "Undo changes" can put it back.
        val snapshot = remember(dateStr) { ent }
        // Day's gross activity burn, computed with the carried-forward weight so the number
        // matches the day's XP/energy math (weightFor uses day.weightKg when > 0).
        val dayForBurn = (ent ?: WorkoutDayEntity(date = dateStr)).toDayData(state.customSpecs)
            .copy(weightKg = carriedWeightKg)
        val caloriesBurned =
            com.mhurston.ascendant.domain.Calories.activityBurn(state.profile, dayForBurn).roundToInt()
        DayEditorDialog(
            date = date,
            entity = ent,
            completion = state.derivedByDate[date]?.completion ?: 0.0,
            // A past day with no record at all is charged a full day's burn target (the Hero
            // "skipped days" total). Show that cost here instead of a misleading +0.
            xp = if (skipped) -com.mhurston.ascendant.domain.Calories.dailyBurnTarget(state.profile).toLong()
                else state.derivedByDate[date]?.xp ?: 0L,
            skipped = skipped,
            caloriesBurned = caloriesBurned,
            carriedWeightKg = carriedWeightKg,
            weightLoggedToday = (ent?.weightKg ?: 0.0) > 0.0,
            carriedConsumed = carriedConsumed,
            consumedLoggedToday = (ent?.caloriesConsumed ?: -1) >= 0,
            onAddReps = { kind, delta -> onAddReps(date.toString(), kind, delta) },
            onAddMiles = { delta -> onAddMiles(date.toString(), delta) },
            onSetWalkMinutes = { m -> onSetWalkMinutes(date.toString(), m) },
            guidelineMinutes = com.mhurston.ascendant.domain.Guideline
                .minutes(state.profile, dayForBurn).roundToInt(),
            onReset = { onResetDay(date.toString()) },
            canUndo = ent != snapshot,
            onUndo = { onRestoreDay(dateStr, snapshot) },
            onSetConsumed = { v -> onSetConsumed(date.toString(), v) },
            onSetWeight = { kg -> onSetWeight(date.toString(), kg) },
            customExercises = state.allCustomExercises,
            onAddCustomReps = { id, delta -> onAddCustomReps(date.toString(), id, delta) },
            onAddCustomDistance = { id, delta -> onAddCustomDistance(date.toString(), id, delta) },
            onAddCustomMinutes = { id, delta -> onAddCustomMinutes(date.toString(), id, delta) },
            onAddCustomExercise = onAddCustomExercise,
            onAddPushVariant = { id, delta -> onAddPushVariant(date.toString(), id, delta) },
            onAddCoreVariant = { id, delta -> onAddCoreVariant(date.toString(), id, delta) },
            onAddCardioMinutes = { id, delta -> onAddCardioMinutes(date.toString(), id, delta) },
            weightKg = state.profile.weightKg,
            unitSystem = unitSystem,
            onAddOneOff = { oneOff -> onAddOneOff(date.toString(), oneOff) },
            onUpdateOneOff = { idx, oneOff -> onUpdateOneOff(date.toString(), idx, oneOff) },
            onRemoveOneOff = { idx -> onRemoveOneOff(date.toString(), idx) },
            onDismiss = { selected = null }
        )
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        ScreenTitle("Workout Log")
        ScreenSubtitle("${state.days.count { it.date <= today.toString() }} days recorded · tap any day to view or fix it")
        Spacer(Modifier.height(16.dp))

        // Month header with navigation. The locale comes from the composition (not
        // Locale.getDefault()) so the month name recomposes if the device language changes
        // while the screen is open.
        val monthLocale = Locale.forLanguageTag(
            androidx.compose.ui.text.intl.Locale.current.toLanguageTag()
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            NavBtn("‹") { month = month.minusMonths(1) }
            SectionHeader("${month.month.getDisplayName(TextStyle.FULL, monthLocale)} ${month.year}")
            NavBtn("›") { month = month.plusMonths(1) }
        }
        Spacer(Modifier.height(12.dp))

        // Weekday header (Sun..Sat)
        Row(Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Caption(it)
                }
            }
        }
        Spacer(Modifier.height(6.dp))

        MonthGrid(
            month = month,
            today = today,
            derivedByDate = state.derivedByDate,
            onClick = { selected = it }
        )

        Spacer(Modifier.height(16.dp))
        LegendRow()
        Spacer(Modifier.height(20.dp))

        val summary = remember(state.dayData, state.profile, month, today) {
            com.mhurston.ascendant.domain.LogStats.summarize(month, today, state.dayData, state.profile)
        }
        val monthName = month.month.getDisplayName(TextStyle.FULL, monthLocale)
        InfoHeader("$monthName stats", "Reading these stats", listOf(
            "App goal: your daily cardio calories against the app's target.",
            "Doctor: cardio minutes and full-body days against the weekly guideline.",
            "Full-body day: ${com.mhurston.ascendant.domain.Guideline.STRENGTH_DAY_MIN_REPS}+ reps each " +
                "of upper body, lower body and core.",
            "Weeks run Sunday to Saturday and show once they're over."
        ))
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (summary.month == null) {
                Caption("No finished, tracked days in $monthName.")
            } else if (summary.lowestWeek != null) {
                if (summary.weekCount == 1) {
                    // One finished week is both the lowest and the highest: show it once.
                    StatsCard("Only finished week", summary.lowestWeek, weekly = true)
                } else {
                    StatsCard("Lowest week", summary.lowestWeek, weekly = true)
                    StatsCard("Highest week", summary.highestWeek!!, weekly = true)
                }
            }
            summary.month?.let { m ->
                StatsCard("$monthName total", m, weekly = false)
            }
        }
        Spacer(Modifier.height(20.dp))
        // Last 7 days: its own section, the 7 finished days before today. It does not move when
        // the calendar pages to another month.
        val last7 = remember(state.dayData, state.profile, today) {
            com.mhurston.ascendant.domain.LogStats.last7(today, state.dayData, state.profile)
        }
        SectionHeader("Recent")
        Spacer(Modifier.height(8.dp))
        if (last7 == null) Caption("Shows once a full day has been tracked.")
        else StatsCard("Last 7 days", last7, weekly = true)

        Spacer(Modifier.height(24.dp))
    }
}

/** One card of the Log stats. Every card uses the same scales: cardio kcal a day, doctor
 *  minutes and full-body days a week, reps per lifting day. [weekly] is a one-week card
 *  (whole-number days); a month shows its weekly rates as averages. */
@Composable
private fun StatsCard(
    title: String,
    s: com.mhurston.ascendant.domain.PeriodStats,
    weekly: Boolean
) {
    val range = if (s.start.month == s.end.month)
        "${s.start.monthShort()} ${s.start.dayOfMonth}-${s.end.dayOfMonth}"
    else "${s.start.monthShort()} ${s.start.dayOfMonth} - ${s.end.monthShort()} ${s.end.dayOfMonth}"
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(com.mhurston.ascendant.ui.theme.PanelAlt).padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = AuraCyan,
                    fontWeight = FontWeight.Bold)
                Caption("$range · ${com.mhurston.ascendant.domain.Progression.completionPct(s.avgCompletion)}% avg")
            }
            // Cardio and strength each get their own block: the app's goal, then the doctor's
            // guideline (Kaiser / CDC: 150 moderate cardio minutes and 2 strength days a week),
            // so a strength number never sits under a cardio heading. Months show weekly averages.
            val perWeek = if (weekly) "a week" else "a week avg"
            val mins = s.minutesPerWeek
            val sDays = s.strengthDaysPerWeek
            BlockHeader("Cardio")
            // Always a daily average, month included, so every card reads on the same scale.
            GoalLine("App goal", s.avgCardioKcal, s.avgCardioGoalKcal, "kcal a day")
            GuidelineLine("Doctor", "${mins.roundToInt()} / 150 min $perWeek",
                com.mhurston.ascendant.domain.Guideline.cardioStatus(mins))
            Spacer(Modifier.height(4.dp))
            BlockHeader("Strength")
            // Same order as Cardio: the app's goal first (reps per lifting day against the
            // 500-rep session), then the doctor's (full-body days a week against 2). Rest days
            // don't dilute the reps, so a week, a month and the last 7 days all use one scale.
            if (s.liftingDays == 0) StatLine("Reps per lifting day", "no lifting",
                MaterialTheme.colorScheme.onSurface)
            else GoalLine("Reps per lifting day", s.avgRepsPerSession,
                com.mhurston.ascendant.domain.LogStats.STRENGTH_GOAL_PER_DAY.toDouble(), "")
            GuidelineLine("Full-body days",
                "${if (weekly) sDays.roundToInt().toString() else "%.1f".format(Locale.US, sDays).removeSuffix(".0")} / 2 $perWeek",
                com.mhurston.ascendant.domain.Guideline.strengthStatus(sDays))
        }
    }
}

@Composable
private fun BlockHeader(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)

@Composable
private fun GoalLine(label: String, value: Double, goal: Double, unit: String) {
    val pct = if (goal <= 0.0) 0 else kotlin.math.floor(value / goal * 100).toInt()
    StatLine(
        label,
        "${"%,d".format(Locale.US, value.roundToInt())} / ${"%,d".format(Locale.US, goal.roundToInt())}${if (unit.isEmpty()) "" else " $unit"} · $pct%",
        if (pct >= 100) XpGold else MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun GuidelineLine(label: String, value: String, status: com.mhurston.ascendant.domain.GuidelineStatus) {
    val (word, color) = when (status) {
        com.mhurston.ascendant.domain.GuidelineStatus.UNDER -> "under" to com.mhurston.ascendant.ui.theme.DangerRed
        com.mhurston.ascendant.domain.GuidelineStatus.MEETING -> "meeting" to AuraCyan
        com.mhurston.ascendant.domain.GuidelineStatus.OVER -> "over" to XpGold
    }
    StatLine(label, "$value · $word", color)
}

@Composable
private fun StatLine(label: String, value: String, color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Caption(label)
        Text(value, style = MaterialTheme.typography.labelMedium, color = color,
            fontWeight = FontWeight.Bold)
    }
}

private fun LocalDate.monthShort(): String =
    month.getDisplayName(TextStyle.SHORT, Locale.getDefault())

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    derivedByDate: Map<LocalDate, com.mhurston.ascendant.domain.DayDerived>,
    onClick: (LocalDate) -> Unit
) {
    val first = month.atDay(1)
    // Sunday-first week: ISO Monday=1..Sunday=7 → Sun=0, Mon=1, … Sat=6 leading blanks.
    val leading = first.dayOfWeek.value % 7
    val daysInMonth = month.lengthOfMonth()
    val cells = leading + daysInMonth
    val rows = (cells + 6) / 7

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (col in 0 until 7) {
                    val cellIndex = r * 7 + col
                    val dayNum = cellIndex - leading + 1
                    if (dayNum in 1..daysInMonth) {
                        val date = month.atDay(dayNum)
                        DayCell(
                            date = date,
                            isFuture = date.isAfter(today),
                            hasData = derivedByDate.containsKey(date),
                            completion = derivedByDate[date]?.completion ?: 0.0,
                            isToday = date == today,
                            modifier = Modifier.weight(1f),
                            onClick = { onClick(date) }
                        )
                    } else {
                        Box(Modifier.weight(1f).aspectRatio(1f)) {}
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isFuture: Boolean,
    completion: Double,
    isToday: Boolean,
    hasData: Boolean = true,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val pct = com.mhurston.ascendant.domain.Progression.completionPct(completion)
    // Future days and days with no record (before tracking began) share the faint empty
    // fill, so they can't be mistaken for a logged day under 20%.
    val fill = if (isFuture || !hasData) Color(0xFF15151F) else completionColor(completion)
    val darkText = !isFuture && completion >= 0.8
    Box(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(fill)
            .then(if (isToday) Modifier.border(2.dp, AuraCyan, RoundedCornerShape(10.dp)) else Modifier)
            .clickable(enabled = !isFuture, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${date.dayOfMonth}",
                style = MaterialTheme.typography.labelMedium,
                color = if (darkText) Color.Black.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
            )
            if (!isFuture && pct > 0) {
                Text("$pct%", style = MaterialTheme.typography.labelMedium,
                    color = if (darkText) Color.Black.copy(alpha = 0.7f) else TextDim)
            }
        }
    }
}

// Gold is the top tier (100% = the reward color); cyan marks an 80%+ day, the bar
// that earns a Discipline point. Purple starts at 20% so a stray step isn't a "partial".
private fun completionColor(c: Double): Color = when {
    c >= 1.0 -> XpGold
    c >= 0.8 -> AuraCyan
    c >= 0.2 -> ManaPurple.copy(alpha = 0.55f)
    else -> com.mhurston.ascendant.ui.theme.TrackDark
}

@Composable
private fun LegendRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LegendDot(completionColor(0.0), "<20%")
        LegendDot(completionColor(0.4), "20-79%")
        LegendDot(completionColor(0.9), "80%+")
        LegendDot(completionColor(1.0), "100%+")
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.height(14.dp).aspectRatio(1f).clip(RoundedCornerShape(4.dp)).background(color))
        Caption(label)
    }
}

@Composable
private fun NavBtn(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AuraCyan)) {
        Text(label, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun DayEditorDialog(
    date: LocalDate,
    entity: WorkoutDayEntity?,
    completion: Double,
    xp: Long,
    skipped: Boolean = false,
    caloriesBurned: Int = 0,
    onAddReps: (ExerciseKind, Int) -> Unit,
    onAddMiles: (Double) -> Unit,
    onReset: () -> Unit,
    onSetWalkMinutes: (Int) -> Unit = {},
    guidelineMinutes: Int = 0,
    canUndo: Boolean = false,
    onUndo: () -> Unit = {},
    onSetConsumed: (Int) -> Unit = {},
    onSetWeight: (Double) -> Unit = {},
    carriedWeightKg: Double = 0.0,
    weightLoggedToday: Boolean = false,
    carriedConsumed: Int = -1,
    consumedLoggedToday: Boolean = false,
    customExercises: List<com.mhurston.ascendant.domain.CustomExercise> = emptyList(),
    onAddCustomReps: (String, Int) -> Unit = { _, _ -> },
    onAddCustomDistance: (String, Double) -> Unit = { _, _ -> },
    onAddCustomMinutes: (String, Int) -> Unit = { _, _ -> },
    onAddCustomExercise: (String, com.mhurston.ascendant.domain.ExerciseGoal) -> Unit = { _, _ -> },
    onAddPushVariant: (String, Int) -> Unit = { _, _ -> },
    onAddCoreVariant: (String, Int) -> Unit = { _, _ -> },
    onAddCardioMinutes: (String, Int) -> Unit = { _, _ -> },
    weightKg: Double = 0.0,
    unitSystem: com.mhurston.ascendant.domain.UnitSystem = com.mhurston.ascendant.domain.UnitSystem.IMPERIAL,
    onAddOneOff: (com.mhurston.ascendant.domain.OneOff) -> Unit = {},
    onUpdateOneOff: (Int, com.mhurston.ascendant.domain.OneOff) -> Unit = { _, _ -> },
    onRemoveOneOff: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    var showAddCustom by remember { mutableStateOf(false) }
    var showOneOff by remember { mutableStateOf(false) }
    var editingOneOff by remember { mutableStateOf<Pair<Int, com.mhurston.ascendant.domain.OneOff>?>(null) }
    val e = entity ?: WorkoutDayEntity(date = date.toString())
    val pct = com.mhurston.ascendant.domain.Progression.completionPct(completion)

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset ${dayLabel(date)}?") },
            text = { Text("Clears everything logged on this day back to zero. " +
                "Steps synced from Health Connect are kept.") },
            confirmButton = {
                TextButton(onClick = { onReset(); confirmReset = false }) {
                    Text("Reset", color = com.mhurston.ascendant.ui.theme.DangerRed,
                        fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } }
        )
    }

    if (showAddCustom) {
        AddCustomExerciseDialog(
            onAdd = { name, goal -> onAddCustomExercise(name, goal); showAddCustom = false },
            onDismiss = { showAddCustom = false }
        )
    }

    if (showOneOff) {
        OneOffDialog(
            weightKg = weightKg,
            unitSystem = unitSystem,
            onAdd = { oneOff, pin ->
                onAddOneOff(oneOff)
                if (pin) onAddCustomExercise(oneOff.name, com.mhurston.ascendant.domain.ExerciseGoal.NONE)
                showOneOff = false
            },
            onDismiss = { showOneOff = false }
        )
    }

    editingOneOff?.let { (index, existing) ->
        OneOffDialog(
            weightKg = weightKg,
            unitSystem = unitSystem,
            initial = existing,
            onAdd = { updated, _ ->
                onUpdateOneOff(index, updated)
                editingOneOff = null
            },
            onDismiss = { editingOneOff = null }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(dayLabel(date), fontWeight = FontWeight.Bold)
                // XP can be negative (a short day or a skipped one), so sign it explicitly
                // rather than always prefixing "+".
                val xpLabel = if (xp < 0) "−${(-xp).grouped()}" else "+${xp.grouped()}"
                Caption("$pct% · $xpLabel XP" + if (skipped) " (skipped day)" else "")
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                // Same groups as the Train tab. Totals come off the scored day, so they include
                // the customs pointed at each group; an Upper or Lower custom splits its reps
                // evenly across that group's two goals, so a goal can read more than the
                // built-in rows under it.
                val specs = customExercises.associateBy { it.id }
                val scored = e.toDayData(specs)
                val customReps = WorkoutDayEntity.decodeCustomReps(e.customReps)
                fun customsFor(goal: com.mhurston.ascendant.domain.ExerciseGoal) = customExercises
                    .filter { it.goal == goal && (!it.archived || (customReps[it.id] ?: 0) > 0) }

                GroupHeader("Upper Body", "${scored.pushups + scored.curls} / 200")
                Caption("Push-ups ${scored.pushups} / 100 · any of these count")
                val pushBreak = e.pushBreakdown()
                com.mhurston.ascendant.domain.PushExercise.entries.forEach { v ->
                    EditRow(v.label, pushBreak[v.id] ?: 0) { onAddPushVariant(v.id, it) }
                }
                Caption("Curls ${scored.curls} / 100")
                EditRow("Curls", e.curls) { onAddReps(ExerciseKind.CURLS, it) }
                val upperCustoms = customsFor(com.mhurston.ascendant.domain.ExerciseGoal.UPPER)
                if (upperCustoms.isNotEmpty()) {
                    Caption("Your exercises (reps split between push-ups and curls)")
                    upperCustoms.forEach { ex ->
                        EditRow("${ex.name} 📌", customReps[ex.id] ?: 0) { onAddCustomReps(ex.id, it) }
                    }
                }

                GroupHeader("Core", "${scored.legLifts} / 100")
                Caption("Any of these count")
                val coreBreak = e.coreBreakdown()
                com.mhurston.ascendant.domain.CoreExercise.entries.forEach { v ->
                    EditRow(v.label, coreBreak[v.id] ?: 0) { onAddCoreVariant(v.id, it) }
                }
                customsFor(com.mhurston.ascendant.domain.ExerciseGoal.CORE).forEach { ex ->
                    EditRow("${ex.name} 📌", customReps[ex.id] ?: 0) { onAddCustomReps(ex.id, it) }
                }

                GroupHeader("Lower Body", "${scored.squats + scored.calfRaises} / 200")
                EditRow("Squats", e.squats) { onAddReps(ExerciseKind.SQUATS, it) }
                EditRow("Calf Raises", e.calfRaises) { onAddReps(ExerciseKind.CALF_RAISES, it) }
                val lowerCustoms = customsFor(com.mhurston.ascendant.domain.ExerciseGoal.LOWER)
                if (lowerCustoms.isNotEmpty()) {
                    Caption("Your exercises (reps split between squats and calf raises)")
                    lowerCustoms.forEach { ex ->
                        EditRow("${ex.name} 📌", customReps[ex.id] ?: 0) { onAddCustomReps(ex.id, it) }
                    }
                }

                GroupHeader("Cardio", "")
                // Walking: tracked steps from Health Connect are read-only history; the
                // treadmill/manual miles below are the hand-editable part. Combined total
                // matches the dashboard's walking card.
                if (e.passiveSteps > 0) {
                    TrackedWalkRow(steps = e.passiveSteps, trackedMiles = e.trackedMiles)
                }
                MilesEditRow(e.miles, onAdd = onAddMiles)
                if (e.miles > 0.0 || e.walkMinutes > 0) {
                    SetValueRow(
                        "Time for those miles (min, optional)",
                        if (e.walkMinutes > 0) e.walkMinutes.toString() else "",
                        inherited = false, decimal = false
                    ) { entered -> onSetWalkMinutes(entered.toIntOrNull() ?: 0) }
                }
                if (e.passiveSteps > 0) {
                    ReadOnlyRow("Total walking", "${"%.1f".format(Locale.US, scored.walkMiles)} mi")
                }
                // Cardio customs are edited in whatever they are measured in — miles for a
                // rower, minutes for an elliptical.
                val cardioAmounts = e.cardioAmounts(specs)
                customExercises
                    .filter { it.goal == com.mhurston.ascendant.domain.ExerciseGoal.CARDIO }
                    .filter { !it.archived || (cardioAmounts[it.id] ?: 0.0) > 0.0 }
                    .forEach { ex ->
                        val amount = cardioAmounts[ex.id] ?: 0.0
                        if (ex.cardioMode == com.mhurston.ascendant.domain.CardioMode.MINUTES) {
                            EditRow("${ex.name} 📌", amount.roundToInt(), step = 15, unit = " min") { delta ->
                                onAddCustomMinutes(ex.id, delta)
                            }
                        } else {
                            MilesEditRow(amount, "${ex.name} 📌") { delta ->
                                onAddCustomDistance(ex.id, delta)
                            }
                        }
                    }
                val cardioMin = WorkoutDayEntity.decodeCustomReps(e.cardioMinutes)
                com.mhurston.ascendant.domain.CardioActivity.entries.forEach { act ->
                    EditRow(act.label, cardioMin[act.id] ?: 0, step = 15, unit = " min") { onAddCardioMinutes(act.id, it) }
                }

                Spacer(Modifier.height(8.dp))
                // Energy: fix a past day's intake, or record/correct a weigh-in. Each value carries
                // forward to later days until the next entry, so days after an entry SHOW it (marked
                // "carried") rather than reading blank — editing here re-anchors from this day on.
                Caption("Energy")
                // Calories burned by activity this day (gross) — read-only, computed from the
                // logged work + tracked steps, so history shows the full picture.
                ReadOnlyRow("Calories burned", "${caloriesBurned.grouped()} kcal")
                // Doctor-guideline minutes for this day (vigorous counted double); the brisk
                // part comes from Health Connect minutes at 100+ steps a minute.
                ReadOnlyRow("Doctor minutes", "$guidelineMinutes min")
                if (e.briskStepMinutes > 0) {
                    Caption("includes ${e.briskStepMinutes} brisk walking min from steps")
                }
                val metric = unitSystem == com.mhurston.ascendant.domain.UnitSystem.METRIC
                val wUnit = if (metric) "kg" else "lb"
                val shownWeight = if (carriedWeightKg > 0.0) {
                    val w = if (metric) carriedWeightKg
                        else com.mhurston.ascendant.domain.Units.kgToLbs(carriedWeightKg)
                    if (w == Math.floor(w)) w.toInt().toString()
                    else String.format(java.util.Locale.US, "%.1f", w)
                } else ""
                SetValueRow(
                    "Weigh-in ($wUnit)", shownWeight,
                    inherited = !weightLoggedToday, decimal = true
                ) { entered ->
                    val v = entered.toDoubleOrNull() ?: 0.0
                    val kg = when {
                        v <= 0.0 -> 0.0
                        metric -> v
                        else -> com.mhurston.ascendant.domain.Units.lbsToKg(v)
                    }
                    onSetWeight(kg)
                }
                SetValueRow(
                    "Intake (kcal)",
                    if (carriedConsumed >= 0) carriedConsumed.toString() else "",
                    inherited = !consumedLoggedToday, decimal = false
                ) { entered -> onSetConsumed(entered.toIntOrNull() ?: -1) }

                Spacer(Modifier.height(8.dp))
                // One-off activities — logged to THIS day only, kept in history forever.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Caption("One-offs (this day only)")
                    AddLink("One-off") { showOneOff = true }
                }
                WorkoutDayEntity.decodeOneOffs(e.oneOffs).forEachIndexed { i, o ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { editingOneOff = i to o }) {
                            BodyText(o.name)
                            val label = o.metricsLabel(unitSystem)
                            if (label.isNotEmpty()) {
                                Caption(label)
                            }
                        }
                        Text("+${o.kcal} XP", color = XpGold, style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold)
                        EditIcon { editingOneOff = i to o }
                        RemoveIcon { onRemoveOneOff(i) }
                    }
                }

                Spacer(Modifier.height(8.dp))
                // Pinned recurring custom exercises — rep-based, available every day.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Caption("Extra work (no goal) 📌")
                    AddLink("Exercise") { showAddCustom = true }
                }
                // Customs that fill a goal are edited in that goal's group above. Here: the
                // extra-only ones, plus reps left on an exercise since re-pointed at Cardio (they
                // still burn calories). Archived ones appear only on days they were logged.
                customExercises
                    .filter { !it.archived || (customReps[it.id] ?: 0) > 0 }
                    .filter { it.goal == com.mhurston.ascendant.domain.ExerciseGoal.NONE ||
                        (it.goal == com.mhurston.ascendant.domain.ExerciseGoal.CARDIO &&
                            (customReps[it.id] ?: 0) > 0) }
                    .forEach { ex ->
                        EditRow(ex.name, customReps[ex.id] ?: 0) { onAddCustomReps(ex.id, it) }
                    }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = com.mhurston.ascendant.ui.theme.DangerRed)
                ) { Text("Reset this day") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        // Every tap saves as you go; this puts the day back to how it was when it opened.
        dismissButton = {
            TextButton(onClick = onUndo, enabled = canUndo) { Text("Undo changes") }
        }
    )
}

/** Name + goal entry for creating a custom exercise. The goal decides whether its reps only
 *  burn calories (NONE) or also fill one of the daily goals, and can be changed later from the
 *  exercise's card on the Train tab. */
@Composable
private fun AddCustomExerciseDialog(
    onAdd: (String, com.mhurston.ascendant.domain.ExerciseGoal) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var goal by remember {
        mutableStateOf(com.mhurston.ascendant.domain.ExerciseGoal.NONE)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add custom exercise") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Caption("Reps always burn calories (= XP). Pick a goal to also have them count " +
                    "toward your completion % and stats.")
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    label = { Text("Name (e.g. Pull-ups, Plank sec)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Caption("Counts toward")
                com.mhurston.ascendant.domain.ExerciseGoal.entries.forEach { g ->
                    GoalOptionRow(g.label, g == goal) { goal = g }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onAdd(name.trim(), goal) }) {
                Text("Add", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** A group heading in the day editor, matching the Train tab's sections. */
@Composable
private fun GroupHeader(title: String, total: String) {
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = AuraCyan,
            fontWeight = FontWeight.Bold)
        if (total.isNotEmpty()) Text(total, style = MaterialTheme.typography.labelMedium,
            color = TextDim, fontWeight = FontWeight.Bold)
    }
}

/** One loggable row with the Train tab's controls: +step, −step, and a typed amount with Add. */
@Composable
private fun EditRow(name: String, value: Int, step: Int = 10, unit: String = "", onAdd: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            // Flexible so long names (e.g. "Standing Dumbbell Chest Fly") wrap.
            BodyText(name, modifier = Modifier.weight(1f))
            Text("$value$unit", style = MaterialTheme.typography.labelMedium, color = AuraCyan,
                fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            SmallBtn("+$step") { onAdd(step) }
            SmallBtn("−$step") { onAdd(-step) }
            NumberField(text, { text = it }, if (unit.isBlank()) "Reps" else "Min",
                modifier = Modifier.weight(1f))
            SmallBtn("Add") {
                text.toIntOrNull()?.let { if (it != 0) onAdd(it) }
                text = ""
            }
        }
    }
}

/** A set-to-a-value row (vs. the +/− delta rows): a labelled numeric field + Set button, for
 *  values you correct outright rather than nudge — a weigh-in or a day's calories. [current] is the
 *  effective value (explicit on this day, or carried forward from an earlier one); [inherited]
 *  marks it as carried so the user knows it isn't anchored here yet. Setting it anchors it to this
 *  day; an empty entry clears it back to its "not logged" sentinel (0 for weight, -1 for calories
 *  — a typed 0 for calories is a real fasting entry), so the carried-forward value applies again. */
@Composable
private fun SetValueRow(
    label: String,
    current: String,
    inherited: Boolean,
    decimal: Boolean,
    onSet: (String) -> Unit
) {
    var text by remember(current) { mutableStateOf(current) }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            BodyText(label)
            val sub = when {
                current.isBlank() -> "not logged"
                inherited -> "$current · carried forward"
                else -> "$current · logged"
            }
            Caption(sub, color = AuraCyan)
        }
        androidx.compose.material3.OutlinedTextField(
            value = text,
            onValueChange = { v ->
                text = v.filter { it.isDigit() || (decimal && it == '.') }.take(6)
            },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = if (decimal) androidx.compose.ui.text.input.KeyboardType.Decimal
                    else androidx.compose.ui.text.input.KeyboardType.Number
            ),
            modifier = Modifier.width(96.dp)
        )
        SmallBtn("Set") { onSet(text) }
    }
}

/** Read-only tracked walking from Health Connect steps — mirrors the dashboard's
 *  "Tracked (steps)" line so history shows steps and step-estimated miles, not just manual. */
@Composable
private fun TrackedWalkRow(steps: Int, trackedMiles: Double) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            BodyText("Tracked (steps)")
            Caption("auto from Health Connect")
        }
        Text("${"%.1f".format(Locale.US, trackedMiles)} mi  ·  ${"%,d".format(Locale.US, steps)} steps",
            style = MaterialTheme.typography.labelMedium, color = AuraCyan, fontWeight = FontWeight.Bold)
    }
}

/** A labelled read-only value row (no controls) — for derived history that isn't hand-editable,
 *  e.g. tracked total or a day's calories burned. */
@Composable
private fun ReadOnlyRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        // Label wraps in the space left; the value never breaks across lines.
        BodyText(label, Modifier.weight(1f).padding(end = 12.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = AuraCyan, fontWeight = FontWeight.Bold,
            maxLines = 1, softWrap = false)
    }
}

@Composable
private fun MilesEditRow(miles: Double, label: String = "Treadmill / manual", onAdd: (Double) -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            BodyText(label, modifier = Modifier.weight(1f))
            Text("${"%.1f".format(Locale.US, miles)} mi", style = MaterialTheme.typography.labelMedium,
                color = AuraCyan, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            SmallBtn("+0.5") { onAdd(0.5) }
            SmallBtn("−0.5") { onAdd(-0.5) }
            NumberField(text, { text = it }, "Miles", decimal = true, modifier = Modifier.weight(1f))
            SmallBtn("Add") {
                text.toDoubleOrNull()?.let { if (it != 0.0) onAdd(it) }
                text = ""
            }
        }
    }
}

@Composable
private fun SmallBtn(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AuraCyan)
    ) { Text(label, style = MaterialTheme.typography.labelMedium) }
}
