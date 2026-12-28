package com.denberg28.weld.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.DefectSeverity
import com.denberg28.weld.model.PlayerProfile
import com.denberg28.weld.model.SavedCoupon
import com.denberg28.weld.model.TrainingLevel
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.ui.components.CrossSectionView
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing

// UI — Post-Weld Visual Inspection, Cross-Section Cutter, and Telemetry Report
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
        verticalArrangement = Arrangement.spacedBy(WeldSpacing.SectionGap)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackHome) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Home", tint = WeldColors.TextPrimary)
            }
            Column {
                Text("Weld Inspection Report", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${coupon.title} • ${report.standard.title}",
                    fontSize = 12.sp,
                    color = WeldColors.TextSecondary
                )
            }
        }

        // Grade, Pass/Fail Stamp, Stars & Rewards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                .background(WeldColors.CardSteel)
                .border(1.5.dp, statusColor, RoundedCornerShape(WeldSpacing.CardRadius))
                .padding(WeldSpacing.CardPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (report.passed) "PASSED INSPECTION" else "NEEDS REWORK",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { idx ->
                        Icon(
                            imageVector = if (idx < report.stars) Icons.Default.Star else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = if (idx < report.stars) WeldColors.CoinGold else WeldColors.TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${report.score} / 100",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = WeldColors.TextPrimary
                    )
                }
                Spacer(Modifier.height(6.dp))
                val bonusText = if (dailyBonusAwarded > 0) " (+$dailyBonusAwarded Daily!)" else ""
                Text(
                    text = "+${report.coinsEarned} Coins$bonusText  •  +${report.xpEarned} XP",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = WeldColors.CoinGold
                )
            }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusColor.copy(alpha = 0.16f))
                    .border(2.dp, statusColor, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = report.letterGrade,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor
                )
            }
        }

        // One Thing To Fix Next (Actionable Real-Shop Coaching)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                .background(Color(0xFF1A232E))
                .border(1.dp, WeldColors.InfoCobalt, RoundedCornerShape(WeldSpacing.CardRadius))
                .padding(WeldSpacing.CardPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lightbulb, contentDescription = null, tint = WeldColors.MoltenAmber)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "ONE THING TO WORK ON NEXT",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = WeldColors.InfoCobalt
                )
                Text(
                    text = report.primaryCoachingTip,
                    fontSize = 13.sp,
                    color = WeldColors.TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Interactive Macro-Etch Cross-Section Cutter
        CrossSectionView(
            coupon = coupon,
            units = profile.unitSystem,
            showFilletGaugeOverlay = "tool_fillet_gauge" in profile.ownedItemIds
        )

        // Four Sub-Scores Breakdown
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                .background(WeldColors.CardSteel)
                .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
                .padding(WeldSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("TECHNIQUE BREAKDOWN", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = WeldColors.TextMuted)
            ScoreBar("Travel Speed (${DoorChart.formatSpeed(report.avgTravelSpeedIpm, profile.unitSystem)})", report.speedScore)
            ScoreBar("Seam Aim (Avg ±${"%.1f".format(report.avgAimErrorMm)} mm)", report.aimScore)
            ScoreBar("Fusion & Metallurgy (Pen ${DoorChart.formatLengthMm(report.avgPenetrationMm, profile.unitSystem)})", report.fusionScore)
            ScoreBar("Bead Profile & Uniformity", report.profileScore)
        }

        // Run Log Sparkline (Travel speed over coupon length)
        if (coupon.nodes.size >= 4) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                    .background(WeldColors.CardSteel)
                    .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
                    .padding(WeldSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "RUN LOG — TRAVEL SPEED ALONG BEAD (GREEN = TARGET ZONE)",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = WeldColors.TextMuted
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(WeldColors.BgSteel)
                ) {
                    val w = size.width
                    val h = size.height
                    val maxChartSpeed = (report.targetSpeedMaxIpm * 1.8f).coerceAtLeast(24f)

                    // Target green zone band
                    val yTop = h - (report.targetSpeedMaxIpm / maxChartSpeed).coerceIn(0f, 1f) * h
                    val yBot = h - (report.targetSpeedMinIpm / maxChartSpeed).coerceIn(0f, 1f) * h
                    drawRect(
                        color = WeldColors.SafeEmerald.copy(alpha = 0.20f),
                        topLeft = Offset(0f, yTop),
                        size = androidx.compose.ui.geometry.Size(w, (yBot - yTop).coerceAtLeast(4f))
                    )

                    val path = Path()
                    coupon.nodes.forEachIndexed { idx, node ->
                        val x = (idx.toFloat() / (coupon.nodes.size - 1).coerceAtLeast(1)) * w
                        val y = h - (node.travelSpeedIpm / maxChartSpeed).coerceIn(0f, 1f) * h
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = WeldColors.ArcOrange, style = Stroke(width = 3f))
                }
            }
        }

        // Detected Defects List
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                .background(WeldColors.CardSteel)
                .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
                .padding(WeldSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("VISUAL & METALLURGY FINDINGS", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = WeldColors.TextMuted)
            if (report.defects.isEmpty()) {
                Text(
                    text = "No disqualifying defects detected under ${report.standard.title}.",
                    color = WeldColors.SafeEmerald,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                report.defects.forEach { defect ->
                    val sevColor = when (defect.severity) {
                        DefectSeverity.CRITICAL -> WeldColors.DefectCrimson
                        DefectSeverity.MAJOR -> WeldColors.ArcOrange
                        DefectSeverity.MINOR -> WeldColors.MoltenAmber
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(WeldColors.BgSteel)
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = sevColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${defect.type.title} [${defect.severity}] @ ${DoorChart.formatLengthMm(defect.locationMm, profile.unitSystem)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = sevColor
                            )
                            Text(text = defect.detail, fontSize = 12.sp, color = WeldColors.TextPrimary)
                            Text(text = "Shop Fix: ${defect.type.shopFix}", fontSize = 11.sp, color = WeldColors.TextSecondary)
                        }
                    }
                }
            }
        }

        // Non-certification training notice
        Text(
            text = "Training simulation estimate only — not affiliated with AWS or ISO and not a substitute for real-shop destructive testing or certification.",
            fontSize = 11.sp,
            color = WeldColors.TextMuted
        )

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = WeldColors.TextPrimary)
                Spacer(Modifier.width(4.dp))
                Text("Weld Again", color = WeldColors.TextPrimary)
            }
            if (nextUnlockedLevel != null) {
                Button(
                    onClick = { onNextLevel(nextUnlockedLevel) },
                    modifier = Modifier.weight(1.2f),
                    colors = ButtonDefaults.buttonColors(containerColor = WeldColors.ArcOrange)
                ) {
                    Text("Next Drill", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            } else {
                Button(
                    onClick = onBackHome,
                    modifier = Modifier.weight(1.2f),
                    colors = ButtonDefaults.buttonColors(containerColor = WeldColors.ArcOrange)
                ) {
                    Text("Back to Bench", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ScoreBar(label: String, score: Int) {
    val barColor = when {
        score >= 85 -> WeldColors.SafeEmerald
        score >= 65 -> WeldColors.MoltenAmber
        else -> WeldColors.DefectCrimson
    }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 12.sp, color = WeldColors.TextPrimary)
            Text(
                "$score%",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = barColor
            )
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = WeldColors.ElevatedSteel
        )
    }
}
