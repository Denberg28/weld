package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.InspectionStandard
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.UnitSystem
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.ui.components.DoorChartDialog
import com.denberg28.weld.ui.state.SessionConfig
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing
import kotlin.math.roundToInt

// UI — Machine & Coupon Setup Screen
// Lets welders dial in Voltage, Wire Feed Speed, Shielding Gas, Lens Shade, and (in Free Practice) joint parameters.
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
    val rec = DoorChart.recommend(config.thickness, config.jointType, config.position)

    if (showDoorChart) {
        DoorChartDialog(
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
        verticalArrangement = Arrangement.spacedBy(WeldSpacing.SectionGap)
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
                    Text(
                        text = config.level?.title ?: "Free Practice Setup",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${config.jointType.title} • ${config.position.title} (${config.position.code})",
                        fontSize = 12.sp,
                        color = WeldColors.TextSecondary
                    )
                }
            }
            OutlinedButton(onClick = { showDoorChart = true }) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = WeldColors.ArcOrange)
                Spacer(Modifier.width(4.dp))
                Text("Chart", color = WeldColors.ArcOrange, fontSize = 12.sp)
            }
        }

        // Level briefing card (Career mode)
        if (config.level != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                    .background(if (config.level.isSetupChallenge) androidx.compose.ui.graphics.Color(0xFF2B2112) else WeldColors.CardSteel)
                    .border(
                        1.dp,
                        if (config.level.isSetupChallenge) WeldColors.MoltenAmber else WeldColors.BorderSteel,
                        RoundedCornerShape(WeldSpacing.CardRadius)
                    )
                    .padding(WeldSpacing.CardPadding)
            ) {
                Text(
                    text = if (config.level.isSetupChallenge) "SETUP CHALLENGE BRIEFING" else "JOB BRIEFING",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (config.level.isSetupChallenge) WeldColors.MoltenAmber else WeldColors.InfoCobalt
                )
                Spacer(Modifier.height(4.dp))
                Text(text = config.level.briefing, style = MaterialTheme.typography.bodyMedium, color = WeldColors.TextPrimary)
            }
        }

        // Free Practice coupon configuration selectors
        if (!isCareer) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                    .background(WeldColors.CardSteel)
                    .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
                    .padding(WeldSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("COUPON & JOINT", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = WeldColors.TextMuted)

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
                            label = {
                                Text(
                                    if (units == UnitSystem.IMPERIAL) thick.shortCode else thick.labelMetric,
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeldPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = config.position == pos,
                            onClick = { onUpdateConfig { it.copy(position = pos) } },
                            label = { Text("${pos.title} (${pos.code})", fontSize = 12.sp) }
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
                }

                Text("INSPECTION JUDGE", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = WeldColors.TextMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InspectionStandard.entries.forEach { std ->
                        FilterChip(
                            selected = config.standard == std,
                            onClick = { onUpdateConfig { it.copy(standard = std) } },
                            label = { Text(std.title, fontSize = 12.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Coaching Gauges", style = MaterialTheme.typography.bodyMedium, color = WeldColors.TextPrimary)
                    Switch(
                        checked = config.showLiveCoaching,
                        onCheckedChange = { enabled -> onUpdateConfig { it.copy(showLiveCoaching = enabled) } }
                    )
                }
            }
        }

        // MIG Welder Control Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                .background(WeldColors.CardSteel)
                .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
                .padding(WeldSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (machineLocked) "MIG MACHINE (PRE-DIALED FOR LVL 1)" else "MIG MACHINE CONTROLS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = WeldColors.ArcOrange
                )
                Text(
                    text = "Target: ${"%.1f".format(rec.voltageIdeal)}V / ${DoorChart.formatWfs(rec.wfsIdealIpm, units)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = if (config.level?.isSetupChallenge == true) WeldColors.TextMuted else WeldColors.SafeEmerald
                )
            }

            MachineSlider(
                label = "Voltage",
                valueText = "${"%.1f".format(config.settings.voltage)} V",
                value = config.settings.voltage,
                range = 13.5f..24.5f,
                enabled = !machineLocked,
                onChange = { v -> onUpdateConfig { it.copy(settings = it.settings.copy(voltage = (v * 10f).roundToInt() / 10f)) } }
            )

            MachineSlider(
                label = "Wire Feed Speed",
                valueText = DoorChart.formatWfs(config.settings.wireFeedIpm, units),
                value = config.settings.wireFeedIpm,
                range = 100f..400f,
                enabled = !machineLocked,
                onChange = { wfs -> onUpdateConfig { it.copy(settings = it.settings.copy(wireFeedIpm = (wfs / 5f).roundToInt() * 5f)) } }
            )

            val gasWarn = config.settings.gasFlowCfh < 15f
            MachineSlider(
                label = if (gasWarn) "Shielding Gas (LOW!)" else "Shielding Gas (75/25)",
                valueText = DoorChart.formatGas(config.settings.gasFlowCfh, units),
                value = config.settings.gasFlowCfh,
                range = 0f..40f,
                enabled = !machineLocked,
                warn = gasWarn,
                onChange = { gas -> onUpdateConfig { it.copy(settings = it.settings.copy(gasFlowCfh = gas.roundToInt().toFloat())) } }
            )

            MachineSlider(
                label = "Hood Lens Shade",
                valueText = "Shade ${config.settings.lensShade}",
                value = config.settings.lensShade.toFloat(),
                range = 9f..13f,
                enabled = true,
                onChange = { s -> onUpdateConfig { it.copy(settings = it.settings.copy(lensShade = s.roundToInt())) } }
            )
        }

        // Launch CTA
        Button(
            onClick = onStartWeld,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = WeldColors.ArcOrange)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("DROP HOOD & WELD", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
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
    warn: Boolean = false,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                color = if (warn) WeldColors.DefectCrimson else WeldColors.TextPrimary,
                fontWeight = if (warn) FontWeight.Bold else FontWeight.Medium
            )
            Text(
                text = valueText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (warn) WeldColors.DefectCrimson else WeldColors.ArcOrange
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = if (warn) WeldColors.DefectCrimson else WeldColors.ArcOrange,
                activeTrackColor = if (warn) WeldColors.DefectCrimson else WeldColors.ArcOrange,
                inactiveTrackColor = WeldColors.ElevatedSteel
            )
        )
    }
}
