package com.denberg28.weld.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.SavedCoupon
import com.denberg28.weld.model.UnitSystem
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.sim.WeldInspector
import com.denberg28.weld.ui.theme.WeldColors
import kotlin.math.min

// UI — Interactive Macro-Etch Cross-Section Cutter
// Slide anywhere along the coupon to inspect penetration, legs, throat, undercut, and porosity.
@Composable
fun CrossSectionView(
    coupon: SavedCoupon,
    units: UnitSystem,
    showFilletGaugeOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    val defaultCut = remember(coupon.id) {
        if (coupon.nodes.isEmpty()) coupon.seamLengthMm * 0.5f
        else coupon.nodes[coupon.nodes.size / 2].seamMm
    }
    var cutLocationMm by remember(coupon.id) { mutableFloatStateOf(defaultCut) }

    val slice = remember(coupon.id, cutLocationMm) {
        WeldInspector.sliceCrossSection(
            nodes = coupon.nodes,
            locationMm = cutLocationMm,
            thickness = coupon.thickness,
            jointType = coupon.jointType
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(WeldColors.CardSteel)
            .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "CROSS-SECTION CUT",
                style = MaterialTheme.typography.labelMedium,
                color = WeldColors.InfoCobalt
            )
            Text(
                text = "Cut @ ${DoorChart.formatLengthMm(cutLocationMm, units)}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = WeldColors.TextPrimary
            )
        }

        Spacer(Modifier.height(8.dp))

        // Top mini-map of the welded coupon showing the cut line & defect pins.
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(WeldColors.PlateNavy)
        ) {
            val w = size.width
            val h = size.height
            val midY = h * 0.5f

            // Seam centerline
            drawLine(
                color = Color(0xFF3E5A80),
                start = Offset(8f, midY),
                end = Offset(w - 8f, midY),
                strokeWidth = 1.5f
            )

            // Deposited bead strip
            coupon.nodes.forEach { node ->
                val x = (node.seamMm / coupon.seamLengthMm).coerceIn(0f, 1f) * (w - 16f) + 8f
                val y = midY + (node.lateralMm / 12f) * (h * 0.35f)
                val r = (node.widthMm * 0.9f).coerceIn(3f, 12f)
                val tint = when {
                    node.burnThrough -> Color(0xFF451A1A)
                    node.porosityLevel > 0.3f -> Color(0xFF75685A)
                    else -> Color(0xFFD5E2F2)
                }
                drawCircle(color = tint, radius = r, center = Offset(x, y))
            }

            // Defect pin dots
            coupon.report.defects.forEach { defect ->
                val dx = (defect.locationMm / coupon.seamLengthMm).coerceIn(0f, 1f) * (w - 16f) + 8f
                drawCircle(color = WeldColors.DefectCrimson, radius = 4.5f, center = Offset(dx, 9f))
            }

            // Active bright sky-blue cut cursor line
            val cutX = (cutLocationMm / coupon.seamLengthMm).coerceIn(0f, 1f) * (w - 16f) + 8f
            drawLine(
                color = Color(0xFF60A5FA),
                start = Offset(cutX, 0f),
                end = Offset(cutX, h),
                strokeWidth = 3f
            )
        }

        Slider(
            value = cutLocationMm,
            onValueChange = { cutLocationMm = it },
            valueRange = 0f..coupon.seamLengthMm,
            colors = SliderDefaults.colors(
                thumbColor = WeldColors.DarkBlue,
                activeTrackColor = WeldColors.RoyalBlue,
                inactiveTrackColor = WeldColors.ElevatedSteel
            )
        )

        // Macro-etch cross-section canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(WeldColors.PlateNavy)
                .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(10.dp))
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f + (slice.lateralOffsetMm * 3.5f).coerceIn(-w * 0.25f, w * 0.25f)
            val pxPerMm = min(w / 28f, h / 16f)
            val plateTopY = h * 0.54f
            val plateThickPx = (slice.plateThicknessMm * pxPerMm * 1.35f).coerceIn(18f, h * 0.36f)
            val plateColor = Color(0xFF394657)
            val plateOutline = Color(0xFF7B8CA3)

            // Draw base metal plates according to joint geometry
            when (slice.jointType) {
                JointType.BEAD_ON_PLATE -> {
                    drawRect(
                        color = plateColor,
                        topLeft = Offset(w * 0.10f, plateTopY),
                        size = Size(w * 0.80f, plateThickPx)
                    )
                    drawRect(
                        color = plateOutline,
                        topLeft = Offset(w * 0.10f, plateTopY),
                        size = Size(w * 0.80f, plateThickPx),
                        style = Stroke(width = 2f)
                    )
                }
                JointType.LAP_JOINT -> {
                    // Bottom plate
                    drawRect(
                        color = plateColor,
                        topLeft = Offset(w * 0.10f, plateTopY),
                        size = Size(w * 0.80f, plateThickPx)
                    )
                    // Overlapping top plate on left half
                    drawRect(
                        color = Color(0xFF47576B),
                        topLeft = Offset(w * 0.10f, plateTopY - plateThickPx * 0.85f),
                        size = Size(w * 0.40f, plateThickPx * 0.85f)
                    )
                    drawRect(
                        color = plateOutline,
                        topLeft = Offset(w * 0.10f, plateTopY - plateThickPx * 0.85f),
                        size = Size(w * 0.40f, plateThickPx * 0.85f),
                        style = Stroke(width = 2f)
                    )
                }
                JointType.T_FILLET -> {
                    // Horizontal base plate
                    drawRect(
                        color = plateColor,
                        topLeft = Offset(w * 0.12f, plateTopY),
                        size = Size(w * 0.76f, plateThickPx)
                    )
                    // Vertical flange plate rising from center-left
                    val flangeW = plateThickPx.coerceIn(16f, 32f)
                    drawRect(
                        color = Color(0xFF47576B),
                        topLeft = Offset(w * 0.42f - flangeW, h * 0.10f),
                        size = Size(flangeW, plateTopY - h * 0.10f)
                    )
                    drawRect(
                        color = plateOutline,
                        topLeft = Offset(w * 0.42f - flangeW, h * 0.10f),
                        size = Size(flangeW, plateTopY - h * 0.10f),
                        style = Stroke(width = 2f)
                    )
                }
                JointType.V_GROOVE -> {
                    val gapHalf = 10f
                    val bevelTop = 36f
                    val leftPlate = Path().apply {
                        moveTo(w * 0.08f, plateTopY)
                        lineTo(w * 0.5f - bevelTop, plateTopY)
                        lineTo(w * 0.5f - gapHalf, plateTopY + plateThickPx)
                        lineTo(w * 0.08f, plateTopY + plateThickPx)
                        close()
                    }
                    val rightPlate = Path().apply {
                        moveTo(w * 0.92f, plateTopY)
                        lineTo(w * 0.5f + bevelTop, plateTopY)
                        lineTo(w * 0.5f + gapHalf, plateTopY + plateThickPx)
                        lineTo(w * 0.92f, plateTopY + plateThickPx)
                        close()
                    }
                    drawPath(leftPlate, color = plateColor)
                    drawPath(rightPlate, color = plateColor)
                    drawPath(leftPlate, color = plateOutline, style = Stroke(2f))
                    drawPath(rightPlate, color = plateOutline, style = Stroke(2f))
                    // Backing strip underneath
                    drawRect(
                        color = Color(0xFF2B3543),
                        topLeft = Offset(w * 0.34f, plateTopY + plateThickPx),
                        size = Size(w * 0.32f, 12f)
                    )
                }
            }

            // Draw weld nugget penetration + reinforcement crown
            val halfW = (slice.beadWidthMm * pxPerMm * 0.5f).coerceIn(14f, w * 0.30f)
            val crownH = (slice.crownHeightMm * pxPerMm * 1.15f).coerceIn(8f, h * 0.32f)
            val penDepth = (slice.penetrationMm * pxPerMm * 1.35f).coerceIn(5f, plateThickPx * 1.15f)
            val weldCenterX = if (slice.jointType == JointType.T_FILLET) w * 0.42f + halfW * 0.55f else cx

            // Heat-affected zone band around nugget
            val hazPath = Path().apply {
                moveTo(weldCenterX - halfW - 8f, plateTopY)
                quadraticTo(weldCenterX, plateTopY + penDepth + 14f, weldCenterX + halfW + 8f, plateTopY)
                close()
            }
            drawPath(hazPath, color = Color(0x558E5B32))

            // Etched weld metal nugget
            val nuggetPath = Path().apply {
                moveTo(weldCenterX - halfW, plateTopY)
                // Reinforcement crown above plate
                quadraticTo(weldCenterX, plateTopY - crownH * 1.8f, weldCenterX + halfW, plateTopY)
                // Penetration root below plate surface
                quadraticTo(weldCenterX, plateTopY + penDepth * 1.65f, weldCenterX - halfW, plateTopY)
                close()
            }
            drawPath(nuggetPath, color = Color(0xFF9EB5CC))
            drawPath(nuggetPath, color = Color(0xFFE2ECF7), style = Stroke(width = 2f))

            // Undercut groove highlight at toes
            if (slice.undercutMm > 0.55f) {
                val notchDepth = (slice.undercutMm * pxPerMm).coerceIn(4f, 14f)
                drawCircle(
                    color = WeldColors.DefectCrimson,
                    radius = notchDepth * 0.55f,
                    center = Offset(weldCenterX - halfW, plateTopY + notchDepth * 0.35f)
                )
                drawCircle(
                    color = WeldColors.DefectCrimson,
                    radius = notchDepth * 0.55f,
                    center = Offset(weldCenterX + halfW, plateTopY + notchDepth * 0.35f)
                )
            }

            // Cold lap / overlap lip warning
            if (slice.overlapMm > 0.7f) {
                drawLine(
                    color = WeldColors.MoltenAmber,
                    start = Offset(weldCenterX - halfW - 6f, plateTopY - 2f),
                    end = Offset(weldCenterX - halfW + 5f, plateTopY - 2f),
                    strokeWidth = 4f
                )
                drawLine(
                    color = WeldColors.MoltenAmber,
                    start = Offset(weldCenterX + halfW - 5f, plateTopY - 2f),
                    end = Offset(weldCenterX + halfW + 6f, plateTopY - 2f),
                    strokeWidth = 4f
                )
            }

            // Porosity gas voids inside weld nugget
            if (slice.porosityLevel > 0.2f) {
                val voidCount = (slice.porosityLevel * 7).toInt().coerceIn(2, 7)
                for (i in 0 until voidCount) {
                    val frac = (i + 1f) / (voidCount + 1f)
                    val vx = weldCenterX - halfW * 0.65f + frac * (halfW * 1.3f)
                    val vy = plateTopY + ((i % 2) * 8f - 4f)
                    drawCircle(color = Color(0xFF0A0E14), radius = 3.5f, center = Offset(vx, vy))
                    drawCircle(color = WeldColors.DefectCrimson, radius = 3.5f, center = Offset(vx, vy), style = Stroke(1.2f))
                }
            }

            // Burn-through melt-out indicator
            if (slice.burnThrough) {
                drawRect(
                    color = Color(0xCCDC2626),
                    topLeft = Offset(weldCenterX - 10f, plateTopY),
                    size = Size(20f, plateThickPx + 14f)
                )
            }

            // Optional Workshop Fillet Gauge Overlay
            if (showFilletGaugeOverlay) {
                val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                drawLine(
                    color = WeldColors.SafeEmerald,
                    start = Offset(weldCenterX - halfW, plateTopY - crownH),
                    end = Offset(weldCenterX + halfW, plateTopY - crownH),
                    strokeWidth = 1.8f,
                    pathEffect = dashed
                )
                drawLine(
                    color = WeldColors.SafeEmerald,
                    start = Offset(weldCenterX, plateTopY - crownH),
                    end = Offset(weldCenterX, plateTopY + penDepth),
                    strokeWidth = 1.8f,
                    pathEffect = dashed
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Measured macro dimensions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricPill("Width", DoorChart.formatLengthMm(slice.beadWidthMm, units))
            MetricPill("Pen", DoorChart.formatLengthMm(slice.penetrationMm, units))
            MetricPill("Crown", DoorChart.formatLengthMm(slice.crownHeightMm, units))
            MetricPill("Throat", DoorChart.formatLengthMm(slice.effectiveThroatMm, units))
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Column {
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            color = WeldColors.TextMuted,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = WeldColors.TextPrimary,
            fontFamily = FontFamily.Monospace
        )
    }
}
