package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.LevelCatalog
import com.denberg28.weld.model.PlayerProfile
import com.denberg28.weld.model.TrainingLevel
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing

// UI — Simplified 12-Level Career List
@Composable
fun LevelSelectScreen(
    profile: PlayerProfile,
    onSelectLevel: (TrainingLevel) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .padding(WeldSpacing.ScreenPadding)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WeldColors.TextPrimary)
            }
            Text("Career Drills", style = MaterialTheme.typography.titleLarge)
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(LevelCatalog.levels, key = { it.id }) { level ->
                val unlocked = LevelCatalog.isUnlocked(level, profile.levelProgress)
                val progress = profile.levelProgress[level.id]
                val stars = progress?.bestStars ?: 0

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (unlocked) WeldColors.CardSteel else WeldColors.ElevatedSteel.copy(alpha = 0.65f))
                        .border(
                            1.dp,
                            if (stars > 0) WeldColors.SafeEmerald.copy(alpha = 0.6f) else WeldColors.BorderSteel,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = unlocked) { onSelectLevel(level) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = level.number.toString().padStart(2, '0'),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (unlocked) WeldColors.ArcOrange else WeldColors.TextMuted
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = level.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (unlocked) WeldColors.TextPrimary else WeldColors.TextMuted
                        )
                        Text(level.subtitle, fontSize = 12.sp, color = WeldColors.TextSecondary)
                    }
                    if (unlocked) {
                        Column(horizontalAlignment = Alignment.End) {
                            Row {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = if (idx < stars) Icons.Default.Star else Icons.Outlined.StarOutline,
                                        contentDescription = null,
                                        tint = if (idx < stars) WeldColors.CoinGold else WeldColors.TextMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (progress != null && progress.bestScore > 0) "${progress.bestScore}%" else "+${level.baseCoinReward}c",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = WeldColors.CoinGold
                            )
                        }
                    } else {
                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = WeldColors.TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
