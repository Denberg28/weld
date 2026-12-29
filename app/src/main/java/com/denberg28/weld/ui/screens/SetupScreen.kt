package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.denberg28.weld.model.InspectionStandard
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.StickElectrode
import com.denberg28.weld.model.UnitSystem
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.model.WeldProcess
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.ui.components.DoorChartDialog
import com.denberg28.weld.ui.state.SessionConfig
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing
import kotlin.math.roundToInt

// UI — Simplified White & Dark Blue Machine Setup (SMAW Stick & Gasless MIG only; no gas)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    config: SessionConfig,
    units: UnitSystem,
    onUpdateConfig: ((SessionConfig) -> SessionConfig) -> Unit,
    onApplyDoorChart: () -> Unit,
    onStartWeld: () -> Unit,
    onBack: () -> Unit
) {
    var showDoorChart by remember { mutableStateOf(false) }
    val isCareer = config.level != null
    val machineLocked = config.level?.machineLocked == true
    val process = config.settings.process

    if (showDoorChart) {
        DoorChartDialog(
            process = process,
            currentThickness = config.thickness,
            currentJoint = config.jointType,
            currentPosition = config.position,
            units = units,
            allowApply = !machineLocked,
            onApplyRecommended = onApplyDoorChart,
            onDismiss = { showDoorChart = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .verticalScroll(rememberScrollState())
            .padding(WeldSpacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WeldColors.TextPrimary)
                }
                Column {
                    val targetSec = DoorChart.targetDurationSeconds(config.seamLengthMm, config.thickness, config.jointType, config.position)
                    Text(config.level?.title ?: "Practice Setup", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${process.shortLabel} • ${config.jointType.shortTitle} • ${"%.1f".format(targetSec)}s",
                        fontSize = 12.sp,
                        color = WeldColors.TextSecondary
                    )
                }
            }
            OutlinedButton(onClick = { showDoorChart = true }) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = WeldColors.DarkBlue)
                Spacer(Modifier.width(4.dp))
                Text("Chart", color = WeldColors.DarkBlue, fontSize = 12.sp)
            }
        }

        if (config.level != null) {
            Text(
                text = config.level.briefing,
                fontSize = 13.sp,
                color = WeldColors.TextPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (config.level.isSetupChallenge) Color(0xFFFFF7ED) else WeldColors.ElevatedSteel)
                    .border(
                        1.dp,
                        if (config.level.isSetupChallenge) WeldColors.MoltenAmber else WeldColors.BorderSteel,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(12.dp)
            )
        }

        if (!isCareer) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WeldColors.CardSteel)
                    .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    JointType.entries.forEach { joint ->
                        FilterChip(
                            selected = config.jointType == joint,
                            onClick = { onUpdateConfig { it.copy(jointType = joint) } },
                            label = { Text(joint.shortTitle, fontSize = 12.sp) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlateThickness.entries.forEach { thick ->
                        FilterChip(
                            selected = config.thickness == thick,
                            onClick = { onUpdateConfig { it.copy(thickness = thick) } },
                            label = { Text(if (units == UnitSystem.IMPERIAL) thick.shortCode else thick.labelMetric, fontSize = 12.sp) }
                        )
                    }
                    WeldPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = config.position == pos,
                            onClick = { onUpdateConfig { it.copy(position = pos) } },
                            label = { Text(pos.title, fontSize = 12.sp) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeaveTechnique.entries.forEach { weave ->
                        FilterChip(
                            selected = config.weave == weave,
                            onClick = { onUpdateConfig { it.copy(weave = weave) } },
                            label = { Text(weave.title, fontSize = 12.sp) }
                        )
                    }
                    InspectionStandard.entries.forEach { std ->
                        FilterChip(
                            selected = config.standard == std,
                            onClick = { onUpdateConfig { it.copy(standard = std) } },
                            label = { Text(std.shortLabel, fontSize = 12.sp) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Coaching", fontSize = 13.sp, color = WeldColors.TextPrimary)
                    Switch(
                        checked = config.showLiveCoaching,
                        onCheckedChange = { enabled -> onUpdateConfig { it.copy(showLiveCoaching = enabled) } }
                    )
                }
            }
        }

        // Machine controls: SMAW (Stick) & MIG (Flux Wire) — No Gas
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(WeldColors.CardSteel)
                .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (machineLocked) "MACHINE (PRE-SET)" else "MACHINE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = WeldColors.DarkBlue
                )
                Text(
                    text = "NO GAS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = WeldColors.TextMuted
                )
            }

            // Clean SMAW / MIG Process Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WeldColors.ElevatedSteel)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WeldProcess.entries.forEach { mode ->
                    val selected = process == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) WeldColors.DarkBlue else Color.Transparent)
                            .clickable(enabled = !machineLocked) {
                                onUpdateConfig { it.copy(settings = it.settings.copy(process = mode)) }
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else WeldColors.DarkBlue
                        )
                    }
                }
            }

            if (process == WeldProcess.MIG) {
                MachineSlider(
                    label = "Volts",
                    valueText = "${"%.1f".format(config.settings.voltage)} V",
                    value = config.settings.voltage,
                    range = 13.5f..24.5f,
                    enabled = !machineLocked,
                    onChange = { v -> onUpdateConfig { it.copy(settings = it.settings.copy(voltage = (v * 10f).roundToInt() / 10f)) } }
                )

                MachineSlider(
                    label = "Wire",
                    valueText = DoorChart.formatWfs(config.settings.wireFeedIpm, units),
                    value = config.settings.wireFeedIpm,
                    range = 100f..400f,
                    enabled = !machineLocked,
                    onChange = { wfs -> onUpdateConfig { it.copy(settings = it.settings.copy(wireFeedIpm = (wfs / 5f).roundToInt() * 5f)) } }
                )
            } else {
                MachineSlider(
                    label = "Amps",
                    valueText = "${config.settings.amperage.roundToInt()} A",
                    value = config.settings.amperage,
                    range = 45f..190f,
                    enabled = !machineLocked,
                    onChange = { a -> onUpdateConfig { it.copy(settings = it.settings.copy(amperage = (a / 5f).roundToInt() * 5f)) } }
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Electrode", fontSize = 13.sp, color = WeldColors.TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StickElectrode.entries.forEach { rod ->
                            val selected = config.settings.electrode == rod
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) WeldColors.DarkBlue else WeldColors.ElevatedSteel)
                                    .clickable(enabled = !machineLocked) {
                                        onUpdateConfig { it.copy(settings = it.settings.copy(electrode = rod)) }
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${rod.code} ${rod.diameter}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else WeldColors.DarkBlue
                                )
                            }
                        }
                    }
                }
            }

            MachineSlider(
                label = "Shade",
                valueText = "#${config.settings.lensShade}",
                value = config.settings.lensShade.toFloat(),
                range = 9f..13f,
                enabled = true,
                onChange = { s -> onUpdateConfig { it.copy(settings = it.settings.copy(lensShade = s.roundToInt())) } }
            )
        }

        Button(
            onClick = onStartWeld,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = WeldColors.DarkBlue, contentColor = Color.White)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Start Welding", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun MachineSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, color = WeldColors.TextPrimary)
            Text(
                text = valueText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = WeldColors.DarkBlue
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            enabled = enabled,
            modifier = Modifier.height(32.dp),
            colors = SliderDefaults.colors(
                thumbColor = WeldColors.DarkBlue,
                activeTrackColor = WeldColors.DarkBlue,
                inactiveTrackColor = WeldColors.ElevatedSteel
            )
        )
    }
}
