package com.denberg28.weld.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.LevelCatalog
import com.denberg28.weld.model.PlayerProfile
import com.denberg28.weld.model.UnitSystem
import com.denberg28.weld.ui.state.WeldDestination
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing

// UI — Home Dashboard
// Displays welder rank, coins, stars, daily streak, Career/Free Practice launch, and safety entry.
@Composable
fun HomeScreen(
    profile: PlayerProfile,
    statusBanner: String?,
    onOpenDaily: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenFreePractice: () -> Unit,
    onNavigate: (WeldDestination) -> Unit,
    onToggleUnits: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    val todayEpoch = System.currentTimeMillis() / 86_400_000L
    val dailyLevel = LevelCatalog.dailyLevelForEpochDay(todayEpoch)
    val dailyDoneToday = profile.lastDailyEpochDay == todayEpoch

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .verticalScroll(rememberScrollState())
            .padding(WeldSpacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(WeldSpacing.SectionGap)
    ) {
        // Header bar: Brand title + Coins & Stars chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "WELD",
                    style = MaterialTheme.typography.headlineMedium,
                    color = WeldColors.ArcOrange,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "MIG Practice Simulator • Offline",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip(label = "${profile.coins}", suffix = "COINS", tint = WeldColors.CoinGold)
                StatChip(
                    label = "${profile.totalStars}/${LevelCatalog.levels.size * 3}",
                    suffix = "★",
                    tint = WeldColors.ArcOrange
                )
            }
        }

        if (statusBanner != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WeldColors.ElevatedSteel)
                    .border(1.dp, WeldColors.InfoCobalt, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(text = statusBanner, color = WeldColors.InfoCobalt, fontSize = 12.sp)
            }
        }

        // First-run shop safety notice banner
        if (!profile.safetyAcknowledged) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                    .background(Color(0xFF2B1B12))
                    .border(1.dp, WeldColors.ArcOrange, RoundedCornerShape(WeldSpacing.CardRadius))
                    .clickable { onNavigate(WeldDestination.SAFETY) }
                    .padding(WeldSpacing.CardPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.HealthAndSafety,
                    contentDescription = null,
                    tint = WeldColors.ArcOrange,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Real-World Shop Safety First",
                        style = MaterialTheme.typography.titleMedium,
                        color = WeldColors.TextPrimary
                    )
                    Text(
                        text = "Practice aid only — review PPE & non-certification notice before real welding.",
                        fontSize = 12.sp,
                        color = WeldColors.TextSecondary
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = WeldColors.ArcOrange)
            }
        }

        // Welder Profile / Rank card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF1A222D), Color(0xFF231D18))
                    )
                )
                .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
                .padding(WeldSpacing.CardPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "WELDER RANK",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WeldColors.TextMuted
                    )
                    Text(
                        text = profile.rankTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = WeldColors.TextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${profile.xp} XP",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = WeldColors.InfoCobalt
                    )
                    Text(
                        text = "Streak: ${profile.dailyStreak}d",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = WeldColors.SafeEmerald
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Finger or Stylus/Pen ready • Tilt & pressure auto-detected with pen",
                fontSize = 12.sp,
                color = WeldColors.TextSecondary
            )
        }

        // Daily Weld Challenge hero card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                .background(WeldColors.CardSteel)
                .border(1.5.dp, if (dailyDoneToday) WeldColors.SafeEmerald else WeldColors.ArcOrange, RoundedCornerShape(WeldSpacing.CardRadius))
                .padding(WeldSpacing.CardPadding)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (dailyDoneToday) WeldColors.SafeEmerald else WeldColors.ArcOrange
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (dailyDoneToday) "DAILY DRILL COMPLETE" else "DAILY WELD DRILL (+50–110 BONUS COINS)",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dailyDoneToday) WeldColors.SafeEmerald else WeldColors.ArcOrange
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(text = dailyLevel.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${dailyLevel.subtitle} • ${dailyLevel.standard.title}",
                fontSize = 12.sp,
                color = WeldColors.TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpenDaily,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = WeldColors.ArcOrange)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (dailyDoneToday) "Run Daily Again" else "Start Today's Bead",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Primary modes: Career Levels + Free Practice
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModeCard(
                title = "Career Drills",
                subtitle = "${profile.levelProgress.values.count { it.bestStars > 0 }}/${LevelCatalog.levels.size} cleared",
                icon = Icons.Default.School,
                accent = WeldColors.InfoCobalt,
                onClick = onOpenLevels,
                modifier = Modifier.weight(1f)
            )
            ModeCard(
                title = "Free Practice",
                subtitle = "Any joint & machine",
                icon = Icons.Default.Tune,
                accent = WeldColors.SafeEmerald,
                onClick = onOpenFreePractice,
                modifier = Modifier.weight(1f)
            )
        }

        // Secondary destinations: Workshop Store & Coupon Rack
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModeCard(
                title = "Workshop Gear",
                subtitle = "Hoods, lenses & tools",
                icon = Icons.Default.Storefront,
                accent = WeldColors.CoinGold,
                onClick = { onNavigate(WeldDestination.WORKSHOP) },
                modifier = Modifier.weight(1f)
            )
            ModeCard(
                title = "Coupon Rack",
                subtitle = "${profile.savedCoupons.size} saved welds",
                icon = Icons.Default.History,
                accent = WeldColors.MoltenAmber,
                onClick = { onNavigate(WeldDestination.COUPONS) },
                modifier = Modifier.weight(1f)
            )
        }

        // Shop quick preferences (Units, Arc Sound, Haptics, Safety Guide)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                .background(WeldColors.CardSteel)
                .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
                .padding(WeldSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "SHOP BENCH SETTINGS",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = WeldColors.TextMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleUnits,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (profile.unitSystem == UnitSystem.IMPERIAL) "Units: Imperial" else "Units: Metric",
                        fontSize = 12.sp,
                        color = WeldColors.TextPrimary
                    )
                }
                OutlinedButton(
                    onClick = onToggleSound,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (profile.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (profile.soundEnabled) WeldColors.SafeEmerald else WeldColors.TextMuted
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (profile.soundEnabled) "Arc Audio" else "Muted",
                        fontSize = 12.sp,
                        color = WeldColors.TextPrimary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleHaptics,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = if (profile.hapticsEnabled) WeldColors.ArcOrange else WeldColors.TextMuted
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (profile.hapticsEnabled) "Haptics: On" else "Haptics: Off",
                        fontSize = 12.sp,
                        color = WeldColors.TextPrimary
                    )
                }
                OutlinedButton(
                    onClick = { onNavigate(WeldDestination.SAFETY) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = WeldColors.SafeEmerald
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("PPE & Safety", fontSize = 12.sp, color = WeldColors.TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, suffix: String, tint: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(WeldColors.ElevatedSteel)
            .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = tint
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = suffix,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = WeldColors.TextSecondary
        )
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(WeldSpacing.CardRadius))
            .background(WeldColors.CardSteel)
            .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
            .clickable(onClick = onClick)
            .padding(WeldSpacing.CardPadding)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(10.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(text = subtitle, fontSize = 12.sp, color = WeldColors.TextSecondary)
    }
}
