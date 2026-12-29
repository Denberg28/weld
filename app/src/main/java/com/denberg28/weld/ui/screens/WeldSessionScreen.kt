package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.BeadNode
import com.denberg28.weld.model.LiveArcTelemetry
import com.denberg28.weld.model.PlayerProfile
import com.denberg28.weld.model.WeldInputSample
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.ui.components.WeldCanvasView
import com.denberg28.weld.ui.state.SessionConfig
import com.denberg28.weld.ui.theme.WeldColors
import kotlin.math.roundToInt

// UI — Simplified Welding Booth Screen
// Maximizes canvas space with a slim speed bar and 1-line cue.
@Composable
fun WeldSessionScreen(
    config: SessionConfig,
    profile: PlayerProfile,
    nodes: List<BeadNode>,
    telemetry: LiveArcTelemetry,
    onArcStart: (WeldInputSample) -> Unit,
    onArcStep: (WeldInputSample) -> Unit,
    onArcStop: () -> Unit,
    onReset: () -> Unit,
    onFinishAndInspect: () -> Unit,
    onBackToSetup: () -> Unit
) {
    var fingerStickoutMm by remember(config) { mutableFloatStateOf(config.settings.targetStickoutMm) }
    var fingerWorkAngleDeg by remember(config) { mutableFloatStateOf(config.jointType.idealWorkAngleDeg) }
    val showLaserGuide = config.showLiveCoaching && ("tool_seam_laser" in profile.ownedItemIds)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Minimal 1-row header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackToSetup) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WeldColors.TextPrimary)
                }
                Text(
                    text = "${config.jointType.shortTitle} • ${"%.1f".format(config.settings.voltage)}V • ${DoorChart.formatWfs(config.settings.wireFeedIpm, profile.unitSystem)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = WeldColors.TextPrimary
                )
            }
            Text(
                text = if (telemetry.isStylusActive) "PEN" else "TOUCH",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (telemetry.isStylusActive) WeldColors.SafeEmerald else WeldColors.InfoCobalt,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(WeldColors.ElevatedSteel)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Slim HUD (or short No-HUD badge)
        if (config.showLiveCoaching) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WeldColors.CardSteel)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SpeedZoneGauge(
                    currentIpm = telemetry.travelSpeedIpm,
                    minIpm = telemetry.targetSpeedMinIpm,
                    maxIpm = telemetry.targetSpeedMaxIpm,
                    speedLabel = DoorChart.formatSpeed(telemetry.travelSpeedIpm, profile.unitSystem),
                    hint = telemetry.coachingHint,
                    warn = telemetry.gasStarved || telemetry.arcStability < 0.55f
                )
            }
        } else {
            Text(
                text = "No-HUD Test • Watch puddle & listen",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = WeldColors.DefectCrimson,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Main welding canvas
        WeldCanvasView(
            nodes = nodes,
            telemetry = telemetry,
            jointType = config.jointType,
            position = config.position,
            seamLengthMm = config.seamLengthMm,
            lensShade = config.settings.lensShade,
            equippedHoodId = profile.equippedHoodId,
            equippedLensId = profile.equippedLensId,
            showLaserGuide = showLaserGuide,
            manualStickoutMm = fingerStickoutMm,
            manualWorkAngleDeg = fingerWorkAngleDeg,
            onArcStart = onArcStart,
            onArcStep = onArcStep,
            onArcStop = onArcStop,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Compact finger trim (auto-hidden when stylus/pen is active)
        if (!telemetry.isStylusActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WeldColors.CardSteel)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Stickout ${DoorChart.formatLengthMm(fingerStickoutMm, profile.unitSystem)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WeldColors.TextSecondary
                    )
                    Slider(
                        value = fingerStickoutMm,
                        onValueChange = { fingerStickoutMm = it },
                        valueRange = 7f..20f,
                        modifier = Modifier.height(24.dp),
                        colors = SliderDefaults.colors(thumbColor = WeldColors.InfoCobalt, activeTrackColor = WeldColors.InfoCobalt)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Angle ${fingerWorkAngleDeg.roundToInt()}° (${config.jointType.idealWorkAngleDeg.roundToInt()}°)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WeldColors.TextSecondary
                    )
                    Slider(
                        value = fingerWorkAngleDeg,
                        onValueChange = { fingerWorkAngleDeg = it },
                        valueRange = 30f..90f,
                        modifier = Modifier.height(24.dp),
                        colors = SliderDefaults.colors(thumbColor = WeldColors.ArcOrange, activeTrackColor = WeldColors.ArcOrange)
                    )
                }
            }
        }

        // Bottom actions
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = WeldColors.TextPrimary)
                Spacer(Modifier.width(4.dp))
                Text("Reset", color = WeldColors.TextPrimary)
            }
            Button(
                onClick = onFinishAndInspect,
                enabled = nodes.size >= 4,
                modifier = Modifier.weight(1.4f),
                colors = ButtonDefaults.buttonColors(containerColor = WeldColors.SafeEmerald)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF042217))
                Spacer(Modifier.width(4.dp))
                Text("Inspect", fontWeight = FontWeight.Bold, color = Color(0xFF042217))
            }
        }
    }
}

@Composable
private fun SpeedZoneGauge(
    currentIpm: Float,
    minIpm: Float,
    maxIpm: Float,
    speedLabel: String,
    hint: String,
    warn: Boolean
) {
    val gaugeMax = (maxIpm * 1.65f).coerceAtLeast(22f)
    val posFrac = (currentIpm / gaugeMax).coerceIn(0f, 1f)
    val minFrac = (minIpm / gaugeMax).coerceIn(0.05f, 0.9f)
    val maxFrac = (maxIpm / gaugeMax).coerceIn(minFrac + 0.05f, 0.98f)
    val inZone = currentIpm in minIpm..maxIpm

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = hint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (warn) WeldColors.DefectCrimson else WeldColors.MoltenAmber
        )
        Text(
            text = speedLabel,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (inZone) WeldColors.SafeEmerald else WeldColors.ArcOrange
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(WeldColors.ElevatedSteel)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.weight(minFrac.coerceAtLeast(0.01f)))
            Box(
                modifier = Modifier
                    .weight((maxFrac - minFrac).coerceAtLeast(0.05f))
                    .fillMaxHeight()
                    .background(WeldColors.SafeEmerald.copy(alpha = 0.45f))
            )
            Spacer(modifier = Modifier.weight((1f - maxFrac).coerceAtLeast(0.01f)))
        }
        Row(modifier = Modifier.fillMaxSize()) {
            if (posFrac > 0.01f) Spacer(modifier = Modifier.weight(posFrac))
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(if (inZone) WeldColors.SafeEmerald else WeldColors.MoltenAmber)
            )
            if (posFrac < 0.99f) Spacer(modifier = Modifier.weight((1f - posFrac).coerceAtLeast(0.01f)))
        }
    }
}
