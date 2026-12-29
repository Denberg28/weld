package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.denberg28.weld.model.DefectSeverity
import com.denberg28.weld.model.PlayerProfile
import com.denberg28.weld.model.SavedCoupon
import com.denberg28.weld.model.TrainingLevel
import com.denberg28.weld.ui.components.CrossSectionView
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing

// UI — Simplified Inspection & Cross-Section Screen
@Composable
fun InspectionScreen(
    coupon: SavedCoupon,
    profile: PlayerProfile,
    dailyBonusAwarded: Int,
    nextUnlockedLevel: TrainingLevel?,
    onRetry: () -> Unit,
    onNextLevel: (TrainingLevel) -> Unit,
    onBackHome: () -> Unit
) {
    val report = coupon.report
    val statusColor = if (report.passed) WeldColors.SafeEmerald else WeldColors.DefectCrimson

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .verticalScroll(rememberScrollState())
            .padding(WeldSpacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackHome) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Home", tint = WeldColors.TextPrimary)
            }
            Column {
                Text("Inspection", style = MaterialTheme.typography.titleLarge)
                Text("${coupon.title} • ${report.standard.shortLabel}", fontSize = 12.sp, color = WeldColors.TextSecondary)
            }
        }

        // Grade, Stars & Coins card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(WeldColors.CardSteel)
                .border(1.5.dp, statusColor, RoundedCornerShape(12.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (report.passed) "PASSED" else "REWORK",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { idx ->
                        Icon(
                            imageVector = if (idx < report.stars) Icons.Default.Star else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = if (idx < report.stars) WeldColors.CoinGold else WeldColors.TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${report.score}%",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = WeldColors.TextPrimary
                    )
                }
                Spacer(Modifier.height(4.dp))
                val bonus = if (dailyBonusAwarded > 0) " +${dailyBonusAwarded} daily" else ""
                Text(
                    text = "+${report.coinsEarned}c$bonus • +${report.xpEarned} XP",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = WeldColors.CoinGold
                )
            }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(statusColor.copy(alpha = 0.16f))
                    .border(1.5.dp, statusColor, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(report.letterGrade, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = statusColor)
            }
        }

        // Next Focus Tip
        Text(
            text = "Tip: ${report.primaryCoachingTip}",
            fontSize = 13.sp,
            color = WeldColors.TextPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(WeldColors.ElevatedSteel)
                .padding(12.dp)
        )

        // Interactive Cross-Section Cutter
        CrossSectionView(
            coupon = coupon,
            units = profile.unitSystem,
            showFilletGaugeOverlay = "tool_fillet_gauge" in profile.ownedItemIds
        )

        // Compact 4-Score Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScoreChip("Speed", report.speedScore, Modifier.weight(1f))
            ScoreChip("Aim", report.aimScore, Modifier.weight(1f))
            ScoreChip("Fusion", report.fusionScore, Modifier.weight(1f))
            ScoreChip("Profile", report.profileScore, Modifier.weight(1f))
        }

        // Compact Defect List (only shown when findings exist)
        if (report.defects.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WeldColors.CardSteel)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("FINDINGS", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = WeldColors.TextMuted)
                report.defects.forEach { defect ->
                    val sevColor = when (defect.severity) {
                        DefectSeverity.CRITICAL -> WeldColors.DefectCrimson
                        DefectSeverity.MAJOR -> WeldColors.ArcOrange
                        DefectSeverity.MINOR -> WeldColors.MoltenAmber
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = sevColor, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${defect.type.title}: ${defect.detail}",
                            fontSize = 12.sp,
                            color = WeldColors.TextPrimary
                        )
                    }
                }
            }
        }

        Text(
            text = "Practice estimate only — not an AWS/ISO certification.",
            fontSize = 11.sp,
            color = WeldColors.TextMuted
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = WeldColors.TextPrimary)
                Spacer(Modifier.width(4.dp))
                Text("Retry", color = WeldColors.TextPrimary)
            }
            if (nextUnlockedLevel != null) {
                Button(
                    onClick = { onNextLevel(nextUnlockedLevel) },
                    modifier = Modifier.weight(1.2f),
                    colors = ButtonDefaults.buttonColors(containerColor = WeldColors.ArcOrange)
                ) {
                    Text("Next", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            } else {
                Button(
                    onClick = onBackHome,
                    modifier = Modifier.weight(1.2f),
                    colors = ButtonDefaults.buttonColors(containerColor = WeldColors.ArcOrange)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ScoreChip(label: String, score: Int, modifier: Modifier = Modifier) {
    val color = when {
        score >= 85 -> WeldColors.SafeEmerald
        score >= 65 -> WeldColors.MoltenAmber
        else -> WeldColors.DefectCrimson
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(WeldColors.CardSteel)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 10.sp, color = WeldColors.TextMuted)
        Text(
            text = "$score%",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = color
        )
    }
}
