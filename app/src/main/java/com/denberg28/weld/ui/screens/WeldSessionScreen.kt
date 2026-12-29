package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.denberg28.weld.model.WeldProcess
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.ui.components.WeldCanvasView
import com.denberg28.weld.ui.state.SessionConfig
import com.denberg28.weld.ui.theme.WeldColors
import kotlin.math.abs
import kotlin.math.roundToInt

// UI — Simplified White & Dark Blue Welding Booth with Live Seconds & Piano-Tile Pace Strip
@Composable
fun WeldSessionScreen(
    config: SessionConfig,
    profile: PlayerProfile,
    nodes: List<BeadNode>,
    telemetry: LiveArcTelemetry,
    onToggleSound: () -> Unit,
    onArcStart: (WeldInputSample) -> Unit,
    onArcStep: (WeldInputSample) -> Unit,
    onArcStop: () -> Unit,
    onReset: () -> Unit,
    onFinishAndInspect: () -> Unit,
    onBackToSetup: () -> Unit
) {
    var fingerStickoutMm by remember(config) { mutableFloatStateOf(config.settings.targetStickoutMm) }
    var fingerWorkAngleDeg by remember(config) { mutableFloatStateOf(config.jointType.idealWorkAngleDeg) }
    var showFingerTrim by remember { mutableStateOf(false) }
    var resetCounter by remember { mutableIntStateOf(0) }
    var liveElapsedSec by remember(resetCounter) { mutableFloatStateOf(0f) }

    val targetDurationSec = remember(config) {
        DoorChart.targetDurationSeconds(config.seamLengthMm, config.thickness, config.jointType, config.position)
    }
    val showLaserGuide = config.showLiveCoaching && ("tool_seam_laser" in profile.ownedItemIds)

    val pacerFrac = (liveElapsedSec / targetDurationSec.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val userFrac = ((nodes.lastOrNull()?.seamMm ?: 0f) / config.seamLengthMm).coerceIn(0f, 1f)
    val paceDelta = userFrac - pacerFrac

    val (paceLabel, paceColor) = when {
        telemetry.arcTooLong -> "LONG ARC" to WeldColors.DefectCrimson
        !telemetry.isArcActive && nodes.isEmpty() -> "FOLLOW TILE" to WeldColors.RoyalBlue
        pacerFrac >= 0.99f && userFrac >= 0.85f -> "HOLD 0.3s" to WeldColors.SafeEmerald
        abs(paceDelta) <= 0.12f -> "ON PACE" to WeldColors.SafeEmerald
        paceDelta > 0.12f -> "TOO FAST" to WeldColors.MoltenAmber
        else -> "TOO SLOW" to WeldColors.DefectCrimson
    }

    val machineSummary = if (config.settings.process == WeldProcess.SMAW) {
        "SMAW • ${config.settings.amperage.roundToInt()}A • ${config.settings.electrode.code}"
    } else {
        "MIG • ${"%.1f".format(config.settings.voltage)}V • ${DoorChart.formatWfs(config.settings.wireFeedIpm, profile.unitSystem)}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Minimal 1-row White & Dark Blue header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackToSetup) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WeldColors.DarkBlue)
                }
                Column {
                    Text(
                        text = "${config.jointType.shortTitle} • ${config.weave.title}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = WeldColors.DarkBlue
                    )
                    Text(
                        text = machineSummary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = WeldColors.TextSecondary
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (profile.soundEnabled) WeldColors.ElevatedSteel else WeldColors.CardSteel)
                        .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(8.dp))
                        .clickable { onToggleSound() }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = if (profile.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Sound",
                        tint = if (profile.soundEnabled) WeldColors.DarkBlue else WeldColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (!telemetry.isStylusActive) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showFingerTrim) WeldColors.DarkBlue else WeldColors.ElevatedSteel)
                            .clickable { showFingerTrim = !showFingerTrim }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Adjust",
                            tint = if (showFingerTrim) Color.White else WeldColors.DarkBlue,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = if (telemetry.isStylusActive) "PEN" else "TOUCH",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (telemetry.isStylusActive) WeldColors.SafeEmerald else WeldColors.DarkBlue)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }

        // Piano-Tile Seconds & Pace Indicator Strip
        if (config.showLiveCoaching) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WeldColors.CardSteel)
                    .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Prominent live Seconds indicator (Elapsed / Required Target)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${"%.1f".format(liveElapsedSec)}s",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = WeldColors.DarkBlue
                        )
                        Text(
                            text = " / ${"%.1f".format(targetDurationSec)}s",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = WeldColors.TextSecondary
                        )
                    }

                    Text(
                        text = paceLabel,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(paceColor)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )

                    Text(
                        text = DoorChart.formatSpeed(telemetry.travelSpeedIpm, profile.unitSystem),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WeldColors.TextSecondary
                    )
                }

                // Dual progress bar: Dark Blue = Required Pace Time, Green/Amber = Your Weld Progress
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(WeldColors.ElevatedSteel)
                ) {
                    // User bead progress fill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(userFrac.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(paceColor.copy(alpha = 0.75f))
                    )
                    // Moving Dark Blue target pace marker
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (pacerFrac > 0.01f) Spacer(Modifier.weight(pacerFrac))
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(WeldColors.DarkBlue)
                        )
                        if (pacerFrac < 0.99f) Spacer(Modifier.weight((1f - pacerFrac).coerceAtLeast(0.01f)))
                    }
                }
            }
        } else {
            Text(
                text = "No-HUD Test • Target ${"%.1f".format(targetDurationSec)}s",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = WeldColors.DefectCrimson,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Enlarged full-height vertical welding canvas
        WeldCanvasView(
            nodes = nodes,
            telemetry = telemetry,
            jointType = config.jointType,
            position = config.position,
            weave = config.weave,
            seamLengthMm = config.seamLengthMm,
            targetDurationSec = targetDurationSec,
            lensShade = config.settings.lensShade,
            equippedHoodId = profile.equippedHoodId,
            equippedLensId = profile.equippedLensId,
            showCoachingPacer = config.showLiveCoaching,
            showLaserGuide = showLaserGuide,
            manualStickoutMm = fingerStickoutMm,
            manualWorkAngleDeg = fingerWorkAngleDeg,
            resetKey = resetCounter,
            onElapsedSecChanged = { liveElapsedSec = it },
            onArcStart = onArcStart,
            onArcStep = onArcStep,
            onArcStop = onArcStop,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Optional collapsible finger trim (hidden by default for maximum screen clarity)
        if (!telemetry.isStylusActive && showFingerTrim) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WeldColors.CardSteel)
                    .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(10.dp))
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
                        modifier = Modifier.height(26.dp),
                        colors = SliderDefaults.colors(thumbColor = WeldColors.DarkBlue, activeTrackColor = WeldColors.RoyalBlue)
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
                        modifier = Modifier.height(26.dp),
                        colors = SliderDefaults.colors(thumbColor = WeldColors.DarkBlue, activeTrackColor = WeldColors.RoyalBlue)
                    )
                }
            }
        }

        // Clean White & Dark Blue bottom actions
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    resetCounter++
                    liveElapsedSec = 0f
                    onReset()
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = WeldColors.DarkBlue)
                Spacer(Modifier.width(4.dp))
                Text("Reset", color = WeldColors.DarkBlue, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = onFinishAndInspect,
                enabled = nodes.size >= 4,
                modifier = Modifier.weight(1.4f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WeldColors.DarkBlue,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Inspect", fontWeight = FontWeight.Bold)
            }
        }
    }
}
