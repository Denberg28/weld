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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.LevelCatalog
import com.denberg28.weld.model.PlayerProfile
import com.denberg28.weld.model.TrainingLevel
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing

// UI — 12-Level Career Progression Screen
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
            Column {
                Text("Career Welding Drills", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Earn at least 1★ on each coupon to unlock the next station",
                    fontSize = 12.sp,
                    color = WeldColors.TextSecondary
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(LevelCatalog.levels, key = { it.id }) { level ->
                val unlocked = LevelCatalog.isUnlocked(level, profile.levelProgress)
                val progress = profile.levelProgress[level.id]
                val stars = progress?.bestStars ?: 0

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                        .background(if (unlocked) WeldColors.CardSteel else ColorLockedBg)
                        .border(
                            width = 1.dp,
                            color = if (stars > 0) WeldColors.SafeEmerald.copy(alpha = 0.6f)
                            else if (unlocked) WeldColors.BorderSteel
                            else WeldColors.BgSteel,
                            shape = RoundedCornerShape(WeldSpacing.CardRadius)
                        )
                        .clickable(enabled = unlocked) { onSelectLevel(level) }
                        .padding(WeldSpacing.CardPadding)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LVL ${level.number.toString().padStart(2, '0')} • ${level.tier.uppercase()}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (unlocked) WeldColors.ArcOrange else WeldColors.TextMuted
                        )
                        if (unlocked) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = if (idx < stars) Icons.Default.Star else Icons.Outlined.StarOutline,
                                        contentDescription = null,
                                        tint = if (idx < stars) WeldColors.CoinGold else WeldColors.TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = WeldColors.TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = level.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (unlocked) WeldColors.TextPrimary else WeldColors.TextMuted
                    )
                    Text(
                        text = level.subtitle,
                        fontSize = 12.sp,
                        color = WeldColors.TextSecondary
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniTag(level.standard.shortLabel, WeldColors.InfoCobalt)
                            if (level.isSetupChallenge) {
                                MiniTag("SETUP CHALLENGE", WeldColors.MoltenAmber)
                            }
                            if (!level.showLiveCoaching) {
                                MiniTag("NO HUD", WeldColors.DefectCrimson)
                            }
                        }
                        Text(
                            text = if (progress != null && progress.bestScore > 0) "Best: ${progress.bestScore}%" else "+${level.baseCoinReward} coins",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = WeldColors.CoinGold
                        )
                    }
                }
            }
        }
    }
}

private val ColorLockedBg = androidx.compose.ui.graphics.Color(0xFF12161D)

@Composable
private fun MiniTag(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = text,
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
