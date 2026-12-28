package com.denberg28.weld.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.UnitSystem
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.ui.theme.WeldColors

// UI — Shop Door Chart reference dialog
// Shows realistic starting ranges for ER70S-6 short-circuit MIG on mild steel.
@Composable
fun DoorChartDialog(
    currentThickness: PlateThickness,
    currentJoint: JointType,
    currentPosition: WeldPosition,
    units: UnitSystem,
    allowApply: Boolean,
    onApplyRecommended: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeRec = DoorChart.recommend(currentThickness, currentJoint, currentPosition)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WeldColors.CardSteel,
        title = {
            Column {
                Text(
                    text = "WELDER DOOR CHART",
                    style = MaterialTheme.typography.titleLarge,
                    color = WeldColors.ArcOrange
                )
                Text(
                    text = "${currentJoint.title} • ${currentPosition.title} (${currentPosition.code}) • 75/25 Ar/CO₂",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Starting ranges for solid wire ER70S-6 mild steel. Always verify on scrap in the real shop.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp
                )

                PlateThickness.entries.forEach { thickness ->
                    val rec = DoorChart.recommend(thickness, currentJoint, currentPosition)
                    val isSelected = thickness == currentThickness
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) WeldColors.ElevatedSteel else WeldColors.BgSteel)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) WeldColors.ArcOrange else WeldColors.BorderSteel,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (units == UnitSystem.IMPERIAL) thickness.labelImperial else thickness.labelMetric,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) WeldColors.ArcOrange else WeldColors.TextPrimary,
                                fontSize = 13.sp
                            )
                            if (isSelected) {
                                Text(
                                    text = "CURRENT JOB",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WeldColors.SafeEmerald
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Volts: ${"%.1f".format(rec.voltageMin)}–${"%.1f".format(rec.voltageMax)} V  (Ideal ${"%.1f".format(rec.voltageIdeal)} V)",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = WeldColors.TextPrimary
                        )
                        Text(
                            text = "Wire: ${DoorChart.formatWfs(rec.wfsMinIpm, units)} – ${DoorChart.formatWfs(rec.wfsMaxIpm, units)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = WeldColors.TextSecondary
                        )
                        Text(
                            text = "Travel: ${DoorChart.formatSpeed(rec.travelSpeedMinIpm, units)} – ${DoorChart.formatSpeed(rec.travelSpeedMaxIpm, units)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = WeldColors.TextSecondary
                        )
                    }
                }

                Text(
                    text = "Gas: ${DoorChart.formatGas(activeRec.gasMinCfh, units)}–${DoorChart.formatGas(activeRec.gasMaxCfh, units)}  •  Stickout: ${DoorChart.formatLengthMm(activeRec.stickoutMinMm, units)}–${DoorChart.formatLengthMm(activeRec.stickoutMaxMm, units)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = WeldColors.InfoCobalt
                )
            }
        },
        confirmButton = {
            if (allowApply) {
                Button(
                    onClick = {
                        onApplyRecommended()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WeldColors.ArcOrange)
                ) {
                    Text("Apply Ideal", fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Close", color = WeldColors.ArcOrange) }
            }
        },
        dismissButton = {
            if (allowApply) {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = WeldColors.TextSecondary)
                }
            }
        }
    )
}
