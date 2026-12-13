package com.mhurston.ascendant.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mhurston.ascendant.domain.Rank
import com.mhurston.ascendant.ui.theme.AuraCyan
import com.mhurston.ascendant.ui.theme.DangerRed
import com.mhurston.ascendant.ui.theme.ManaPurple
import com.mhurston.ascendant.ui.theme.TextDim
import com.mhurston.ascendant.ui.theme.TrackDark
import com.mhurston.ascendant.ui.theme.XpGold

/** The single inline "add" affordance used across the app (one-offs, exercises). Keeping it in
 *  one place guarantees the "＋ X" links look and behave identically everywhere. */
@Composable
fun AddLink(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        "＋ $label",
        color = ManaPurple,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

/** Shared pencil "edit" row action. Padded to a comfortable tap target. */
@Composable
fun EditIcon(onClick: () -> Unit) {
    Text(
        "✎",
        color = ManaPurple,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

/** Shared "✕" remove row action. Padded to a comfortable tap target. */
@Composable
fun RemoveIcon(onClick: () -> Unit) {
    Text(
        "✕",
        color = DangerRed,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}
// The per-day journal (a free-text note on the Train tab and in the Log tab's day editor) was
// removed in v0.6.3: never used once, and the same write-only problem that retired the mood
// selector before it. The `notes` DB column is kept so old backups still restore cleanly.

@Composable
fun LabeledBar(
    label: String,
    value: Int,
    maxValue: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier.padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("$value", style = MaterialTheme.typography.labelMedium, color = color,
                fontWeight = FontWeight.Bold)
        }
        ProgressTrack(
            fraction = if (maxValue <= 0) 0f else (value.toFloat() / maxValue).coerceIn(0f, 1f),
            color = color
        )
    }
}

@Composable
fun ProgressTrack(fraction: Float, color: Color, height: Dp = 10.dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(TrackDark)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.6f))))
        )
    }
}

@Composable
fun XpBar(into: Long, forNext: Long, level: Int) {
    val frac = if (forNext <= 0) 0f else (into.toFloat() / forNext).coerceIn(0f, 1f)
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("LV $level", style = MaterialTheme.typography.labelMedium, color = XpGold,
                fontWeight = FontWeight.Bold)
            Caption("${into.grouped()} / ${forNext.grouped()} XP")
        }
        ProgressTrack(fraction = frac, color = XpGold, height = 12.dp)
    }
}

/** Circular completion ring drawn on a Canvas. completion can exceed 1.0 (overdrive). */
@Composable
fun CompletionRing(
    completion: Double,
    size: Dp = 180.dp,
    centerLabel: String,
    centerSub: String,
    centerColor: Color = AuraCyan
) {
    val frac = completion.coerceIn(0.0, 1.0).toFloat()
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(Modifier.size(size)) {
            val stroke = 22f
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)
            // Track
            drawArc(
                color = TrackDark,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Progress
            drawArc(
                brush = Brush.sweepGradient(listOf(ManaPurple, AuraCyan, XpGold, ManaPurple)),
                startAngle = -90f,
                sweepAngle = 360f * frac,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        // The ring is a fixed size, so its text ignores the phone's font-size setting:
        // at larger text "/ 735 kcal" spilled past the circle.
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale = 1f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(centerLabel, style = MaterialTheme.typography.headlineMedium, color = centerColor,
                    maxLines = 1, softWrap = false)
                Caption(centerSub)
            }
        }
    }
}

@Composable
fun RankBadge(rank: Rank, level: Int) {
    val color = when (rank) {
        Rank.E -> Color(0xFF8A8A99)
        Rank.D -> Color(0xFF59C36A)
        Rank.C -> AuraCyan
        Rank.B -> Color(0xFF4D9BFF)
        Rank.A -> ManaPurple
        Rank.S -> XpGold
        Rank.SS -> Color(0xFFFF8A3D)
        Rank.NATIONAL -> Color(0xFFFF5470)
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Caption("RANK")
            Text(rank.label, color = color, fontWeight = FontWeight.Black,
                fontFamily = com.mhurston.ascendant.ui.theme.Orbitron,
                style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** Shared bar max for a group of stats: the biggest one, so it fills its bar and the rest
 *  land proportionally below it. Every bar in the group must use this SAME max — give each
 *  stat its own and a 12 can draw shorter than an 8. Stacked bars get compared; scale them alike. */
fun statBarMax(vararg values: Int): Int = values.max()

/** A section heading with a tappable ⓘ. Explanations live in the dialog it opens, not as
 *  captions on the screen: screens show results, the ⓘ explains the rules (2026-12-13). */
@Composable
fun InfoHeader(title: String, infoTitle: String = title, info: List<String>, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Row(modifier.clickable { open = true }, verticalAlignment = Alignment.CenterVertically) {
        SectionHeader(title)
        Spacer(Modifier.size(6.dp))
        Text("ⓘ", style = MaterialTheme.typography.titleLarge, color = ManaPurple)
    }
    if (open) InfoDialog(infoTitle, info) { open = false }
}

/** Short explanation dialog: one plain sentence per line. */
@Composable
fun InfoDialog(title: String, lines: List<String>, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lines.forEach { BodyText(it) }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Got it", fontWeight = FontWeight.Bold)
            }
        }
    )
}
