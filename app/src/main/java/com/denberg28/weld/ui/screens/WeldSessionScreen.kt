package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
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
import kotlin.math.abs
import kotlin.math.roundToInt

// UI — Live Welding Booth Screen
// Hosts the 60fps interactive welding coupon canvas, live speed/aim coaching HUD, and stylus/finger controls.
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
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top booth bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackToSetup) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Setup", tint = WeldColors.TextPrimary)
                }
                Column {
                    Text(
                        text = "${config.jointType.shortTitle} • ${config.position.code} • ${config.weave.title}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${"%.1f".format(config.settings.voltage)}V • ${DoorChart.formatWfs(config.settings.wireFeedIpm, profile.unitSystem)} • ${DoorChart.formatGas(config.settings.gasFlowCfh, profile.unitSystem)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = WeldColors.TextSecondary
                    )
                }
            }
            Text(
                text = if (telemetry.isStylusActive) "STYLUS" else "TOUCH",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (telemetry.isStylusActive) WeldColors.SafeEmerald else WeldColors.InfoCobalt,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(WeldColors.ElevatedSteel)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Live Coaching HUD (hidden in strict Qualification levels!)
        if (config.showLiveCoaching) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WeldColors.CardSteel)
                    .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpeedZoneGauge(
                    currentIpm = telemetry.travelSpeedIpm,
                    minIpm = telemetry.targetSpeedMinIpm,
                    maxIpm = telemetry.targetSpeedMaxIpm,
                    speedLabel = DoorChart.formatSpeed(telemetry.travelSpeedIpm, profile.unitSystem)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HudMetric(
                        label = "AIM",
                        value = "${"%.1f".format(abs(telemetry.aimOffsetMm))}mm",
                        ok = abs(telemetry.aimOffsetMm) <= 2.2f
                    )
                    HudMetric(
                        label = "STICKOUT",
                        value = DoorChart.formatLengthMm(telemetry.stickoutMm, profile.unitSystem),
                        ok = telemetry.stickoutMm in 9.0f..13.5f
                    )
                    HudMetric(
                        label = "WORK ∠",
                        value = "${telemetry.workAngleDeg.roundToInt()}°",
                        ok = abs(telemetry.workAngleDeg - config.jointType.idealWorkAngleDeg) <= 12f
                    )
                    HudMetric(
                        label = "HEAT",
                        value = DoorChart.formatHeatInput(telemetry.heatInputKjPerIn, profile.unitSystem),
                        ok = telemetry.arcStability > 0.65f
                    )
                }

                Text(
                    text = telemetry.coachingHint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (telemetry.gasStarved || telemetry.arcStability < 0.55f) WeldColors.DefectCrimson else WeldColors.MoltenAmber
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1512))
                    .border(1.dp, WeldColors.DefectCrimson.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = "QUALIFICATION MODE — Live coaching HUD disabled. Read the puddle & listen to the arc!",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = WeldColors.DefectCrimson
                )
            }
        }

        // Main interactive welding canvas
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

        // Compact Finger-Mode Stickout / Work Angle trim (stylus overrides these live via pressure & tilt!)
        if (!telemetry.isStylusActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WeldColors.CardSteel)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Stickout: ${DoorChart.formatLengthMm(fingerStickoutMm, profile.unitSystem)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WeldColors.TextSecondary
                    )
                    Slider(
                        value = fingerStickoutMm,
                        onValueChange = { fingerStickoutMm = it },
                        valueRange = 7f..20f,
                        modifier = Modifier.height(26.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = WeldColors.InfoCobalt,
                            activeTrackColor = WeldColors.InfoCobalt
                        )
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Work Angle: ${fingerWorkAngleDeg.roundToInt()}° (Ideal ${config.jointType.idealWorkAngleDeg.roundToInt()}°)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WeldColors.TextSecondary
                    )
                    Slider(
                        value = fingerWorkAngleDeg,
                        onValueChange = { fingerWorkAngleDeg = it },
                        valueRange = 30f..90f,
                        modifier = Modifier.height(26.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = WeldColors.ArcOrange,
                            activeTrackColor = WeldColors.ArcOrange
                        )
                    )
                }
            }
        }

        // Bottom controls: Clear Coupon + Finish & Inspect
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = WeldColors.TextPrimary)
                Spacer(Modifier.width(6.dp))
                Text("New Coupon", color = WeldColors.TextPrimary)
            }
            Button(
                onClick = onFinishAndInspect,
                enabled = nodes.size >= 4,
                modifier = Modifier.weight(1.4f),
                colors = ButtonDefaults.buttonColors(containerColor = WeldColors.SafeEmerald)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF042217))
                Spacer(Modifier.width(6.dp))
                Text("Inspect Weld", fontWeight = FontWeight.Bold, color = Color(0xFF042217))
            }
        }
    }
}

@Composable
private fun SpeedZoneGauge(
    currentIpm: Float,
    minIpm: Float,
    maxIpm: Float,
    speedLabel: String
) {
    val gaugeMax = (maxIpm * 1.65f).coerceAtLeast(22f)
    val posFrac = (currentIpm / gaugeMax).coerceIn(0f, 1f)
    val minFrac = (minIpm / gaugeMax).coerceIn(0.05f, 0.9f)
    val maxFrac = (maxIpm / gaugeMax).coerceIn(minFrac + 0.05f, 0.98f)
    val inZone = currentIpm in minIpm..maxIpm

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("TRAVEL SPEED", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = WeldColors.TextMuted)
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
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(WeldColors.ElevatedSteel)
        ) {
            // Green ideal speed band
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
            // Live needle indicator
            Row(modifier = Modifier.fillMaxSize()) {
                if (posFrac > 0.01f) Spacer(modifier = Modifier.weight(posFrac))
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(if (inZone) WeldColors.SafeEmerald else WeldColors.MoltenAmber)
                )
                if (posFrac < 0.99f) Spacer(modifier = Modifier.weight((1f - posFrac).coerceAtLeast(0.01f)))
            }
        }
    }
}

@Composable
private fun HudMetric(label: String, value: String, ok: Boolean) {
    Column {
        Text(label, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = WeldColors.TextMuted)
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (ok) WeldColors.SafeEmerald else WeldColors.MoltenAmber
        )
    }
}
