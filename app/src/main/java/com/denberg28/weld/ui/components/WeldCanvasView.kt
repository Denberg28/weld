package com.denberg28.weld.ui.components

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.denberg28.weld.model.BeadNode
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.LiveArcTelemetry
import com.denberg28.weld.model.WeldInputSample
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.model.WorkshopCatalog
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Canvas — Lightweight welding viewport supporting finger touch AND Android stylus tilt/pressure
// Uses a zero-allocation arc flicker ticker that runs only while the arc is active.
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WeldCanvasView(
    nodes: List<BeadNode>,
    telemetry: LiveArcTelemetry,
    jointType: JointType,
    position: WeldPosition,
    seamLengthMm: Float,
    lensShade: Int,
    equippedHoodId: String,
    equippedLensId: String,
    showLaserGuide: Boolean,
    manualStickoutMm: Float,
    manualWorkAngleDeg: Float,
    onArcStart: (WeldInputSample) -> Unit,
    onArcStep: (WeldInputSample) -> Unit,
    onArcStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var pointerPos by remember { mutableStateOf<Offset?>(null) }
    var arcTick by remember { mutableIntStateOf(0) }

    val hoodItem = remember(equippedHoodId) { WorkshopCatalog.byId(equippedHoodId) }
    val lensItem = remember(equippedLensId) { WorkshopCatalog.byId(equippedLensId) }
    val hoodBorderColor = Color(hoodItem?.accentColorHex ?: 0xFFFF8A1F)
    val lensTintBase = Color(lensItem?.previewColorHex ?: 0xFF0A2A1E)
    val isVertical = position == WeldPosition.VERTICAL_UP

    // Lightweight 24 Hz ticker active only while welding; stops immediately on finger/pen lift.
    LaunchedEffect(telemetry.isArcActive) {
        while (telemetry.isArcActive) {
            delay(42L)
            arcTick = (arcTick + 1) % 360
        }
    }

    fun mapTouchToSample(event: MotionEvent, x: Float, y: Float, eventTimeMs: Long): WeldInputSample {
        val w = canvasSize.width.coerceAtLeast(1).toFloat()
        val h = canvasSize.height.coerceAtLeast(1).toFloat()
        val marginX = w * 0.10f
        val marginY = h * 0.12f

        val seamMm: Float
        val latMm: Float
        if (isVertical) {
            val usableH = (h - marginY * 2f).coerceAtLeast(1f)
            val progress = ((h - marginY - y) / usableH).coerceIn(0f, 1f)
            seamMm = progress * seamLengthMm
            latMm = ((x - w * 0.5f) / (w * 0.36f)) * 18f
        } else {
            val usableW = (w - marginX * 2f).coerceAtLeast(1f)
            val progress = ((x - marginX) / usableW).coerceIn(0f, 1f)
            seamMm = progress * seamLengthMm
            latMm = ((y - h * 0.5f) / (h * 0.36f)) * 18f
        }

        val isStylus = event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS
        val pressure = event.pressure.coerceIn(0.05f, 1.0f)

        val travelAngle: Float
        val workAngle: Float
        val stickoutMm: Float
        if (isStylus) {
            val tiltRad = event.getAxisValue(MotionEvent.AXIS_TILT)
            val orientRad = event.getAxisValue(MotionEvent.AXIS_ORIENTATION)
            val tiltDeg = Math.toDegrees(tiltRad.toDouble()).toFloat().coerceIn(0f, 65f)
            travelAngle = (tiltDeg * sin(orientRad.toDouble()).toFloat()).coerceIn(-30f, 35f)
            val lateralTilt = abs(tiltDeg * cos(orientRad.toDouble()).toFloat())
            workAngle = (90f - lateralTilt).coerceIn(25f, 90f)
            stickoutMm = (18f - pressure * 10f).coerceIn(7f, 20f)
        } else {
            travelAngle = 12f
            workAngle = manualWorkAngleDeg
            stickoutMm = manualStickoutMm
        }

        return WeldInputSample(
            timestampMs = eventTimeMs,
            seamProgressMm = seamMm,
            lateralOffsetMm = latMm.coerceIn(-20f, 20f),
            travelAngleDeg = travelAngle,
            workAngleDeg = workAngle,
            stickoutMm = stickoutMm,
            isStylus = isStylus,
            stylusPressure = pressure
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF10151C))
            .border(2.dp, hoodBorderColor, RoundedCornerShape(14.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInteropFilter { event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        pointerPos = Offset(event.x, event.y)
                        onArcStart(mapTouchToSample(event, event.x, event.y, event.eventTime))
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        for (h in 0 until event.historySize) {
                            val hx = event.getHistoricalX(0, h)
                            val hy = event.getHistoricalY(0, h)
                            val ht = event.getHistoricalEventTime(h)
                            onArcStep(mapTouchToSample(event, hx, hy, ht))
                        }
                        pointerPos = Offset(event.x, event.y)
                        onArcStep(mapTouchToSample(event, event.x, event.y, event.eventTime))
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        pointerPos = null
                        onArcStop()
                        true
                    }
                    else -> false
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val marginX = w * 0.10f
            val marginY = h * 0.12f

            fun seamToScreen(seamMm: Float, latMm: Float): Offset {
                val frac = (seamMm / seamLengthMm).coerceIn(0f, 1f)
                return if (isVertical) {
                    val x = w * 0.5f + (latMm / 18f) * (w * 0.36f)
                    val y = (h - marginY) - frac * (h - marginY * 2f)
                    Offset(x, y)
                } else {
                    val x = marginX + frac * (w - marginX * 2f)
                    val y = h * 0.5f + (latMm / 18f) * (h * 0.36f)
                    Offset(x, y)
                }
            }

            // 1. Clean matte steel plate
            val plateTopLeft = Offset(w * 0.05f, h * 0.06f)
            val plateSize = Size(w * 0.90f, h * 0.88f)
            drawRect(color = Color(0xFF2B3440), topLeft = plateTopLeft, size = plateSize)

            // 2. Joint seam reference
            val seamStart = seamToScreen(0f, 0f)
            val seamEnd = seamToScreen(seamLengthMm, 0f)

            when (jointType) {
                JointType.BEAD_ON_PLATE -> {
                    drawLine(
                        color = Color(0x55CBD5E1),
                        start = seamStart,
                        end = seamEnd,
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                }
                JointType.LAP_JOINT -> {
                    if (isVertical) {
                        drawRect(Color(0x38000000), Offset(w * 0.50f, plateTopLeft.y), Size(w * 0.45f, plateSize.height))
                    } else {
                        drawRect(Color(0x38000000), Offset(plateTopLeft.x, h * 0.50f), Size(plateSize.width, h * 0.44f))
                    }
                    drawLine(Color(0xFF0E1319), seamStart, seamEnd, strokeWidth = 4f)
                }
                JointType.T_FILLET -> {
                    if (isVertical) {
                        drawRect(Color(0x550B0F14), Offset(w * 0.50f, plateTopLeft.y), Size(w * 0.45f, plateSize.height))
                    } else {
                        drawRect(Color(0x550B0F14), plateTopLeft, Size(plateSize.width, h * 0.44f))
                    }
                    drawLine(Color(0xFF080B0F), seamStart, seamEnd, strokeWidth = 4.5f)
                }
                JointType.V_GROOVE -> {
                    drawLine(Color(0x3394A3B8), seamStart, seamEnd, strokeWidth = 40f)
                    drawLine(Color(0xFF151B23), seamStart, seamEnd, strokeWidth = 6f)
                }
            }

            if (showLaserGuide) {
                drawLine(
                    color = Color(0x88F43F5E),
                    start = seamStart,
                    end = seamEnd,
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                )
            }

            // Start (green) & Finish (orange) tacks
            drawCircle(Color(0xFF34D399), radius = 9f, center = seamStart, style = Stroke(2.5f))
            drawCircle(Color(0xFFFF8A1F), radius = 9f, center = seamEnd, style = Stroke(2.5f))

            // 3. Deposited weld bead
            val totalNodes = nodes.size
            val pxPerMmWidth = (if (isVertical) w else h) / 48f

            nodes.forEachIndexed { idx, node ->
                val center = seamToScreen(node.seamMm, node.lateralMm)
                val radiusPx = (node.widthMm * 0.5f * pxPerMmWidth).coerceIn(7f, 32f)
                val age = totalNodes - 1 - idx
                val hot = telemetry.isArcActive && age < 10

                val fill = when {
                    node.burnThrough -> Color(0xFF140B0B)
                    hot && age < 4 -> Color(0xFFFFDE8A)
                    hot -> Color(0xFFFF7A1A)
                    node.coldLap -> Color(0xFF7B8591)
                    else -> Color(0xFFAAB7C6)
                }
                drawCircle(color = fill, radius = radiusPx, center = center)

                if (!node.burnThrough && idx % 3 == 0) {
                    drawArc(
                        color = Color(0x55E6EFFA),
                        startAngle = if (isVertical) 210f else 120f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(center.x - radiusPx * 0.7f, center.y - radiusPx * 0.7f),
                        size = Size(radiusPx * 1.4f, radiusPx * 1.4f),
                        style = Stroke(width = 2f, cap = StrokeCap.Round)
                    )
                }

                if (node.porosityLevel > 0.25f && idx % 2 == 0) {
                    drawCircle(Color(0xDD111317), radius = 3f, center = center)
                }
                if (node.burnThrough) {
                    drawCircle(Color(0xFF07080A), radius = radiusPx * 0.65f, center = center)
                }
            }

            // 4. Auto-darkening shade tint + subtle deterministic arc glow & sparks
            if (telemetry.isArcActive) {
                val shadeAlpha = ((lensShade - 8) * 0.08f).coerceIn(0.25f, 0.62f)
                drawRect(color = lensTintBase.copy(alpha = shadeAlpha))

                val activePos = pointerPos
                if (activePos != null) {
                    val shimmer = (sin(arcTick * 0.7f) * 0.5f + 0.5f)
                    val glowRadius = 52f + shimmer * 14f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color(0xAA93E5FF), Color.Transparent),
                            center = activePos,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = activePos
                    )
                    drawCircle(Color.White, radius = 9f, center = activePos)

                    // Minimal deterministic spark rays (zero per-frame allocations)
                    val rayCount = if (telemetry.arcStability < 0.6f) 8 else 5
                    for (i in 0 until rayCount) {
                        val angle = ((arcTick * 29 + i * (360 / rayCount)) % 360) * (PI.toFloat() / 180f)
                        val startR = 14f
                        val endR = 26f + ((arcTick + i * 7) % 18)
                        drawLine(
                            color = Color(0xDDFFB703),
                            start = Offset(activePos.x + cos(angle) * startR, activePos.y + sin(angle) * startR),
                            end = Offset(activePos.x + cos(angle) * endR, activePos.y + sin(angle) * endR),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
