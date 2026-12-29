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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

// UI — Simplified Home Dashboard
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
    val dailyDone = profile.lastDailyEpochDay == todayEpoch

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .verticalScroll(rememberScrollState())
            .padding(WeldSpacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "WELD",
                style = MaterialTheme.typography.headlineMedium,
                color = WeldColors.ArcOrange,
                letterSpacing = 2.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BadgeChip("${profile.coins}", "c", WeldColors.CoinGold)
                BadgeChip("${profile.totalStars}", "★", WeldColors.ArcOrange)
            }
        }

        // Compact Rank & Streak strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(WeldColors.CardSteel)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(profile.rankTitle, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${profile.xp} XP • ${profile.dailyStreak}d streak",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = WeldColors.TextSecondary
            )
        }

        if (statusBanner != null) {
            Text(
                text = statusBanner,
                fontSize = 12.sp,
                color = WeldColors.InfoCobalt,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WeldColors.ElevatedSteel)
                    .padding(10.dp)
            )
        }

        // First-run safety pill
        if (!profile.safetyAcknowledged) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF2B1B12))
                    .border(1.dp, WeldColors.ArcOrange, RoundedCornerShape(10.dp))
                    .clickable { onNavigate(WeldDestination.SAFETY) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = WeldColors.ArcOrange, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Review Shop PPE & Safety Guide",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WeldColors.TextPrimary
                )
            }
        }

        // Daily Drill Hero Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                .background(WeldColors.CardSteel)
                .border(1.5.dp, if (dailyDone) WeldColors.SafeEmerald else WeldColors.ArcOrange, RoundedCornerShape(WeldSpacing.CardRadius))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (dailyDone) WeldColors.SafeEmerald else WeldColors.ArcOrange,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (dailyDone) "DAILY COMPLETE" else "DAILY DRILL",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dailyDone) WeldColors.SafeEmerald else WeldColors.ArcOrange
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(dailyLevel.title, style = MaterialTheme.typography.titleLarge)
            Text(dailyLevel.subtitle, fontSize = 12.sp, color = WeldColors.TextSecondary)
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpenDaily,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = WeldColors.ArcOrange)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (dailyDone) "Practice Again" else "Start Daily", fontWeight = FontWeight.Bold)
            }
        }

        // Main 2x2 Navigation Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(
                title = "Career",
                detail = "${profile.levelProgress.values.count { it.bestStars > 0 }}/${LevelCatalog.levels.size}",
                icon = Icons.Default.School,
                accent = WeldColors.InfoCobalt,
                onClick = onOpenLevels,
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                title = "Practice",
                detail = "Sandbox",
                icon = Icons.Default.Tune,
                accent = WeldColors.SafeEmerald,
                onClick = onOpenFreePractice,
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(
                title = "Gear",
                detail = "Hoods & Lens",
                icon = Icons.Default.Storefront,
                accent = WeldColors.CoinGold,
                onClick = { onNavigate(WeldDestination.WORKSHOP) },
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                title = "Coupons",
                detail = "${profile.savedCoupons.size} saved",
                icon = Icons.Default.History,
                accent = WeldColors.MoltenAmber,
                onClick = { onNavigate(WeldDestination.COUPONS) },
                modifier = Modifier.weight(1f)
            )
        }

        // Compact single-row quick toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickToggleChip(
                label = if (profile.unitSystem == UnitSystem.IMPERIAL) "IMP" else "MET",
                icon = null,
                active = true,
                onClick = onToggleUnits,
                modifier = Modifier.weight(1f)
            )
            QuickToggleChip(
                label = if (profile.soundEnabled) "Audio" else "Muted",
                icon = if (profile.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                active = profile.soundEnabled,
                onClick = onToggleSound,
                modifier = Modifier.weight(1f)
            )
            QuickToggleChip(
                label = "Haptic",
                icon = Icons.Default.Vibration,
                active = profile.hapticsEnabled,
                onClick = onToggleHaptics,
                modifier = Modifier.weight(1f)
            )
            QuickToggleChip(
                label = "Safety",
                icon = Icons.Default.HealthAndSafety,
                active = true,
                onClick = { onNavigate(WeldDestination.SAFETY) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BadgeChip(value: String, unit: String, tint: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(WeldColors.ElevatedSteel)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(value, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = tint)
        Spacer(Modifier.width(2.dp))
        Text(unit, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = WeldColors.TextSecondary)
    }
}

@Composable
private fun ActionTile(
    title: String,
    detail: String,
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
            .padding(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(detail, fontSize = 12.sp, color = WeldColors.TextSecondary)
    }
}

@Composable
private fun QuickToggleChip(
    label: String,
    icon: ImageVector?,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(WeldColors.CardSteel)
            .border(1.dp, if (active) WeldColors.BorderSteel else WeldColors.BgSteel, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) WeldColors.TextPrimary else WeldColors.TextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = if (active) WeldColors.TextPrimary else WeldColors.TextMuted
            )
        }
    }
}
