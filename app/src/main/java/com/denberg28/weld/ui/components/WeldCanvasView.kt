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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.denberg28.weld.model.BeadNode
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.LiveArcTelemetry
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldInputSample
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.model.WorkshopCatalog
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.ui.theme.WeldColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Canvas — Enlarged portrait vertical welding lane with Piano-Tile path & timed moving pacer
// In touch mode, the arc tip sits 42 dp above the fingertip so your finger never blocks the weld path.
// Stylus/pen input automatically switches to zero offset and uses native tilt/orientation/pressure.
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WeldCanvasView(
    nodes: List<BeadNode>,
    telemetry: LiveArcTelemetry,
    jointType: JointType,
    position: WeldPosition,
    weave: WeaveTechnique,
    seamLengthMm: Float,
    targetDurationSec: Float,
    lensShade: Int,
    equippedHoodId: String,
    equippedLensId: String,
    showCoachingPacer: Boolean,
    showLaserGuide: Boolean,
    manualStickoutMm: Float,
    manualWorkAngleDeg: Float,
    resetKey: Int,
    onElapsedSecChanged: (Float) -> Unit,
    onArcStart: (WeldInputSample) -> Unit,
    onArcStep: (WeldInputSample) -> Unit,
    onArcStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fingerOffsetPx = with(density) { 42.dp.toPx() }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var rawFingerPos by remember { mutableStateOf<Offset?>(null) }
    var torchTipPos by remember { mutableStateOf<Offset?>(null) }
    var lastIsStylus by remember { mutableStateOf(false) }
    var arcTick by remember { mutableIntStateOf(0) }
    var runStartClockMs by remember(resetKey) { mutableLongStateOf(0L) }
    var liveElapsedSec by remember(resetKey) { mutableFloatStateOf(0f) }

    val lensItem = remember(equippedLensId) { WorkshopCatalog.byId(equippedLensId) }
    val hoodItem = remember(equippedHoodId) { WorkshopCatalog.byId(equippedHoodId) }
    val lensTintBase = Color(lensItem?.previewColorHex ?: 0xFF0A2A1E)
    val frameBorder = if (equippedHoodId == "hood_classic") WeldColors.DarkBlue else Color(hoodItem?.accentColorHex ?: 0xFF0F264C)

    // Lightweight 30 Hz pacer + shimmer loop active only while welding; stops immediately on lift.
    LaunchedEffect(telemetry.isArcActive, resetKey) {
        if (!telemetry.isArcActive) return@LaunchedEffect
        if (runStartClockMs == 0L) {
            runStartClockMs = System.currentTimeMillis()
        }
        while (telemetry.isArcActive) {
            delay(33L)
            arcTick = (arcTick + 1) % 360
            val sec = ((System.currentTimeMillis() - runStartClockMs).coerceAtLeast(0L)) / 1000f
            liveElapsedSec = sec
            onElapsedSecChanged(sec)
        }
    }

    // Map screen coordinates (always full-height vertical lane for clear visibility around fingers).
    fun mapTouchToSample(event: MotionEvent, rawX: Float, rawY: Float, eventTimeMs: Long): Pair<Offset, WeldInputSample> {
        val w = canvasSize.width.coerceAtLeast(1).toFloat()
        val h = canvasSize.height.coerceAtLeast(1).toFloat()
        val isStylus = event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS

        // Offset torch tip above finger so finger never hides the puddle or path; stylus stays exact.
        val tipX = rawX
        val tipY = if (isStylus) rawY else (rawY - fingerOffsetPx)

        val topMargin = h * 0.08f
        val bottomMargin = h * 0.16f // Extra room below START for comfortable finger landing
        val usableH = (h - topMargin - bottomMargin).coerceAtLeast(1f)
        val progress = ((h - bottomMargin - tipY) / usableH).coerceIn(0f, 1f)
        val seamMm = progress * seamLengthMm

        // Magnified lateral scale: 42% of width = ±12 mm so the path & bead are wide and unmistakable.
        val latMm = ((tipX - w * 0.5f) / (w * 0.42f)) * 12f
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

        val sample = WeldInputSample(
            timestampMs = eventTimeMs,
            seamProgressMm = seamMm,
            lateralOffsetMm = latMm.coerceIn(-20f, 20f),
            travelAngleDeg = travelAngle,
            workAngleDeg = workAngle,
            stickoutMm = stickoutMm,
            isStylus = isStylus,
            stylusPressure = pressure
        )
        return Offset(tipX, tipY) to sample
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(WeldColors.PlateNavy)
            .border(2.dp, frameBorder, RoundedCornerShape(16.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInteropFilter { event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        if (runStartClockMs == 0L) {
                            runStartClockMs = System.currentTimeMillis()
                        }
                        val isStylus = event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS
                        lastIsStylus = isStylus
                        rawFingerPos = Offset(event.x, event.y)
                        val (tip, sample) = mapTouchToSample(event, event.x, event.y, event.eventTime)
                        torchTipPos = tip
                        onArcStart(sample)
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        for (h in 0 until event.historySize) {
                            val hx = event.getHistoricalX(0, h)
                            val hy = event.getHistoricalY(0, h)
                            val ht = event.getHistoricalEventTime(h)
                            val (_, histSample) = mapTouchToSample(event, hx, hy, ht)
                            onArcStep(histSample)
                        }
                        rawFingerPos = Offset(event.x, event.y)
                        val (tip, sample) = mapTouchToSample(event, event.x, event.y, event.eventTime)
                        torchTipPos = tip
                        onArcStep(sample)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        rawFingerPos = null
                        torchTipPos = null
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
            val topMargin = h * 0.08f
            val bottomMargin = h * 0.16f
            val usableH = (h - topMargin - bottomMargin).coerceAtLeast(1f)
            val laneHalfW = w * 0.19f

            fun seamToScreen(seamMm: Float, latMm: Float): Offset {
                val frac = (seamMm / seamLengthMm).coerceIn(0f, 1f)
                val x = w * 0.5f + (latMm / 12f) * (w * 0.42f)
                val y = (h - bottomMargin) - frac * usableH
                return Offset(x, y)
            }

            // 1. Deep navy steel coupon background + joint contrast panels
            drawRect(color = Color(0xFF0E203B), size = size)
            val plateRect = Size(w * 0.88f, h * 0.90f)
            val plateTopLeft = Offset(w * 0.06f, h * 0.05f)
            drawRoundRect(
                color = Color(0xFF172F52),
                topLeft = plateTopLeft,
                size = plateRect,
                cornerRadius = CornerRadius(14f, 14f)
            )

            val seamStart = seamToScreen(0f, 0f)
            val seamEnd = seamToScreen(seamLengthMm, 0f)

            // 2. Joint geometry backdrop
            when (jointType) {
                JointType.LAP_JOINT -> {
                    drawRect(
                        color = Color(0x36081224),
                        topLeft = Offset(w * 0.50f, plateTopLeft.y),
                        size = Size(w * 0.44f, plateRect.height)
                    )
                }
                JointType.T_FILLET -> {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0x66061020), Color.Transparent),
                            startX = w * 0.50f,
                            endX = w * 0.92f
                        ),
                        topLeft = Offset(w * 0.50f, plateTopLeft.y),
                        size = Size(w * 0.44f, plateRect.height)
                    )
                }
                JointType.V_GROOVE -> {
                    drawRect(
                        color = Color(0x2860A5FA),
                        topLeft = Offset(w * 0.50f - laneHalfW * 0.72f, seamEnd.y),
                        size = Size(laneHalfW * 1.44f, seamStart.y - seamEnd.y)
                    )
                }
                JointType.BEAD_ON_PLATE -> Unit
            }

            // 3. Wide Piano-Tile Weld Lane & Beat/Second Bars
            drawRoundRect(
                color = Color(0x22FFFFFF),
                topLeft = Offset(w * 0.5f - laneHalfW, seamEnd.y - 12f),
                size = Size(laneHalfW * 2f, (seamStart.y - seamEnd.y) + 24f),
                cornerRadius = CornerRadius(16f, 16f)
            )
            // Crisp white/blue side lane rails so the path stays visible around the finger
            drawLine(
                color = Color(0x8893C5FD),
                start = Offset(w * 0.5f - laneHalfW, seamStart.y),
                end = Offset(w * 0.5f - laneHalfW, seamEnd.y),
                strokeWidth = 3f
            )
            drawLine(
                color = Color(0x8893C5FD),
                start = Offset(w * 0.5f + laneHalfW, seamStart.y),
                end = Offset(w * 0.5f + laneHalfW, seamEnd.y),
                strokeWidth = 3f
            )

            // Piano-Tile horizontal timing beats (1 beat every 2 seconds of target time)
            if (showCoachingPacer) {
                val beatCount = (targetDurationSec / 2f).toInt().coerceIn(4, 14)
                for (b in 1 until beatCount) {
                    val frac = b.toFloat() / beatCount.toFloat()
                    val y = seamStart.y - frac * (seamStart.y - seamEnd.y)
                    drawLine(
                        color = Color(0x44FFFFFF),
                        start = Offset(w * 0.5f - laneHalfW + 6f, y),
                        end = Offset(w * 0.5f + laneHalfW - 6f, y),
                        strokeWidth = 2f
                    )
                }
            }

            // Exact target movement path curve (Stringer line, Whip-Pause pulses, or C-Weave curve)
            val targetPath = Path()
            val segments = 64
            for (s in 0..segments) {
                val p = s.toFloat() / segments.toFloat()
                val pt = seamToScreen(p * seamLengthMm, DoorChart.targetLateralMmAtProgress(p, weave))
                if (s == 0) targetPath.moveTo(pt.x, pt.y) else targetPath.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = targetPath,
                color = if (showLaserGuide) Color(0xCCF43F5E) else Color(0xAAFFFFFF),
                style = Stroke(
                    width = 4f,
                    pathEffect = if (weave == WeaveTechnique.STRINGER) PathEffect.dashPathEffect(floatArrayOf(16f, 12f)) else null
                )
            )

            // Start (bottom, emerald ring) & Finish (top, white/blue ring) markers
            drawCircle(Color(0xFF34D399), radius = 14f, center = seamStart, style = Stroke(4f))
            drawCircle(Color(0xFF60A5FA), radius = 14f, center = seamEnd, style = Stroke(4f))

            // 4. Piano-Tile Moving Rhythm Tile (glides at the exact required travel speed & weave!)
            if (showCoachingPacer) {
                val pacerFrac = (liveElapsedSec / targetDurationSec.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val pacerSeamMm = pacerFrac * seamLengthMm
                val pacerLatMm = DoorChart.targetLateralMmAtProgress(pacerFrac, weave)
                val pacerPos = seamToScreen(pacerSeamMm, pacerLatMm)

                val userSeamMm = nodes.lastOrNull()?.seamMm ?: 0f
                val deltaFrac = (userSeamMm - pacerSeamMm) / seamLengthMm
                val tileColor = when {
                    !telemetry.isArcActive && nodes.isEmpty() -> Color(0xFF3B82F6)
                    pacerFrac >= 0.99f -> Color(0xFF34D399)
                    abs(deltaFrac) <= 0.12f -> Color(0xFF22C55E) // On pace!
                    deltaFrac > 0.12f -> Color(0xFFF59E0B)       // Ahead (too fast)
                    else -> Color(0xFFEF4444)                    // Behind (too slow)
                }

                val tileW = laneHalfW * 1.45f
                val tileH = 38f
                drawRoundRect(
                    color = tileColor.copy(alpha = 0.34f),
                    topLeft = Offset(pacerPos.x - tileW * 0.5f, pacerPos.y - tileH * 0.5f),
                    size = Size(tileW, tileH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(pacerPos.x - tileW * 0.5f, pacerPos.y - tileH * 0.5f),
                    size = Size(tileW, tileH),
                    cornerRadius = CornerRadius(12f, 12f),
                    style = Stroke(width = 3f)
                )
                drawCircle(color = tileColor, radius = 8f, center = pacerPos)
            }

            // 5. Enlarged Deposited Weld Bead (high contrast silver steel + molten glowing tip)
            val totalNodes = nodes.size
            val pxPerMmWidth = w / 26f // Magnified bead scale for effortless visibility

            nodes.forEachIndexed { idx, node ->
                val center = seamToScreen(node.seamMm, node.lateralMm)
                val radiusPx = (node.widthMm * 0.5f * pxPerMmWidth).coerceIn(11f, 38f)
                val age = totalNodes - 1 - idx
                val hot = telemetry.isArcActive && age < 10

                val fill = when {
                    node.burnThrough -> Color(0xFF451A1A)
                    hot && age < 4 -> Color(0xFFFFF0B3)
                    hot -> Color(0xFFFF922B)
                    node.coldLap -> Color(0xFF8BA0B8)
                    else -> Color(0xFFD5E2F2)
                }
                drawCircle(color = fill, radius = radiusPx, center = center)

                if (!node.burnThrough && idx % 2 == 0) {
                    drawArc(
                        color = Color(0xAAFFFFFF),
                        startAngle = 210f,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = Offset(center.x - radiusPx * 0.68f, center.y - radiusPx * 0.68f),
                        size = Size(radiusPx * 1.36f, radiusPx * 1.36f),
                        style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                    )
                }

                if (node.porosityLevel > 0.25f && idx % 2 == 0) {
                    drawCircle(Color(0xDD0B1526), radius = 4f, center = center)
                }
                if (node.burnThrough) {
                    drawCircle(Color(0xFF140707), radius = radiusPx * 0.55f, center = center)
                }
            }

            // 6. Auto-darkening hood filter + crisp arc glow & minimal sparks
            val tip = torchTipPos
            if (telemetry.isArcActive) {
                val shadeAlpha = ((lensShade - 8) * 0.065f).coerceIn(0.18f, 0.48f)
                drawRect(color = lensTintBase.copy(alpha = shadeAlpha))

                if (tip != null) {
                    val shimmer = (sin(arcTick * 0.7f) * 0.5f + 0.5f)
                    val glowR = 54f + shimmer * 12f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color(0xAA93C5FD), Color.Transparent),
                            center = tip,
                            radius = glowR
                        ),
                        radius = glowR,
                        center = tip
                    )
                    drawCircle(Color.White, radius = 10f, center = tip)

                    val rayCount = if (telemetry.arcStability < 0.6f) 7 else 4
                    for (i in 0 until rayCount) {
                        val angle = ((arcTick * 31 + i * (360 / rayCount)) % 360) * (PI.toFloat() / 180f)
                        val r1 = 15f
                        val r2 = 28f + ((arcTick + i * 7) % 16)
                        drawLine(
                            color = Color(0xDDFFE082),
                            start = Offset(tip.x + cos(angle) * r1, tip.y + sin(angle) * r1),
                            end = Offset(tip.x + cos(angle) * r2, tip.y + sin(angle) * r2),
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // 7. Finger Sightline Handle (connects finger pad below to clear torch tip above!)
            val finger = rawFingerPos
            if (!lastIsStylus && finger != null && tip != null) {
                drawLine(
                    color = Color(0xAAFFFFFF),
                    start = finger,
                    end = tip,
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )
                drawCircle(
                    color = Color(0x44FFFFFF),
                    radius = 22f,
                    center = finger
                )
                drawCircle(
                    color = Color.White,
                    radius = 22f,
                    center = finger,
                    style = Stroke(width = 2f)
                )
            }
        }
    }
}
