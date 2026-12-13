package com.mhurston.ascendant.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mhurston.ascendant.domain.Calories
import com.mhurston.ascendant.domain.Profile
import com.mhurston.ascendant.domain.Sex
import com.mhurston.ascendant.domain.UnitSystem
import com.mhurston.ascendant.domain.Units
import com.mhurston.ascendant.ui.theme.AuraCyan
import com.mhurston.ascendant.ui.theme.DangerRed
import com.mhurston.ascendant.ui.theme.ManaPurple
import com.mhurston.ascendant.ui.theme.TextDim
import com.mhurston.ascendant.ui.theme.XpGold
import kotlin.math.roundToInt

@Composable
fun EnergyScreen(
    state: UiState,
    onSaveProfile: (Profile) -> Unit,
    onSetConsumed: (Int) -> Unit,
    onResetGoalStart: (Double) -> Unit,
    modifier: Modifier = Modifier,
    onSetWeightToday: (Double) -> Unit = {},
    unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    onSetUnit: (UnitSystem) -> Unit = {},
    reminderEnabled: Boolean = false,
    onSetReminder: (Boolean) -> Unit = {},
    passiveSyncEnabled: Boolean = false,
    lastPassiveSync: String? = null,
    onSetPassiveSync: (Boolean) -> Unit = {}
) {
    val p = state.profile
    val imperial = unitSystem == UnitSystem.IMPERIAL

    var sex by remember(p) { mutableStateOf(p.sex) }
    var age by remember(p) { mutableStateOf(p.age.toString()) }
    // Weight/goal fields are in the active display unit; height for imperial uses ft+in.
    var weightStr by remember(p, unitSystem) {
        mutableStateOf(if (imperial) wholeStr(Units.kgToLbs(p.weightKg)) else trimNum(p.weightKg))
    }
    var goalStr by remember(p, unitSystem) {
        mutableStateOf(
            if (p.goalWeightKg <= 0) ""
            else if (imperial) wholeStr(Units.kgToLbs(p.goalWeightKg)) else trimNum(p.goalWeightKg)
        )
    }
    var heightCmStr by remember(p, unitSystem) { mutableStateOf(trimNum(p.heightCm)) }
    val (ft0, in0) = Units.cmToFeetInches(p.heightCm)
    var feetStr by remember(p, unitSystem) { mutableStateOf(ft0.toString()) }
    var inchStr by remember(p, unitSystem) { mutableStateOf(in0.toString()) }
    // Pre-fill with today's carried-forward intake (the last value entered, still in effect for
    // today's diet XP) so a new day starts from yesterday's number — edit it unless it's right.
    // -1 = nothing entered anywhere yet → blank. An explicit 0 is a fasting day and shows as "0".
    var consumed by remember(state.today.date) {
        mutableStateOf(if (state.todayConsumed >= 0) state.todayConsumed.toString() else "")
    }

    // Convert the display fields back to canonical metric for storage + calorie math.
    val weightKg = if (imperial) Units.lbsToKg(weightStr.toDoubleOrNull() ?: 0.0) else (weightStr.toDoubleOrNull() ?: 0.0)
    val goalKg = if ((goalStr.toDoubleOrNull() ?: 0.0) <= 0) 0.0
        else if (imperial) Units.lbsToKg(goalStr.toDouble()) else goalStr.toDouble()
    val heightCm = if (imperial)
        Units.feetInchesToCm(feetStr.toIntOrNull() ?: 0, inchStr.toIntOrNull() ?: 0)
        else (heightCmStr.toDoubleOrNull() ?: 0.0)

    val liveProfile = Profile(
        sex = sex,
        age = age.toIntOrNull() ?: 0,
        heightCm = heightCm,
        weightKg = weightKg,
        goalWeightKg = goalKg,
        startWeightKg = p.startWeightKg
    )
    // Preview uses the weight currently typed in the form (liveProfile), so clear today's stamped
    // per-day weight — otherwise the estimate would ignore edits until Save re-stamps it.
    val est = Calories.estimate(
        liveProfile, state.today.toDayData(state.customSpecs).copy(weightKg = 0.0),
        consumed.toIntOrNull() ?: 0
    )

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        // Results only on the screen; how they're worked out is behind the ⓘ.
        var showInfo by remember { mutableStateOf(false) }
        if (showInfo) InfoDialog("How this works", listOf(
            "Maintenance is what your body burns in a day before exercise, estimated from your " +
                "age, sex, height and weight.",
            "Resting burn is ${est.bmr.grouped()} kcal. Maintenance adds 7% for everyday movement.",
            "Eat under maintenance to earn XP, over it to lose XP. 1 kcal = 1 XP.",
            "Workouts and steps earn their own XP on top of this.",
            "Enter 0 for a fasted day. Leave it blank if you didn't track."
        )) { showInfo = false }
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { showInfo = true }) {
            ScreenTitle("Energy Balance")
            Spacer(Modifier.width(8.dp))
            Text("ⓘ", style = MaterialTheme.typography.titleLarge, color = ManaPurple)
        }
        Spacer(Modifier.height(12.dp))
        // Results first: what today's food and activity come to. The profile form below
        // feeds these numbers and rarely changes.
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(20.dp)) {
                Stat("Maintenance", "${est.maintenance.grouped()} kcal", XpGold)
                Spacer(Modifier.height(8.dp))
                Stat("Intake", "${est.consumed.grouped()} kcal", AuraCyan)
                Spacer(Modifier.height(8.dp))
                // The same number the day's diet XP uses, so the screen and the XP agree.
                // Shown as a plain amount ("6 kcal under"), never a negative under "Under".
                val over = est.net > 0
                Stat(
                    when { over -> "Over by"; est.net < 0 -> "Under by"; else -> "At maintenance" },
                    "${kotlin.math.abs(est.net).grouped()} kcal",
                    if (over) DangerRed else AuraCyan
                )
                Spacer(Modifier.height(8.dp))
                // Food XP is maintenance minus intake (Calories.dietXp); nothing entered = 0.
                val foodXp = if (consumed.isBlank()) 0 else -est.net
                Stat("Food XP", (if (foodXp > 0) "+" else if (foodXp < 0) "−" else "") +
                    "${kotlin.math.abs(foodXp).grouped()} XP", if (foodXp < 0) DangerRed else XpGold)
            }
        }
        Spacer(Modifier.height(20.dp))

        // Units toggle
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Toggle("US (lb/ft)", imperial, Modifier.weight(1f)) { onSetUnit(UnitSystem.IMPERIAL) }
            Toggle("Metric (kg/cm)", !imperial, Modifier.weight(1f)) { onSetUnit(UnitSystem.METRIC) }
        }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Toggle("Male", sex == Sex.MALE, Modifier.weight(1f)) { sex = Sex.MALE }
            Toggle("Female", sex == Sex.FEMALE, Modifier.weight(1f)) { sex = Sex.FEMALE }
        }
        Spacer(Modifier.height(8.dp))

        NumField("Age (years)", age) { age = it }
        if (imperial) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box1(Modifier.weight(1f)) { NumField("Height (ft)", feetStr) { feetStr = it } }
                Box1(Modifier.weight(1f)) { NumField("Height (in)", inchStr) { inchStr = it } }
            }
            NumField("Weight (lb)", weightStr) { weightStr = it }
            NumField("Goal weight (lb)", goalStr) { goalStr = it }
        } else {
            NumField("Height (cm)", heightCmStr) { heightCmStr = it }
            NumField("Weight (kg)", weightStr) { weightStr = it }
            NumField("Goal weight (kg)", goalStr) { goalStr = it }
        }
        NumField("Intake today (kcal)", consumed) { consumed = it }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                onSaveProfile(liveProfile)
                // Blank = not logged (-1 sentinel, carries forward); a typed 0 = fasted.
                onSetConsumed(consumed.toIntOrNull() ?: -1)
                // Stamp today's weigh-in too, so this weight is anchored to today and later
                // weight changes don't retroactively rewrite past days' energy math.
                if (weightKg > 0.0) onSetWeightToday(weightKg)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ManaPurple)
        ) { Text("Save", fontWeight = FontWeight.Bold) }

        if (p.goalWeightKg > 0 && p.startWeightKg > 0) {
            Spacer(Modifier.height(20.dp))
            WeightGoalCard(p, imperial, onResetGoalStart)
        }


        Spacer(Modifier.height(20.dp))
        HealthConnectCard(
            enabled = passiveSyncEnabled,
            lastSync = lastPassiveSync,
            stepsToday = state.today.passiveSteps,
            onSet = onSetPassiveSync
        )

        Spacer(Modifier.height(20.dp))
        ReminderCard(reminderEnabled, onSetReminder)
        Spacer(Modifier.height(24.dp))
    }
}

/** "Sync steps & activity" toggle — reads passively-tracked steps + active calories from
 *  Health Connect and folds them into XP. Hidden entirely when Health Connect is unavailable. */
@Composable
private fun HealthConnectCard(
    enabled: Boolean,
    lastSync: String?,
    stepsToday: Int,
    onSet: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val available = remember { com.mhurston.ascendant.health.HealthConnect.isAvailable(context) }

    val permLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        com.mhurston.ascendant.health.HealthConnect.permissionContract()
    ) { granted ->
        // Only enable once every read permission we need is actually granted.
        onSet(granted.containsAll(com.mhurston.ascendant.health.HealthConnect.PERMISSIONS))
    }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionHeader("Sync steps & activity")
                    Caption(if (available) "Steps and active calories from your phone or watch"
                        else "Not available on this phone")
                }
                Switch(
                    enabled = available,
                    checked = enabled,
                    onCheckedChange = { want ->
                        if (want) {
                            // Launch the Health Connect permission flow; enable on grant.
                            permLauncher.launch(com.mhurston.ascendant.health.HealthConnect.PERMISSIONS)
                        } else onSet(false)
                    }
                )
            }
            if (available && enabled) {
                Spacer(Modifier.height(10.dp))
                Stat("Steps today", stepsToday.grouped(), AuraCyan)
                Stat("Last synced", formatSyncTime(lastSync), TextDim)
            }
        }
    }
}

/** Human label for the last-sync instant, e.g. "2:14 PM" today or a short date otherwise. */
private fun formatSyncTime(instant: String?): String {
    if (instant.isNullOrBlank()) return "never"
    val t = runCatching { java.time.Instant.parse(instant) }.getOrNull() ?: return "never"
    val ldt = java.time.LocalDateTime.ofInstant(t, java.time.ZoneId.systemDefault())
    val today = java.time.LocalDate.now()
    val timeFmt = java.time.format.DateTimeFormatter.ofPattern("h:mm a")
    return if (ldt.toLocalDate() == today) ldt.format(timeFmt)
    else ldt.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a"))
}

/** Metric fields show one decimal at most ("96.2", "183"), like the whole pounds in US units. */
private fun trimNum(v: Double): String {
    val r = Math.round(v * 10) / 10.0
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
}

private fun wholeStr(v: Double): String = v.roundToInt().toString()

@Composable
private fun Box1(modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier) { content() }
}

@Composable
private fun ReminderCard(enabled: Boolean, onSet: (Boolean) -> Unit) {
    val context = LocalContext.current
    val permLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> onSet(granted) }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionHeader("Daily reminder")
                    // The reminder fires at 00:00 UTC; show that instant on the phone's clock,
                    // which moves an hour with daylight saving.
                    val localTime = java.time.LocalDate.now(java.time.ZoneOffset.UTC).plusDays(1)
                        .atStartOfDay(java.time.ZoneOffset.UTC)
                        .withZoneSameInstant(java.time.ZoneId.systemDefault())
                        .format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.US))
                    Caption("Daily at $localTime")
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { want ->
                        if (want) {
                            if (android.os.Build.VERSION.SDK_INT >= 33 &&
                                !com.mhurston.ascendant.notify.Reminders.hasPermission(context)) {
                                permLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else onSet(true)
                        } else onSet(false)
                    }
                )
            }
        }
    }
}

@Composable
private fun WeightGoalCard(p: Profile, imperial: Boolean, onResetGoalStart: (Double) -> Unit) {
    fun disp(kg: Double): String =
        if (imperial) wholeStr(Units.kgToLbs(kg)) else trimNum(kg)
    val unit = if (imperial) "lb" else "kg"
    val losing = p.startWeightKg >= p.goalWeightKg
    val toGoKg = kotlin.math.abs(p.kgToGoal)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SectionHeader("Weight Goal")
                Text("${(p.goalProgress * 100).toInt()}%", color = XpGold, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            ProgressTrack(fraction = p.goalProgress, color = XpGold, height = 14.dp)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caption("start ${disp(p.startWeightKg)}")
                Text("now ${disp(p.weightKg)} $unit", style = MaterialTheme.typography.labelMedium,
                    color = AuraCyan, fontWeight = FontWeight.Bold)
                Caption("goal ${disp(p.goalWeightKg)}")
            }
            Spacer(Modifier.height(10.dp))
            val msg = when {
                p.goalReached -> "🎉 Goal reached! Set a new one."
                losing -> "${disp(toGoKg)} $unit to lose"
                else -> "${disp(toGoKg)} $unit to gain"
            }
            Text(msg, style = MaterialTheme.typography.bodyLarge,
                color = if (p.goalReached) XpGold else MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            Text("↺ Set current weight as new start",
                style = MaterialTheme.typography.labelMedium, color = ManaPurple,
                modifier = Modifier.clickable { onResetGoalStart(p.weightKg) })
        }
    }
}

@Composable
private fun Toggle(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    // Both choices are visible pills: the selected one filled, the other outlined (same outline
    // as the goal picker). An unselected pill used to be filled with the background color, so it
    // read as plain text, not a button.
    Button(
        onClick = onClick,
        modifier = modifier,
        border = if (selected) null else androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) ManaPurple else Color.Transparent,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    ) { Text(label, maxLines = 1) }
}

@Composable
private fun NumField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { new -> onChange(new.filter { it.isDigit() || it == '.' }) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    )
}

@Composable
private fun Stat(label: String, value: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The label takes what's left and wraps; the number never breaks across lines.
        BodyText(label, Modifier.weight(1f).padding(end = 12.dp))
        Text(value, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge,
            maxLines = 1, softWrap = false)
    }
}
