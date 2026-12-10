package com.mhurston.ascendant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhurston.ascendant.domain.AchStatus
import com.mhurston.ascendant.domain.Rarity
import com.mhurston.ascendant.ui.theme.AuraCyan
import com.mhurston.ascendant.ui.theme.CrimsonRed
import com.mhurston.ascendant.ui.theme.ManaPurple
import com.mhurston.ascendant.ui.theme.SuccessGreen
import com.mhurston.ascendant.ui.theme.TextDim
import com.mhurston.ascendant.ui.theme.TrackDark
import com.mhurston.ascendant.ui.theme.XpGold

fun rarityColor(r: Rarity): Color = when (r) {
    Rarity.COMMON -> Color(0xFF9AA0A6)
    Rarity.UNCOMMON -> SuccessGreen
    Rarity.RARE -> AuraCyan
    Rarity.EPIC -> ManaPurple
    Rarity.LEGENDARY -> XpGold
    Rarity.MYTHIC -> CrimsonRed
}

@Composable
fun AchievementsScreen(state: UiState, modifier: Modifier = Modifier) {
    val achievements = state.achievements
    val unlocked = achievements.count { it.unlocked }

    // Group by category, ordered by the domain's display order (unknowns appended).
    val byCat = achievements.groupBy { it.def.category }
    val order = com.mhurston.ascendant.domain.Achievements.CATEGORY_ORDER
    val cats = (order.filter { byCat.containsKey(it) } +
        byCat.keys.filterNot { it in order }).distinct()

    // Collapsed by default so the long list is scannable; tap a section to expand it.
    val expanded = remember { mutableStateMapOf<String, Boolean>() }

    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        ScreenTitle("Trophies")
        ScreenSubtitle("$unlocked / ${achievements.size} unlocked")
        Spacer(Modifier.height(12.dp))
        LazyColumn {
            cats.forEach { cat ->
                val rows = byCat[cat].orEmpty().sortedWith(
                    compareByDescending<AchStatus> { it.unlocked }
                        .thenByDescending { it.current.toFloat() / it.target.coerceAtLeast(1) }
                )
                val earned = rows.count { it.unlocked }
                val isOpen = expanded[cat] == true
                item(key = "hdr_$cat") {
                    CategoryHeader(cat, earned, rows.size, isOpen) {
                        expanded[cat] = !isOpen
                    }
                }
                if (isOpen) items(rows, key = { it.def.id }) { AchievementRow(it) }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun CategoryHeader(
    title: String,
    earned: Int,
    total: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val complete = earned == total && total > 0
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onToggle),
        colors = CardDefaults.cardColors(
            containerColor = if (complete) XpGold.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (expanded) "▾" else "▸", color = AuraCyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(10.dp))
            SectionHeader(title, modifier = Modifier.weight(1f))
            Text("$earned / $total", style = MaterialTheme.typography.labelMedium,
                color = if (complete) XpGold else TextDim, fontWeight = FontWeight.Bold)
            if (complete) {
                Spacer(Modifier.size(6.dp))
                Text("✓", color = XpGold, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AchievementRow(st: AchStatus) {
    val color = rarityColor(st.def.rarity)
    val locked = !st.unlocked
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            // Earned rows glow faintly with their rarity tint so they clearly stand apart.
            containerColor = if (locked) MaterialTheme.colorScheme.surface
            else color.copy(alpha = 0.10f)
        )
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Rarity medallion — earned medallions get a filled tint + colored ring.
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (locked) TrackDark else color.copy(alpha = 0.30f))
                    .then(
                        if (locked) Modifier
                        else Modifier.border(1.5.dp, color, RoundedCornerShape(10.dp))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (st.unlocked) "★" else "🔒",
                    color = if (locked) TextDim else color, fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.size(12.dp))
            // Rarity and EARNED sit on the title line, so every progress bar below runs the
            // full width of the card instead of shrinking around a longer rarity name.
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text(
                        st.def.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (locked) TextDim else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.size(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        if (st.unlocked) {
                            Text("✓ EARNED", style = MaterialTheme.typography.labelMedium,
                                color = SuccessGreen, fontWeight = FontWeight.Bold)
                        }
                        Text(st.def.rarity.name, style = MaterialTheme.typography.labelMedium,
                            color = color, fontWeight = FontWeight.Bold)
                    }
                }
                Caption(st.def.desc)
                if (!st.unlocked && st.target > 1) {
                    Spacer(Modifier.height(6.dp))
                    ProgressTrack(fraction = st.current.toFloat() / st.target, color = color)
                    Caption("${st.current.grouped()} / ${st.target.grouped()}")
                }
            }
        }
    }
}
