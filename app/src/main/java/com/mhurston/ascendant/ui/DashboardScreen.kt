package com.mhurston.ascendant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mhurston.ascendant.domain.Progression
import com.mhurston.ascendant.ui.theme.AuraCyan
import com.mhurston.ascendant.ui.theme.DangerRed
import com.mhurston.ascendant.ui.theme.ManaPurple
import com.mhurston.ascendant.ui.theme.TextDim
import com.mhurston.ascendant.ui.theme.XpGold
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    state: UiState,
    onAddReps: (ExerciseKind, Int) -> Unit,
    onAddMiles: (Double) -> Unit,
    modifier: Modifier = Modifier,
    onSetWalkMinutes: (Int) -> Unit = {},
    onQuickLog: () -> Unit,
    onResetToday: () -> Unit,
    onToggleFavVideo: (String) -> Unit,
    onAddUserVideo: (String, String, String) -> Unit,
    onAddCustomReps: (String, Int) -> Unit = { _, _ -> },
    onAddCustomDistance: (String, Double) -> Unit = { _, _ -> },
    onAddCustomMinutes: (String, Int) -> Unit = { _, _ -> },
    onSetCustomCardio: (
        String,
        com.mhurston.ascendant.domain.CardioMode,
        com.mhurston.ascendant.domain.CardioRate,
        com.mhurston.ascendant.domain.CardioIntensity
    ) -> Unit = { _, _, _, _ -> },
    onAddCustomExercise: (String, com.mhurston.ascendant.domain.ExerciseGoal) -> Unit = { _, _ -> },
    onRemoveCustomExercise: (String) -> Unit = {},
    onSetCustomGoal: (String, com.mhurston.ascendant.domain.ExerciseGoal) -> Unit = { _, _ -> },
    onAddPushVariant: (String, Int) -> Unit = { _, _ -> },
    onAddCoreVariant: (String, Int) -> Unit = { _, _ -> },
    onAddCardioMinutes: (String, Int) -> Unit = { _, _ -> },
    onAddOneOff: (com.mhurston.ascendant.domain.OneOff) -> Unit = {},
    onUpdateOneOff: (Int, com.mhurston.ascendant.domain.OneOff) -> Unit = { _, _ -> },
    onRemoveOneOff: (Int) -> Unit = {},
    unitSystem: com.mhurston.ascendant.domain.UnitSystem = com.mhurston.ascendant.domain.UnitSystem.IMPERIAL
) {
    val c = state.character
    val today = state.today
    var confirmReset by remember { mutableStateOf(false) }
    var confirmQuickLog by remember { mutableStateOf(false) }
    // The last one-tap Reset, offered back as "Undo" for a few seconds (null = no offer).
    var undoOffer by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    androidx.compose.runtime.LaunchedEffect(undoOffer) {
        if (undoOffer != null) { kotlinx.coroutines.delay(8_000); undoOffer = null }
    }
    var videoFor by remember { mutableStateOf<String?>(null) }
    // The custom exercise whose daily-goal assignment is being changed (null = picker closed).
    var pickingGoalFor by remember {
        mutableStateOf<com.mhurston.ascendant.domain.CustomExercise?>(null)
    }

    pickingGoalFor?.let { ex ->
        // Re-read the exercise from state each recomposition so the dialog reflects a pick
        // immediately (the captured copy is a snapshot from before the change).
        val live = state.customExercises.firstOrNull { it.id == ex.id } ?: ex
        ExerciseGoalDialog(
            exercise = live,
            onPick = { onSetCustomGoal(live.id, it) },
            onPickCardio = { mode, rate, intensity ->
                onSetCustomCardio(live.id, mode, rate, intensity)
            },
            onDismiss = { pickingGoalFor = null },
            // ex is the exercise as it was when the picker opened, so Cancel puts it back.
            onCancel = {
                onSetCustomGoal(ex.id, ex.goal)
                if (ex.goal == com.mhurston.ascendant.domain.ExerciseGoal.CARDIO)
                    onSetCustomCardio(ex.id, ex.cardioMode, ex.cardioRate, ex.cardioIntensity)
                pickingGoalFor = null
            }
        )
    }

    videoFor?.let { key ->
        VideoDialog(
            exerciseKey = key,
            state = state,
            onToggleFav = onToggleFavVideo,
            onAddUrl = onAddUserVideo,
            onDismiss = { videoFor = null }
        )
    }

    if (confirmQuickLog) {
        AlertDialog(
            onDismissRequest = { confirmQuickLog = false },
            title = { Text("Log a full day?") },
            text = { Text("Sets each of the five lifts to 100 reps for today and tops walking " +
                "up to 5 miles. Use it for a day you trained but didn't log as you went.") },
            confirmButton = {
                TextButton(onClick = { onQuickLog(); confirmQuickLog = false }) {
                    Text("Log it", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmQuickLog = false }) { Text("Cancel") } }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset today?") },
            text = { Text("This clears everything you logged today back to zero. " +
                "Steps synced from Health Connect are kept. " +
                "Your level, history, and other days are unaffected.") },
            confirmButton = {
                TextButton(onClick = { onResetToday(); confirmReset = false }) {
                    Text("Reset", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } }
        )
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalUndoOffer provides { what, undo -> undoOffer = what to undo }
    ) {
    Box(modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column {
                ScreenTitle("Training")
                ScreenSubtitle(c.title)
            }
            RankBadge(c.rank, c.level)
        }

        Spacer(Modifier.height(16.dp))
        XpBar(into = c.xpIntoLevel, forNext = c.xpForNextLevel, level = c.level)

        // Always shown, so the rule is never a surprise. The numbers still describe only the live,
        // still-growing trailing gap — past (interior) decay is already locked in and unstoppable,
        // so counting it into "log today to stop it" would be misleading. With no trailing gap the
        // banner states the rule and says you're current.
        Spacer(Modifier.height(12.dp))
        // Rate is derived from the actual charge, so per-day × days always equals the total.
        DecayBanner(
            idleDays = c.trailingChargedDays,
            penalty = c.trailingPenaltyXp,
            perDay = if (c.trailingPenaltyXp > 0)
                c.trailingPenaltyXp / c.trailingChargedDays.coerceAtLeast(1)
            else com.mhurston.ascendant.domain.Calories.dailyBurnTarget(state.profile).toLong()
        )

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StreakChip("🔥 Strength", c.strengthStreak, Modifier.weight(1f))
            StreakChip("⚡ Activity", c.activityStreak, Modifier.weight(1f))
            StreakChip("★ Perfect", c.perfectStreak, Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))
        QuestSection(state)

        Spacer(Modifier.height(20.dp))
        SectionHeader("Today's Training")
        Caption("100 reps is the goal for each lift, worth 15% of the day each; cardio is " +
            "scored in calories and is worth 25%, because filling it costs far more. Every " +
            "rep and mile burns calories, and calories are XP. Tap a group to log it.")
        Spacer(Modifier.height(4.dp))

        // A pinned custom is assigned to a whole category, not to one exercise slot, so its reps
        // are added at the category level — which is exactly the level completion scores.
        val specs = state.customSpecs
        fun customsFor(goal: com.mhurston.ascendant.domain.ExerciseGoal): List<CustomGoalEntry> {
            val reps = today.customRepsForGoal(goal, specs)
            return state.customExercises.filter { it.goal == goal }.map { ex ->
                CustomGoalEntry(
                    id = ex.id,
                    name = ex.name,
                    reps = reps[ex.id] ?: 0,
                    goal = ex.goal,
                    onAdd = { onAddCustomReps(ex.id, it) },
                    onChangeGoal = { pickingGoalFor = ex }
                )
            }
        }
        fun credited(goal: com.mhurston.ascendant.domain.ExerciseGoal) =
            today.customRepsCredited(goal, specs)

        val upperGoal = com.mhurston.ascendant.domain.ExerciseGoal.UPPER
        val upperReps = today.pushTotal() + today.curls + credited(upperGoal)
        CollapsibleSection("Upper Body", "$upperReps / 200") {
            VariantGoalSection(
                goalName = "Push-ups",
                variants = com.mhurston.ascendant.domain.PushExercise.entries.map { it.id to it.label },
                breakdown = today.pushBreakdown(),
                total = today.pushTotal(),
                onVideosFor = { videoFor = it },
                onAddVariant = onAddPushVariant
            )
            ExerciseRow("Curls", today.curls, { videoFor = "curls" }) {
                onAddReps(ExerciseKind.CURLS, it)
            }
            CategoryCustomsCard("Upper Body", customsFor(upperGoal))
        }
        val coreGoal = com.mhurston.ascendant.domain.ExerciseGoal.CORE
        CollapsibleSection("Core", "${today.coreTotal() + credited(coreGoal)} / 100") {
            VariantGoalSection(
                goalName = "Core",
                variants = com.mhurston.ascendant.domain.CoreExercise.entries.map { it.id to it.label },
                breakdown = today.coreBreakdown(),
                total = today.coreTotal(),
                onVideosFor = { videoFor = it },
                onAddVariant = onAddCoreVariant
            )
            CategoryCustomsCard("Core", customsFor(coreGoal))
        }
        val lowerGoal = com.mhurston.ascendant.domain.ExerciseGoal.LOWER
        val lowerReps = today.squats + today.calfRaises + credited(lowerGoal)
        CollapsibleSection("Lower Body", "$lowerReps / 200") {
            ExerciseRow("Squats", today.squats, { videoFor = "squats" }) {
                onAddReps(ExerciseKind.SQUATS, it)
            }
            ExerciseRow("Calf Raises", today.calfRaises, { videoFor = "calfraises" }) {
                onAddReps(ExerciseKind.CALF_RAISES, it)
            }
            CategoryCustomsCard("Lower Body", customsFor(lowerGoal))
        }
        // Cardio is scored in calories, not miles: five miles cycled is less than half the work
        // of five walked, and the ring now pays each for exactly what it burns. The target is
        // what walking the 5-mile goal burns, so 5 walked miles still fills it exactly.
        val cardioGoal = com.mhurston.ascendant.domain.ExerciseGoal.CARDIO
        val scoredToday = state.todayData
        val cardioKcal = com.mhurston.ascendant.domain.Calories
            .cardioKcal(state.profile, scoredToday).roundToInt()
        val cardioTarget = com.mhurston.ascendant.domain.Calories
            .cardioTarget(state.profile, scoredToday).roundToInt()
        CollapsibleSection("Cardio", "$cardioKcal / $cardioTarget kcal") {
            CardioGoalHeader(kcal = cardioKcal, target = cardioTarget)
            WalkingRow(
                treadmillMiles = today.miles,
                walkMinutes = today.walkMinutes,
                onSetWalkMinutes = onSetWalkMinutes,
                trackedMiles = today.trackedMiles,
                steps = today.passiveSteps,
                kcalPerMile = com.mhurston.ascendant.domain.Calories
                    .walkKcal(state.profile.weightKg, 1.0),
                onVideos = { videoFor = "walking" },
                onAdd = onAddMiles
            )
            // Cardio customs are logged the way they are actually measured — miles for a rower
            // or a bike, minutes for an elliptical or a class.
            val amounts = today.cardioAmounts(specs)
            state.customExercises.filter { it.goal == cardioGoal }.forEach { ex ->
                val amount = amounts[ex.id] ?: 0.0
                CardioCustomRow(
                    exercise = ex,
                    amount = amount,
                    kcal = com.mhurston.ascendant.domain.Calories.walkKcal(
                        state.profile.weightKg, ex.walkEquivalentMiles(amount)
                    ).roundToInt(),
                    onChangeGoal = { pickingGoalFor = ex },
                    onAddMiles = { onAddCustomDistance(ex.id, it) },
                    onAddMinutes = { onAddCustomMinutes(ex.id, it) }
                )
            }
            val cardioMin = com.mhurston.ascendant.data.WorkoutDayEntity.decodeCustomReps(today.cardioMinutes)
            com.mhurston.ascendant.domain.CardioActivity.entries.forEach { act ->
                CardioMinutesRow(
                    label = act.label,
                    minutes = cardioMin[act.id] ?: 0,
                    kcalPerMin = act.met * 3.5 * state.profile.weightKg / 200.0,
                    onVideos = { videoFor = act.id },
                    onAdd = { onAddCardioMinutes(act.id, it) }
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        ExtrasSection(
            // Customs that fill a goal are logged in that goal's section above; Extra Work keeps
            // the calories-only ones so each exercise has exactly one place to log it.
            customExercises = state.customExercises.filter {
                it.goal == com.mhurston.ascendant.domain.ExerciseGoal.NONE
            },
            todayReps = com.mhurston.ascendant.data.WorkoutDayEntity.decodeCustomReps(today.customReps),
            oneOffs = com.mhurston.ascendant.data.WorkoutDayEntity.decodeOneOffs(today.oneOffs),
            weightKg = state.profile.weightKg,
            unitSystem = unitSystem,
            onAddReps = onAddCustomReps,
            onAddExercise = onAddCustomExercise,
            onRemoveExercise = onRemoveCustomExercise,
            onSetGoal = { pickingGoalFor = it },
            onAddOneOff = onAddOneOff,
            onUpdateOneOff = onUpdateOneOff,
            onRemoveOneOff = onRemoveOneOff
        )

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { confirmQuickLog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ManaPurple)
        ) { Text("⚡ Quick-Log Full Day", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { confirmReset = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
        ) { Text("Reset Today") }
        Spacer(Modifier.height(24.dp))
    }
    undoOffer?.let { (what, undo) ->
        UndoBar(
            text = "$what reset",
            onUndo = { undo(); undoOffer = null },
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }
    }
    }
}

/** The short-lived "Undo" offer after a one-tap Reset. */
@Composable
private fun UndoBar(text: String, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = com.mhurston.ascendant.ui.theme.PanelAlt)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            BodyText(text, modifier = Modifier.weight(1f))
            TextButton(onClick = onUndo) {
                Text("Undo", color = AuraCyan, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun QuestSection(state: UiState) {
    val daily = state.quests.filter { it.cadence == com.mhurston.ascendant.domain.Cadence.DAILY }
    val weekly = state.quests.filter { it.cadence == com.mhurston.ascendant.domain.Cadence.WEEKLY }
    val dailyDone = daily.count { it.done }
    val weeklyDone = weekly.count { it.done }
    val allDailyClear = daily.isNotEmpty() && daily.all { it.done }

    CollapsibleSection(
        title = "Daily Quests",
        summary = if (allDailyClear) "ALL CLEAR ✓" else "$dailyDone / ${daily.size}",
        defaultExpanded = false
    ) {
        Caption("Goals layered on today's training. XP comes from calories. These are badges.")
        Spacer(Modifier.height(6.dp))
        daily.forEach { QuestRow(it) }
    }
    CollapsibleSection(
        title = "Weekly Quests",
        summary = "$weeklyDone / ${weekly.size}",
        defaultExpanded = false
    ) {
        weekly.forEach { QuestRow(it) }
    }
}

@Composable
private fun QuestRow(q: com.mhurston.ascendant.domain.Quest) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text((if (q.done) "✓ " else "") + q.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (q.done) XpGold else MaterialTheme.colorScheme.onSurface)
                if (q.done) Text("DONE", style = MaterialTheme.typography.labelMedium,
                    color = XpGold, fontWeight = FontWeight.Bold)
            }
            Caption(q.desc)
            Spacer(Modifier.height(6.dp))
            ProgressTrack(fraction = q.progress, color = if (q.done) XpGold else AuraCyan)
            Caption("${q.current.grouped()} / ${q.target.grouped()}")
        }
    }
}

@Composable
private fun DecayBanner(idleDays: Int, penalty: Long, perDay: Long) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.14f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("⚠ You lose XP every day you don't train", color = DangerRed,
                fontWeight = FontWeight.Bold)
            Caption(
                "A skipped day costs a full day's work (−${perDay.grouped()} XP, the 5-mile cardio " +
                    "goal plus 500 reps); a partial day costs whatever's left of it. " +
                    if (penalty > 0)
                        "${countOf(idleDays, "skipped day")} → −${penalty.grouped()} XP, gone for good. Today isn't " +
                            "counted until midnight. Log anything to stop the loss."
                    else
                        "You're current: nothing is being lost right now. Today isn't counted " +
                            "until midnight. Log anything to keep it that way."
            )
        }
    }
}

@Composable
private fun StreakChip(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StatValue("$value")
            Caption(label)
        }
    }
}

/** One built-in rep goal and its controls. Pinned customs are not shown here: they belong to a
 *  whole category, so they get their own card under the category's built-in exercises. */
@Composable
private fun ExerciseRow(
    name: String,
    current: Int,
    onVideos: () -> Unit,
    onAdd: (Int) -> Unit
) {
    val target = Progression.REP_TARGET
    val over = current - target
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                BodyText(name, modifier = Modifier.weight(1f))
                Text("$current / $target", color = if (current >= target) XpGold else TextDim,
                    fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                FormVideoChip(onVideos)
                if (over > 0) Text("OVERDRIVE +$over", color = XpGold,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            ProgressTrack(
                fraction = (current.toFloat() / target).coerceIn(0f, 1f),
                color = if (current >= target) XpGold else ManaPurple
            )
            Spacer(Modifier.height(8.dp))
            RepControls(current = current, onAdd = onAdd)
        }
    }
}

/** The pinned customs feeding one category, in their own card under that category's built-in
 *  exercises. Their reps are already in the section header's total; this is where they're
 *  logged. Renders nothing when the category has no customs pointed at it. */
@Composable
private fun CategoryCustomsCard(category: String, customs: List<CustomGoalEntry>) {
    if (customs.isEmpty()) return
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Caption("Your exercises counting toward $category.")
            customs.forEach { CustomGoalRow(it) }
        }
    }
}

/** A pinned custom exercise shown inside the goal it feeds: its reps, its controls, and a link
 *  back to the goal picker so it can be re-pointed or dropped back to extra-only. */
internal data class CustomGoalEntry(
    val id: String,
    val name: String,
    val reps: Int,
    val goal: com.mhurston.ascendant.domain.ExerciseGoal,
    val onAdd: (Int) -> Unit,
    val onChangeGoal: () -> Unit
)

@Composable
private fun CustomGoalRow(entry: CustomGoalEntry) {
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            BodyText(entry.name,
                color = if (entry.reps > 0) MaterialTheme.colorScheme.onSurface else TextDim)
            Text("  📌", style = MaterialTheme.typography.labelMedium)
        }
        Text("${entry.reps}", color = if (entry.reps > 0) AuraCyan else TextDim,
            fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(6.dp))
    GoalChip(goalChipLabel(entry.goal)) { entry.onChangeGoal() }
    Spacer(Modifier.height(6.dp))
    RepControls(current = entry.reps, onAdd = entry.onAdd)
}

/** A single rep goal satisfied by any of several equivalent exercises (Upper Body, Core).
 *  The collapsible section header owns the group name — this card deliberately has no title
 *  of its own. Each variant has its own controls and its own form-video chip (VideoCatalog
 *  keys match the variant ids); all reps sum 1:1 toward the single target. */
@Composable
private fun VariantGoalSection(
    goalName: String,
    variants: List<Pair<String, String>>, // id to label
    breakdown: Map<String, Int>,
    total: Int,
    onVideosFor: (String) -> Unit,
    onAddVariant: (String, Int) -> Unit
) {
    val target = Progression.REP_TARGET
    val over = total - target
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BodyText(goalName, modifier = Modifier.weight(1f))
                Text("$total / $target", color = if (total >= target) XpGold else TextDim,
                    fontWeight = FontWeight.Bold)
            }
            Caption("Any of these count toward it.")
            if (over > 0) {
                Spacer(Modifier.height(2.dp))
                Text("OVERDRIVE +$over", color = XpGold,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.End))
            }
            Spacer(Modifier.height(6.dp))
            ProgressTrack(
                fraction = (total.toFloat() / target).coerceIn(0f, 1f),
                color = if (total >= target) XpGold else ManaPurple
            )
            variants.forEach { (id, label) ->
                val reps = breakdown[id] ?: 0
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    BodyText(label, modifier = Modifier.weight(1f),
                        color = if (reps > 0) MaterialTheme.colorScheme.onSurface else TextDim)
                    Text("$reps", color = if (reps > 0) AuraCyan else TextDim,
                        fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    FormVideoChip { onVideosFor(id) }
                }
                Spacer(Modifier.height(4.dp))
                RepControls(current = reps, onAdd = { onAddVariant(id, it) })
            }
        }
    }
}

/** The Cardio goal itself: one calorie total for every kind of cardio the day logged, against
 *  what walking the 5-mile goal burns. Calories rather than miles because a cycled mile is worth
 *  about a third of a walked one, and the old miles-only goal paid them the same. */
@Composable
private fun CardioGoalHeader(kcal: Int, target: Int) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Caption("Each counts for what it burns.", modifier = Modifier.weight(1f))
                Text("$kcal / $target kcal", color = if (kcal >= target) XpGold else TextDim,
                    fontWeight = FontWeight.Bold)
            }
            val over = kcal - target
            if (over > 0) {
                Spacer(Modifier.height(2.dp))
                Text("OVERDRIVE +$over", color = XpGold,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.End))
            }
            Spacer(Modifier.height(6.dp))
            ProgressTrack(
                fraction = if (target <= 0) 0f else (kcal.toFloat() / target).coerceIn(0f, 1f),
                color = if (kcal >= target) XpGold else AuraCyan
            )
            Spacer(Modifier.height(6.dp))
            Caption("Target = walking ${"%.0f".format(Progression.MILE_TARGET)} miles.")
        }
    }
}

/** A pinned custom pointed at Cardio. It is logged the way it is actually measured — miles for
 *  a rower or a bike, minutes for an elliptical or a class — and shows the calories that is
 *  worth, which is what fills the goal. */
@Composable
private fun CardioCustomRow(
    exercise: com.mhurston.ascendant.domain.CustomExercise,
    amount: Double,
    kcal: Int,
    onChangeGoal: () -> Unit,
    onAddMiles: (Double) -> Unit,
    onAddMinutes: (Int) -> Unit
) {
    val byTime = exercise.cardioMode == com.mhurston.ascendant.domain.CardioMode.MINUTES
    val shown =
        if (byTime) "${amount.roundToInt()} min"
        else "${"%.1f".format(java.util.Locale.US, amount)} mi"
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    BodyText(exercise.name,
                        color = if (amount > 0) MaterialTheme.colorScheme.onSurface else TextDim)
                    Text("  📌", style = MaterialTheme.typography.labelMedium)
                }
                Text(shown, color = if (amount > 0) AuraCyan else TextDim,
                    fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Caption(
                    if (byTime) exercise.cardioIntensity.label else exercise.cardioRate.label,
                    modifier = Modifier.weight(1f)
                )
                if (kcal > 0) Text("≈$kcal kcal", color = XpGold,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            GoalChip(goalChipLabel(exercise.goal)) { onChangeGoal() }
            Spacer(Modifier.height(6.dp))
            if (byTime) MinuteControls(minutes = amount.roundToInt(), onAdd = onAddMinutes)
            else MileControls(miles = amount, onAdd = onAddMiles)
        }
    }
}

/** Time-based cardio (bike/swim): logged in minutes, shown with its calorie/XP estimate.
 *  Does not count toward the walking-miles goal — it's its own calorie earner. */
@Composable
private fun CardioMinutesRow(label: String, minutes: Int, kcalPerMin: Double,
                             onVideos: () -> Unit, onAdd: (Int) -> Unit) {
    val kcal = (kcalPerMin * minutes).roundToInt()
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                BodyText(label, modifier = Modifier.weight(1f))
                Text("$minutes min", color = if (minutes > 0) AuraCyan else TextDim,
                    fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                FormVideoChip(onVideos)
                // kcal, not "XP", so it reads against the Cardio goal above — same number
                // either way, since 1 kcal = 1 XP.
                if (minutes > 0) Text("≈$kcal kcal", color = XpGold,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            MinuteControls(minutes = minutes, onAdd = onAdd)
        }
    }
}

/** +15 / −15 minute steps, a free-text minutes entry, and a reset. */
@Composable
private fun MinuteControls(minutes: Int, onAdd: (Int) -> Unit) {
    var custom by remember { mutableStateOf("") }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AddBtn("+15 min", Modifier.weight(1f)) { onAdd(15) }
            AddBtn("−15 min", Modifier.weight(1f)) { onAdd(-15) }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberField(custom, { custom = it }, "Minutes", modifier = Modifier.weight(1.4f))
            AddBtn("Add", Modifier.weight(1f)) {
                custom.toIntOrNull()?.let { if (it != 0) onAdd(it) }
                custom = ""
            }
            val offerUndo = LocalUndoOffer.current
            AddBtn("Reset", Modifier.weight(1f), contentColor = DangerRed) {
                if (minutes != 0) { val was = minutes; onAdd(-was); offerUndo(countOf(was, "minute")) { onAdd(was) } }
            }
        }
    }
}

/** Walking = cumulative total of two sources toward the 5-mile goal:
 *  - "Tracked" — estimated from Health Connect steps (~2000 steps/mi), read-only.
 *  - "Treadmill / manual" — logged by hand for walking done off-phone (e.g. a treadmill).
 *  Only the manual part is editable; the header shows the combined total + goal. */
@Composable
private fun WalkingRow(
    treadmillMiles: Double,
    walkMinutes: Int,
    onSetWalkMinutes: (Int) -> Unit,
    trackedMiles: Double,
    steps: Int,
    kcalPerMile: Double,
    onVideos: () -> Unit,
    onAdd: (Double) -> Unit
) {
    val total = treadmillMiles + trackedMiles
    val over = total - Progression.MILE_TARGET
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                BodyText("Walking", modifier = Modifier.weight(1f))
                Text("${"%.1f".format(java.util.Locale.US, total)} / 5.0 mi",
                    color = if (total >= Progression.MILE_TARGET) XpGold else TextDim,
                    fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                FormVideoChip(onVideos)
                val kcal = (total * kcalPerMile).roundToInt()
                if (kcal > 0) Text("≈$kcal kcal", color = XpGold,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                else if (over > 0) Text("OVERDRIVE +${"%.1f".format(java.util.Locale.US, over)}mi",
                    color = XpGold,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            ProgressTrack(
                fraction = (total / Progression.MILE_TARGET).coerceIn(0.0, 1.0).toFloat(),
                color = if (total >= Progression.MILE_TARGET) XpGold else AuraCyan
            )

            // Breakdown: tracked (steps) appears once anything has synced.
            if (steps > 0) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    BodyText("Tracked (steps)", modifier = Modifier.weight(1f))
                    Text("${"%.1f".format(java.util.Locale.US, trackedMiles)} mi  ·  " +
                        "${"%,d".format(java.util.Locale.US, steps)} steps",
                        color = AuraCyan, fontWeight = FontWeight.Bold)
                }
                Caption("Auto from Health Connect.")
            }

            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                BodyText("Treadmill / manual",
                    color = if (treadmillMiles > 0) MaterialTheme.colorScheme.onSurface else TextDim)
                Text("${"%.1f".format(java.util.Locale.US, treadmillMiles)} mi",
                    color = if (treadmillMiles > 0) AuraCyan else TextDim, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            MileControls(miles = treadmillMiles, onAdd = onAdd)
            // Optional: how long those miles took. Only the Log tab's doctor-guideline minutes
            // read it (a fast 4.5+ mph walk counts double); calories and XP come from the miles.
            if (treadmillMiles > 0) {
                Spacer(Modifier.height(10.dp))
                var minText by remember(walkMinutes) {
                    mutableStateOf(if (walkMinutes > 0) walkMinutes.toString() else "")
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1.4f)) {
                        Caption("Time for these miles (optional)")
                        Caption(if (walkMinutes > 0) "$walkMinutes min" else "not entered",
                            color = if (walkMinutes > 0) AuraCyan else TextDim)
                    }
                    NumberField(minText, { minText = it }, "Min", decimal = false,
                        modifier = Modifier.weight(1f))
                    AddBtn("Set", Modifier.weight(0.8f)) {
                        onSetWalkMinutes(minText.toIntOrNull() ?: 0)
                    }
                }
            }
        }
    }
}

/** A tappable group header that expands/collapses its content. Keeps the Train tab short:
 *  body-part groups are collapsed by default with a one-line summary, tap to log. */
@Composable
private fun CollapsibleSection(
    title: String,
    summary: String = "",
    defaultExpanded: Boolean = false,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(defaultExpanded) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (expanded) "▾" else "▸", color = AuraCyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            SectionHeader(title, modifier = Modifier.weight(1f))
            if (summary.isNotEmpty()) Text(summary, style = MaterialTheme.typography.labelMedium,
                color = TextDim, fontWeight = FontWeight.Bold)
            action?.let { Spacer(Modifier.width(12.dp)); it() }
        }
        if (expanded) content()
    }
}

/** A small, obvious tappable pill for opening the form-video dialog. */
@Composable
private fun FormVideoChip(onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, AuraCyan.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text("▶ Videos", color = AuraCyan, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold)
    }
}

/** What a custom exercise counts toward, as the label of the chip that changes it. */
internal fun goalChipLabel(goal: com.mhurston.ascendant.domain.ExerciseGoal): String =
    if (goal == com.mhurston.ascendant.domain.ExerciseGoal.NONE) "🎯 Counts toward: no goal (XP only)"
    else "🎯 Counts toward: ${goal.label}"

/** Bordered chip for a custom exercise's goal assignment. Same shape and hit area as
 *  [FormVideoChip] so it reads as a button, not a caption. */
@Composable
private fun GoalChip(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, ManaPurple, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = ManaPurple, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold)
    }
}

/** Extras: pinned recurring custom exercises (rep-based) + per-day one-off activities
 *  (calorie-based). One-offs live only on today; pinning promotes one to a daily option. */
@Composable
private fun ExtrasSection(
    customExercises: List<com.mhurston.ascendant.domain.CustomExercise>,
    todayReps: Map<String, Int>,
    oneOffs: List<com.mhurston.ascendant.domain.OneOff>,
    weightKg: Double,
    unitSystem: com.mhurston.ascendant.domain.UnitSystem,
    onAddReps: (String, Int) -> Unit,
    onAddExercise: (String, com.mhurston.ascendant.domain.ExerciseGoal) -> Unit,
    onRemoveExercise: (String) -> Unit,
    onSetGoal: (com.mhurston.ascendant.domain.CustomExercise) -> Unit,
    onAddOneOff: (com.mhurston.ascendant.domain.OneOff) -> Unit,
    onUpdateOneOff: (Int, com.mhurston.ascendant.domain.OneOff) -> Unit,
    onRemoveOneOff: (Int) -> Unit
) {
    var showOneOff by remember { mutableStateOf(false) }
    var editingOneOff by remember { mutableStateOf<Pair<Int, com.mhurston.ascendant.domain.OneOff>?>(null) }
    var removing by remember { mutableStateOf<com.mhurston.ascendant.domain.CustomExercise?>(null) }

    if (showOneOff) {
        OneOffDialog(
            weightKg = weightKg,
            unitSystem = unitSystem,
            onAdd = { oneOff, pin ->
                onAddOneOff(oneOff)
                // Pinning creates it as extra-only; point it at a goal from the card below.
                if (pin) onAddExercise(oneOff.name, com.mhurston.ascendant.domain.ExerciseGoal.NONE)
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

    removing?.let { ex ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Unpin \"${ex.name}\"?") },
            text = { Text("Removes it from your daily options. Days you already logged it keep " +
                "their entry (visible in the Log), and the XP you earned stays.") },
            confirmButton = {
                TextButton(onClick = { onRemoveExercise(ex.id); removing = null }) {
                    Text("Unpin", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } }
        )
    }

    CollapsibleSection(
        title = "Extra Work",
        summary = countOf(oneOffs.size + customExercises.size, "item"),
        action = { AddLink("One-off") { showOneOff = true } }
    ) {
    Caption("One-offs (a run, a class) are logged to today only. Pin one to make it a daily option.")
    Spacer(Modifier.height(8.dp))

    // Today's one-off activities — each lives only on this day.
    oneOffs.forEachIndexed { i, o ->
        Card(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(Modifier.fillMaxWidth().padding(12.dp),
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
    }

    // Pinned recurring custom exercises — rep-based, available every day.
    customExercises.forEach { ex ->
        val reps = todayReps[ex.id] ?: 0
        val kcal = com.mhurston.ascendant.domain.Calories.strengthKcal(weightKg, reps).roundToInt()
        Card(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        BodyText(ex.name)
                        Text("  📌", style = MaterialTheme.typography.labelMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (reps > 0) Text("≈$kcal XP  ", color = XpGold,
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("$reps", color = if (reps > 0) AuraCyan else TextDim,
                            fontWeight = FontWeight.Bold)
                        Text("  ✕", color = DangerRed, style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.clickable { removing = ex })
                    }
                }
                Spacer(Modifier.height(8.dp))
                GoalChip(goalChipLabel(ex.goal)) { onSetGoal(ex) }
                Spacer(Modifier.height(8.dp))
                RepControls(current = reps, onAdd = { onAddReps(ex.id, it) })
            }
        }
    }

    if (oneOffs.isEmpty() && customExercises.isEmpty()) {
        BodyText("Nothing extra yet. Tap ＋ One-off to log something like a marathon or a yoga class.", color = TextDim)
    }
    }
}

/** Pick which category a custom exercise fills. NONE keeps it calories-only. The choice applies
 *  to every day the exercise was ever logged — credit is resolved when the log is replayed, so
 *  re-pointing it re-scores that history on the spot.
 *
 *  Picking Cardio opens a second question, because cardio is scored in calories: how the
 *  exercise is measured, and what a mile or a minute of it is worth. */
@Composable
internal fun ExerciseGoalDialog(
    exercise: com.mhurston.ascendant.domain.CustomExercise,
    onPick: (com.mhurston.ascendant.domain.ExerciseGoal) -> Unit,
    onPickCardio: (
        com.mhurston.ascendant.domain.CardioMode,
        com.mhurston.ascendant.domain.CardioRate,
        com.mhurston.ascendant.domain.CardioIntensity
    ) -> Unit,
    onDismiss: () -> Unit,
    onCancel: () -> Unit = onDismiss
) {
    val isCardio = exercise.goal == com.mhurston.ascendant.domain.ExerciseGoal.CARDIO
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("\"${exercise.name}\" counts toward") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Caption("Its reps fill that category's goal 1:1, like a built-in exercise, on " +
                    "every day you have logged it. Cardio is the exception: that goal is " +
                    "calories, so a Cardio exercise is logged as distance or time and counts " +
                    "for what it actually burns.")
                Spacer(Modifier.height(8.dp))
                com.mhurston.ascendant.domain.ExerciseGoal.entries.forEach { goal ->
                    GoalOptionRow(goal.label, goal == exercise.goal) { onPick(goal) }
                }
                if (isCardio) {
                    Spacer(Modifier.height(14.dp))
                    SectionHeader("How is it measured?")
                    com.mhurston.ascendant.domain.CardioMode.entries.forEach { mode ->
                        GoalOptionRow(mode.label, mode == exercise.cardioMode) {
                            onPickCardio(mode, exercise.cardioRate, exercise.cardioIntensity)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (exercise.cardioMode == com.mhurston.ascendant.domain.CardioMode.DISTANCE) {
                        SectionHeader("What is a mile of it worth?")
                        Caption("A cycled mile burns about a third of a walked one, so the pace " +
                            "decides how much of the goal each mile fills.")
                        com.mhurston.ascendant.domain.CardioRate.entries.forEach { rate ->
                            GoalOptionRow(rate.label, rate == exercise.cardioRate) {
                                onPickCardio(exercise.cardioMode, rate, exercise.cardioIntensity)
                            }
                        }
                    } else {
                        SectionHeader("How hard is it?")
                        Caption("Sets the burn per minute, the same way Bike Riding and " +
                            "Swimming are already scored.")
                        com.mhurston.ascendant.domain.CardioIntensity.entries.forEach { level ->
                            GoalOptionRow(level.label, level == exercise.cardioIntensity) {
                                onPickCardio(exercise.cardioMode, exercise.cardioRate, level)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } }
    )
}

/** One selectable goal in a picker. Drawn as an outlined, filled-when-selected row so it reads
 *  as a button — a bare radio glyph and a line of text did not. Shared by both goal pickers. */
@Composable
internal fun GoalOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ManaPurple.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) ManaPurple else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (selected) "●  " else "○  ", color = if (selected) ManaPurple else TextDim)
            BodyText(label, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Free-form one-off entry: name + any of reps / distance / calories. Reps and distance drive a
 *  live calorie estimate (same strength & walk/run/bike models the rest of the app uses); leave
 *  Calories blank to bank that estimate, or type a number to override it (e.g. a hard bike ride
 *  the moderate-pace estimate underrates). Calories are the XP source (1 kcal = 1 XP).
 *
 *  Pass [initial] to edit an existing entry: the fields are pre-filled (Calories shows the value
 *  it already banked), the title/button switch to "Edit"/"Save", and the pin option is hidden
 *  (pinning only applies to brand-new one-offs). */
@Composable
internal fun OneOffDialog(
    weightKg: Double,
    unitSystem: com.mhurston.ascendant.domain.UnitSystem = com.mhurston.ascendant.domain.UnitSystem.IMPERIAL,
    initial: com.mhurston.ascendant.domain.OneOff? = null,
    onAdd: (com.mhurston.ascendant.domain.OneOff, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val editing = initial != null
    val metric = unitSystem == com.mhurston.ascendant.domain.UnitSystem.METRIC
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var repsText by remember {
        mutableStateOf(initial?.reps?.takeIf { it > 0 }?.toString() ?: "")
    }
    // distText is in the user's units (mi or km); we convert to stored miles below.
    var distText by remember {
        mutableStateOf(
            initial?.distanceMi?.takeIf { it > 0.0 }?.let {
                val shown = if (metric) com.mhurston.ascendant.domain.Units.milesToKm(it) else it
                if (shown == Math.floor(shown)) shown.toInt().toString()
                else String.format(java.util.Locale.US, "%.2f", shown).trimEnd('0').trimEnd('.')
            } ?: ""
        )
    }
    // For an existing entry the stored kcal is the value it banked; surface it as the (editable)
    // override so the user sees and can change exactly what it earns.
    var kcalText by remember {
        mutableStateOf(initial?.kcal?.takeIf { it > 0 }?.toString() ?: "")
    }
    // Re-open with the activity the entry was logged as, so "use estimate" after an edit
    // recomputes with the right model (a run edited later must not re-estimate as a walk).
    var activity by remember {
        mutableStateOf(com.mhurston.ascendant.domain.DistanceActivity.forId(initial?.activityId ?: ""))
    }
    var minutesText by remember {
        mutableStateOf(initial?.minutes?.takeIf { it > 0 }?.toString() ?: "")
    }
    var pin by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }

    val reps = repsText.toIntOrNull() ?: 0
    val enteredDist = distText.toDoubleOrNull() ?: 0.0
    val miles = if (metric) com.mhurston.ascendant.domain.Units.kmToMiles(enteredDist) else enteredDist
    val estimate = Math.round(
        com.mhurston.ascendant.domain.Calories.strengthKcal(weightKg, reps) +
            com.mhurston.ascendant.domain.Calories.distanceKcal(weightKg, miles, activity.kcalPerKgPerMile)
    ).toInt()
    val manualKcal = kcalText.toIntOrNull()
    val finalKcal = manualKcal ?: estimate
    val hasMetrics = reps > 0 || miles > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing) "Edit one-off" else "Log a one-off") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Caption("A single activity for today: a bike ride, a lifting set, a class. " +
                    "Fill any fields; calories become XP (1 kcal = 1 XP).")
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40); nameError = false },
                    singleLine = true,
                    isError = nameError,
                    label = { Text("Activity name (required)") },
                    supportingText = if (nameError) {
                        { Text("Enter a name to save this activity", color = DangerRed) }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = repsText,
                    onValueChange = { v -> repsText = v.filter { it.isDigit() }.take(5) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Reps (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = distText,
                    onValueChange = { v ->
                        // digits + a single decimal point
                        val cleaned = v.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) distText = cleaned.take(6)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text("Distance in ${if (metric) "kilometers" else "miles"} (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (miles > 0.0) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.mhurston.ascendant.domain.DistanceActivity.entries.forEach { a ->
                            val selected = a == activity
                            Text(
                                a.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) ManaPurple else TextDim,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { activity = a }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                // Time only feeds the doctor-guideline minutes on the Log tab; calories (XP)
                // still come from reps/distance or the number typed below.
                androidx.compose.material3.OutlinedTextField(
                    value = minutesText,
                    onValueChange = { v -> minutesText = v.filter { it.isDigit() }.take(4) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Minutes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = kcalText,
                    onValueChange = { v -> kcalText = v.filter { it.isDigit() }.take(5) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Calories (blank = use estimate)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (finalKcal <= 0 && manualKcal == null) {
                    Text("Enter reps, distance, or calories to earn XP. Minutes count toward " +
                        "the doctor goal on the Log tab.",
                        color = TextDim, style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold)
                } else {
                    Text("Will bank +$finalKcal XP" + if (manualKcal != null) "  ·  manual" else "",
                        color = XpGold, style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold)
                    // Live estimate from the current reps/distance — updates as you edit. When a
                    // manual calorie value is overriding it, offer a one-tap way to adopt it.
                    if (manualKcal != null && hasMetrics && estimate > 0 && estimate != manualKcal) {
                        Spacer(Modifier.height(4.dp))
                        Text("↻ Use estimate from reps/distance: +$estimate XP",
                            color = ManaPurple, style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.clickable { kcalText = "" })
                    }
                }
                if (!editing) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { pin = !pin }) {
                        Text(if (pin) "☑" else "☐", color = ManaPurple,
                            style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(8.dp))
                        BodyText("Also pin as a daily option (recurring)")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isBlank()) nameError = true
                    else onAdd(
                        com.mhurston.ascendant.domain.OneOff(
                            name.trim(), finalKcal, miles, reps,
                            activityId = if (miles > 0.0) activity.name else "",
                            minutes = minutesText.toIntOrNull() ?: 0
                        ),
                        pin
                    )
                }
            ) { Text(if (editing) "Save" else "Add", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Recording controls: +10 / −10, a free-text custom entry, and a reset. */
@Composable
private fun RepControls(current: Int, onAdd: (Int) -> Unit) {
    var custom by remember { mutableStateOf("") }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AddBtn("+10", Modifier.weight(1f)) { onAdd(10) }
            AddBtn("−10", Modifier.weight(1f)) { onAdd(-10) }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberField(custom, { custom = it }, "Enter reps", modifier = Modifier.weight(1.4f))
            AddBtn("Add", Modifier.weight(1f)) {
                custom.toIntOrNull()?.let { if (it != 0) onAdd(it) }
                custom = ""
            }
            val offerUndo = LocalUndoOffer.current
            AddBtn("Reset", Modifier.weight(1f), contentColor = DangerRed) {
                if (current != 0) { val was = current; onAdd(-was); offerUndo(countOf(was, "rep")) { onAdd(was) } }
            }
        }
    }
}

/** Walking variant: decimal entry for miles. */
@Composable
private fun MileControls(miles: Double, onAdd: (Double) -> Unit) {
    var custom by remember { mutableStateOf("") }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AddBtn("+0.5", Modifier.weight(1f)) { onAdd(0.5) }
            AddBtn("−0.5", Modifier.weight(1f)) { onAdd(-0.5) }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberField(custom, { custom = it }, "Miles", decimal = true, modifier = Modifier.weight(1.4f))
            AddBtn("Add", Modifier.weight(1f)) {
                custom.toDoubleOrNull()?.let { if (it != 0.0) onAdd(it) }
                custom = ""
            }
            val offerUndo = LocalUndoOffer.current
            AddBtn("Reset", Modifier.weight(1f), contentColor = DangerRed) {
                if (miles != 0.0) {
                    val was = miles; onAdd(-was)
                    offerUndo("${"%.1f".format(java.util.Locale.US, was)} mi") { onAdd(was) }
                }
            }
        }
    }
}

/** Compact bordered numeric entry — type any value (e.g. "12") and tap Add. */
@Composable
internal fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    decimal: Boolean = false
) {
    BasicTextField(
        value = value,
        onValueChange = { input ->
            onValueChange(input.filter { it.isDigit() || (decimal && it == '.') }.take(6))
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = AuraCyan),
        cursorBrush = SolidColor(AuraCyan),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number
        ),
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, TextDim.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = TextDim, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                }
                inner()
            }
        }
    )
}

@Composable
private fun AddBtn(
    label: String,
    modifier: Modifier = Modifier,
    contentColor: Color = AuraCyan,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor)
    ) { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
}
