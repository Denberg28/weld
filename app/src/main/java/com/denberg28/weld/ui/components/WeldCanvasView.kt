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
import androidx.compose.runtime.mutableLongStateOf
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
import kotlin.random.Random

// Canvas — Interactive 60 fps welding viewport supporting finger touch AND Android stylus tilt/pressure
// Edit spark density, bead ripple spacing, or nozzle offset here to tune visual feel.
private data class SparkParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val color: Color
)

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
    var sparks by remember { mutableStateOf<List<SparkParticle>>(emptyList()) }
    var frameTick by remember { mutableLongStateOf(0L) }

    val hoodItem = remember(equippedHoodId) { WorkshopCatalog.byId(equippedHoodId) }
    val lensItem = remember(equippedLensId) { WorkshopCatalog.byId(equippedLensId) }
    val hoodBorderColor = Color(hoodItem?.accentColorHex ?: 0xFFFF8A1F)
    val lensTintBase = Color(lensItem?.previewColorHex ?: 0xFF0A2A1E)

    val isVertical = position == WeldPosition.VERTICAL_UP

    // Lightweight 60 Hz animation ticker for sparks, molten puddle flicker, and post-arc cooling.
    LaunchedEffect(telemetry.isArcActive, sparks.isNotEmpty()) {
        val rng = Random(System.nanoTime())
        while (telemetry.isArcActive || sparks.isNotEmpty()) {
            delay(16L)
            frameTick++
            val updated = mutableListOf<SparkParticle>()
            sparks.forEach { p ->
                val nextLife = p.life - 0.055f
                if (nextLife > 0f) {
                    updated.add(
                        p.copy(
                            x = p.x + p.vx,
                            y = p.y + p.vy,
                            vy = p.vy + 0.35f,
                            life = nextLife
                        )
                    )
                }
            }
            val activePos = pointerPos
            if (telemetry.isArcActive && activePos != null) {
                val count = if (telemetry.arcStability < 0.6f) 6 else 3
                repeat(count) {
                    val angle = rng.nextFloat() * (2f * PI.toFloat())
                    val speed = 2.5f + rng.nextFloat() * (if (telemetry.arcStability < 0.6f) 9f else 5.5f)
                    val sparkColor = if (rng.nextFloat() > 0.35f) Color(0xFFFFC857) else Color(0xFFFF6B1A)
                    updated.add(
                        SparkParticle(
                            x = activePos.x,
                            y = activePos.y,
                            vx = cos(angle) * speed,
                            vy = sin(angle) * speed - 1.5f,
                            life = 0.7f + rng.nextFloat() * 0.45f,
                            color = sparkColor
                        )
                    )
                }
            }
            sparks = updated.takeLast(90)
        }
    }

    fun mapTouchToSample(event: MotionEvent, x: Float, y: Float, eventTimeMs: Long): WeldInputSample {
        val w = canvasSize.width.coerceAtLeast(1).toFloat()
        val h = canvasSize.height.coerceAtLeast(1).toFloat()
        val marginX = w * 0.10f
        val marginY = h * 0.12f

        // Map screen drag coordinates to physical coupon seam millimeters.
        val seamMm: Float
        val latMm: Float
        if (isVertical) {
            // Vertical-Up: bottom = 0 mm, top = seamLengthMm
            val usableH = (h - marginY * 2f).coerceAtLeast(1f)
            val progress = ((h - marginY - y) / usableH).coerceIn(0f, 1f)
            seamMm = progress * seamLengthMm
            latMm = ((x - w * 0.5f) / (w * 0.36f)) * 18f
        } else {
            // Flat / Horizontal: left = 0 mm, right = seamLengthMm
            val usableW = (w - marginX * 2f).coerceAtLeast(1f)
            val progress = ((x - marginX) / usableW).coerceIn(0f, 1f)
            seamMm = progress * seamLengthMm
            latMm = ((y - h * 0.5f) / (h * 0.36f)) * 18f
        }

        val isStylus = event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS
        val pressure = event.pressure.coerceIn(0.05f, 1.0f)

        // Stylus tilt/orientation directly drives torch travel & work angles; finger uses smooth defaults/controls.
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
            // Gentle stylus pressure keeps stickout right in the 9.5–13 mm sweet spot.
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
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF10151C))
            .border(3.dp, hoodBorderColor, RoundedCornerShape(16.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInteropFilter { event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        pointerPos = Offset(event.x, event.y)
                        onArcStart(mapTouchToSample(event, event.x, event.y, event.eventTime))
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        // Replay Android historical high-rate samples for smooth stylus/finger velocity tracking.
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
            // Read frameTick so Compose redraws animated sparks/arc glow smoothly.
            val pulse = (sin(frameTick * 0.45f) * 0.5f + 0.5f)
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

            // 1. Brushed mild-steel coupon plates
            val plateRectTopLeft = Offset(w * 0.05f, h * 0.06f)
            val plateRectSize = Size(w * 0.90f, h * 0.88f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF2B3440), Color(0xFF3A4656), Color(0xFF252E3A)),
                    start = plateRectTopLeft,
                    end = Offset(w * 0.95f, h * 0.94f)
                ),
                topLeft = plateRectTopLeft,
                size = plateRectSize
            )

            // Brushed mill-scale grain lines
            for (i in 1..14) {
                val frac = i / 15f
                if (isVertical) {
                    val gx = plateRectTopLeft.x + plateRectSize.width * frac
                    drawLine(
                        color = Color(0x16FFFFFF),
                        start = Offset(gx, plateRectTopLeft.y),
                        end = Offset(gx, plateRectTopLeft.y + plateRectSize.height),
                        strokeWidth = 1f
                    )
                } else {
                    val gy = plateRectTopLeft.y + plateRectSize.height * frac
                    drawLine(
                        color = Color(0x16FFFFFF),
                        start = Offset(plateRectTopLeft.x, gy),
                        end = Offset(plateRectTopLeft.x + plateRectSize.width, gy),
                        strokeWidth = 1f
                    )
                }
            }

            // 2. Joint geometry visual cues (Lap step, T-Fillet flange shadow, V-Groove bevels)
            val seamStart = seamToScreen(0f, 0f)
            val seamEnd = seamToScreen(seamLengthMm, 0f)

            when (jointType) {
                JointType.BEAD_ON_PLATE -> {
                    // Chalk scribe line
                    drawLine(
                        color = Color(0x55CBD5E1),
                        start = seamStart,
                        end = seamEnd,
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                }
                JointType.LAP_JOINT -> {
                    // Upper overlapping sheet plate + step shadow along seam
                    if (isVertical) {
                        drawRect(
                            color = Color(0x44000000),
                            topLeft = Offset(w * 0.50f, plateRectTopLeft.y),
                            size = Size(w * 0.45f, plateRectSize.height)
                        )
                    } else {
                        drawRect(
                            color = Color(0x44000000),
                            topLeft = Offset(plateRectTopLeft.x, h * 0.50f),
                            size = Size(plateRectSize.width, h * 0.44f)
                        )
                    }
                    drawLine(color = Color(0xFF0E1319), start = seamStart, end = seamEnd, strokeWidth = 4.5f)
                    drawLine(color = Color(0x88E2E8F0), start = seamStart - Offset(0f, 2f), end = seamEnd - Offset(0f, 2f), strokeWidth = 1.5f)
                }
                JointType.T_FILLET -> {
                    // Shadowed 90-degree vertical web rising along one side of the seam
                    if (isVertical) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(Color(0x880B0F14), Color(0x220B0F14)),
                                startX = w * 0.50f,
                                endX = w * 0.85f
                            ),
                            topLeft = Offset(w * 0.50f, plateRectTopLeft.y),
                            size = Size(w * 0.45f, plateRectSize.height)
                        )
                    } else {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0x220B0F14), Color(0x990B0F14)),
                                startY = plateRectTopLeft.y,
                                endY = h * 0.50f
                            ),
                            topLeft = plateRectTopLeft,
                            size = Size(plateRectSize.width, h * 0.44f)
                        )
                    }
                    drawLine(color = Color(0xFF080B0F), start = seamStart, end = seamEnd, strokeWidth = 5f)
                }
                JointType.V_GROOVE -> {
                    // Bright ground bevel faces converging into root gap
                    val bevelWidth = 24f
                    drawLine(color = Color(0x4494A3B8), start = seamStart, end = seamEnd, strokeWidth = bevelWidth * 2f)
                    drawLine(color = Color(0xFF151B23), start = seamStart, end = seamEnd, strokeWidth = 7f)
                }
            }

            // Optional Workshop Root Laser Guide
            if (showLaserGuide) {
                drawLine(
                    color = Color(0x88F43F5E),
                    start = seamStart,
                    end = seamEnd,
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f))
                )
            }

            // Start & Finish tack marks
            drawCircle(color = Color(0xFF34D399), radius = 11f, center = seamStart, style = Stroke(2.5f))
            drawCircle(color = Color(0xFFFF8A1F), radius = 11f, center = seamEnd, style = Stroke(2.5f))

            // 3. Deposited weld bead — HAZ, metallic dime ripples, defects, and glowing cooling tail
            val totalNodes = nodes.size
            val pxPerMmWidth = (if (isVertical) w else h) / 48f

            nodes.forEachIndexed { idx, node ->
                val center = seamToScreen(node.seamMm, node.lateralMm)
                val radiusPx = (node.widthMm * 0.5f * pxPerMmWidth).coerceIn(7f, 34f)
                val ageFromTip = totalNodes - 1 - idx
                val hotFactor = if (telemetry.isArcActive && ageFromTip < 16) {
                    (1f - ageFromTip / 16f).coerceIn(0f, 1f)
                } else {
                    0f
                }

                // Heat-Affected Zone (straw/blue thermal temper band)
                drawCircle(
                    color = Color(0x337C5832),
                    radius = radiusPx * 1.48f,
                    center = center
                )

                // Dark undercut groove at toes
                if (node.undercutMm > 0.65f) {
                    drawCircle(
                        color = Color(0xAA0C0F14),
                        radius = radiusPx * 1.12f,
                        center = center
                    )
                }

                // Solidified metallic steel bead or incandescent molten puddle
                val baseColor = when {
                    node.burnThrough -> Color(0xFF140B0B)
                    hotFactor > 0.65f -> Color(0xFFFFE599)
                    hotFactor > 0.30f -> Color(0xFFFF7A1A)
                    hotFactor > 0.05f -> Color(0xFF9B2C1F)
                    node.coldLap -> Color(0xFF7B8591)
                    else -> Color(0xFFAAB7C6)
                }
                drawCircle(color = baseColor, radius = radiusPx, center = center)

                // Stacked-dime ripple crescent highlight
                if (!node.burnThrough && idx % 2 == 0) {
                    val rippleAlpha = if (hotFactor > 0.2f) 0.55f else 0.42f
                    val highlight = if (hotFactor > 0.2f) Color(0xFFFFF8DC) else Color(0xFFE6EFFA)
                    drawArc(
                        color = highlight.copy(alpha = rippleAlpha),
                        startAngle = if (isVertical) 210f else 120f,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = Offset(center.x - radiusPx * 0.72f, center.y - radiusPx * 0.72f),
                        size = Size(radiusPx * 1.44f, radiusPx * 1.44f),
                        style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                    )
                }

                // Porosity pinholes
                if (node.porosityLevel > 0.22f && idx % 2 == 0) {
                    drawCircle(
                        color = Color(0xDD111317),
                        radius = (radiusPx * 0.22f).coerceIn(2f, 5f),
                        center = center + Offset((idx % 3 - 1) * 3.5f, ((idx + 1) % 3 - 1) * 3.5f)
                    )
                }

                // Burn-through blowout hole
                if (node.burnThrough) {
                    drawCircle(
                        color = Color(0xFF07080A),
                        radius = radiusPx * 0.68f,
                        center = center
                    )
                    drawCircle(
                        color = Color(0xAAFF4D1A),
                        radius = radiusPx * 0.72f,
                        center = center,
                        style = Stroke(width = 2f)
                    )
                }
            }

            // 4. Auto-darkening hood shade filter when arc is active!
            if (telemetry.isArcActive) {
                val shadeAlpha = ((lensShade - 8) * 0.085f).coerceIn(0.28f, 0.70f)
                drawRect(color = lensTintBase.copy(alpha = shadeAlpha))
            }

            // 5. Flying sparks
            sparks.forEach { p ->
                drawLine(
                    color = p.color.copy(alpha = p.life.coerceIn(0f, 1f)),
                    start = Offset(p.x, p.y),
                    end = Offset(p.x - p.vx * 1.6f, p.y - p.vy * 1.6f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }

            // 6. Live bright welding arc core + plasma bloom
            val activePos = pointerPos
            if (telemetry.isArcActive && activePos != null) {
                val glowRadius = (64f + pulse * 26f) * (if (telemetry.arcStability < 0.6f) 1.25f else 1.0f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xCC93E5FF),
                            Color(0x55FF9F1C),
                            Color.Transparent
                        ),
                        center = activePos,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = activePos
                )
                drawCircle(
                    color = Color.White,
                    radius = 10f + pulse * 4f,
                    center = activePos
                )
            }
        }
    }
}
