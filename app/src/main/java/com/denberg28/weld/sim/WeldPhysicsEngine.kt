package com.denberg28.weld.sim

import com.denberg28.weld.model.BeadNode
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.LiveArcTelemetry
import com.denberg28.weld.model.MachineSettings
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldInputSample
import com.denberg28.weld.model.WeldPosition
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// Simulation — Real-time MIG puddle & bead physics engine
// Pure Kotlin (zero Android imports) for deterministic testing and repeatable scoring.
class WeldPhysicsEngine(
    val jointType: JointType,
    val thickness: PlateThickness,
    val position: WeldPosition,
    val weave: WeaveTechnique,
    val seamLengthMm: Float,
    rawSettings: MachineSettings
) {
    val settings: MachineSettings = rawSettings.clamped()
    val recommendation: DoorChartRecommendation = DoorChart.recommend(thickness, jointType, position)

    private val _nodes = mutableListOf<BeadNode>()
    val nodes: List<BeadNode> get() = _nodes

    private var lastSample: WeldInputSample? = null
    private var dwellAnchorSample: WeldInputSample? = null
    private var endDwellAnchorMs: Long? = null
    private var arcStartMs: Long? = null
    private var smoothedSpeedIpm: Float = recommendation.travelSpeedIdealIpm
    private var ripplePhase: Float = 0f
    private var endDwellMs: Long = 0L
    private var lastOverheatDepositMs: Long = 0L
    private var strokeActive: Boolean = false

    val targetDurationSec: Float = DoorChart.targetDurationSeconds(seamLengthMm, thickness, jointType, position)
    val hasCraterFill: Boolean get() = endDwellMs >= 220L

    fun reset() {
        _nodes.clear()
        lastSample = null
        dwellAnchorSample = null
        endDwellAnchorMs = null
        arcStartMs = null
        smoothedSpeedIpm = recommendation.travelSpeedIdealIpm
        ripplePhase = 0f
        endDwellMs = 0L
        lastOverheatDepositMs = 0L
        strokeActive = false
    }

    fun startArc(sample: WeldInputSample): LiveArcTelemetry {
        strokeActive = true
        lastSample = sample
        dwellAnchorSample = sample
        endDwellAnchorMs = null
        if (arcStartMs == null) {
            arcStartMs = sample.timestampMs
        }
        endDwellMs = 0L
        lastOverheatDepositMs = sample.timestampMs
        return buildTelemetry(sample, speedIpm = 0f, active = true)
    }

    fun stepArc(sample: WeldInputSample): LiveArcTelemetry {
        if (!strokeActive) {
            return startArc(sample)
        }
        val prev = lastSample ?: return startArc(sample)
        val anchor = dwellAnchorSample ?: sample

        val dSeam = sample.seamProgressMm - prev.seamProgressMm
        val dLat = sample.lateralOffsetMm - prev.lateralOffsetMm
        val totalDistMm = hypot(dSeam.toDouble(), dLat.toDouble()).toFloat()

        // Measure true dwell from anchor (fixes 60–120 Hz sub-mm touch event inflation).
        val distFromAnchor = hypot(
            (sample.seamProgressMm - anchor.seamProgressMm).toDouble(),
            (sample.lateralOffsetMm - anchor.lateralOffsetMm).toDouble()
        ).toFloat()

        val continuousDwellMs: Long
        if (distFromAnchor >= 1.5f) {
            dwellAnchorSample = sample
            continuousDwellMs = 0L
        } else {
            continuousDwellMs = (sample.timestampMs - anchor.timestampMs).coerceAtLeast(0L)
            if (sample.seamProgressMm >= seamLengthMm * 0.85f) {
                endDwellMs = max(endDwellMs, continuousDwellMs)
            }
        }

        val minStepMm = 1.6f
        val dtFromPrevMs = (sample.timestampMs - prev.timestampMs).coerceAtLeast(1L)
        if (totalDistMm >= minStepMm || (_nodes.isEmpty() && dtFromPrevMs >= 80L)) {
            val dtSec = dtFromPrevMs / 1000f
            // In real welding, travel speed for weaves is progression along the joint axis (dSeam).
            val speedDistMm = if (weave == WeaveTechnique.STRINGER) {
                totalDistMm
            } else {
                max(abs(dSeam), totalDistMm * 0.35f)
            }
            val instantSpeedIpm = if (dtSec > 0.001f) (speedDistMm / dtSec) * 2.3622f else smoothedSpeedIpm
            smoothedSpeedIpm = (smoothedSpeedIpm * 0.65f + instantSpeedIpm * 0.35f).coerceIn(0.5f, 45f)

            val steps = max(1, (totalDistMm / minStepMm).toInt().coerceAtMost(8))
            for (i in 1..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val interpSample = sample.copy(
                    seamProgressMm = prev.seamProgressMm + dSeam * frac,
                    lateralOffsetMm = prev.lateralOffsetMm + dLat * frac
                )
                _nodes.add(computeBeadNode(interpSample, smoothedSpeedIpm))
            }
            lastSample = sample
            lastOverheatDepositMs = sample.timestampMs
        } else {
            // Only overheat after genuinely holding stationary past the crater-fill window.
            val overheatThresholdMs = when (thickness) {
                PlateThickness.SHEET_18GA -> 420L
                PlateThickness.PLATE_1_8 -> 800L
                PlateThickness.PLATE_1_4 -> 1050L
            }
            if (continuousDwellMs >= overheatThresholdMs && (sample.timestampMs - lastOverheatDepositMs) >= 220L) {
                smoothedSpeedIpm = (smoothedSpeedIpm * 0.65f).coerceIn(2.0f, 45f)
                _nodes.add(computeBeadNode(sample, smoothedSpeedIpm))
                lastSample = sample
                lastOverheatDepositMs = sample.timestampMs
            }
        }

        return buildTelemetry(sample, smoothedSpeedIpm, active = true)
    }

    fun stopArc(): LiveArcTelemetry {
        strokeActive = false
        val sample = lastSample
        return if (sample != null) {
            buildTelemetry(sample, speedIpm = 0f, active = false)
        } else {
            LiveArcTelemetry(
                isArcActive = false,
                targetSpeedMinIpm = recommendation.travelSpeedMinIpm,
                targetSpeedMaxIpm = recommendation.travelSpeedMaxIpm
            )
        }
    }

    // Physics — Compute single bead slice from machine parameters + hand/stylus motion
    private fun computeBeadNode(sample: WeldInputSample, speedIpm: Float): BeadNode {
        val stickout = sample.stickoutMm.coerceIn(6f, 24f)

        // Estimated welding amperage scales with wire feed speed and drops with excessive stickout.
        val stickoutCurrentFactor = (1.0f - 0.018f * (stickout - 11.0f)).coerceIn(0.70f, 1.18f)
        val estimatedAmps = (settings.wireFeedIpm * 0.50f * stickoutCurrentFactor).coerceIn(45f, 250f)

        // Effective travel speed clamped to prevent division spikes on dwell.
        val effectiveSpeed = speedIpm.coerceIn(2.0f, 38.0f)

        // Standard welding heat input formula: HI (kJ/in) = (V * I * 60) / (1000 * travelSpeedIPM)
        val heatInputKjPerIn = (settings.voltage * estimatedAmps * 60f) / (1000f * effectiveSpeed)

        // Voltage-to-wire-feed synergetic balance.
        val synergeticV = DoorChart.synergeticVoltageForWfs(settings.wireFeedIpm)
        val voltageMismatch = settings.voltage - synergeticV

        // Travel angle (ideal push 5..18 deg) & work angle deviation.
        val workAngleError = abs(sample.workAngleDeg - jointType.idealWorkAngleDeg)
        val travelAnglePenalty = when {
            sample.travelAngleDeg in 5f..18f -> 0f
            sample.travelAngleDeg in -15f..25f -> 0.15f
            else -> 0.45f
        }

        // Bead cross-section deposition volume scales with WFS / travelSpeed.
        val depositionRatio = (settings.wireFeedIpm / recommendation.wfsIdealIpm) /
            (effectiveSpeed / recommendation.travelSpeedIdealIpm)

        val voltageSpreadFactor = (1.0f + voltageMismatch * 0.065f).coerceIn(0.75f, 1.38f)
        val idealBaseWidthMm = when (thickness) {
            PlateThickness.SHEET_18GA -> 5.2f
            PlateThickness.PLATE_1_8 -> 7.4f
            PlateThickness.PLATE_1_4 -> 9.8f
        } * jointType.baseWidthMultiplier

        val widthMm = (idealBaseWidthMm * kotlin.math.sqrt(depositionRatio.coerceIn(0.30f, 2.8f)) * voltageSpreadFactor)
            .coerceIn(2.8f, 18.0f)

        // Cold settings or slow travel pile the bead tall; vertical-up adds gravity sag crown.
        val gravitySag = if (position == WeldPosition.VERTICAL_UP && effectiveSpeed < recommendation.travelSpeedMinIpm) {
            position.gravitySagFactor * (recommendation.travelSpeedMinIpm - effectiveSpeed) * 0.22f
        } else {
            0f
        }
        val heightMm = (
            (1.9f + 0.35f * (thickness.thicknessMm / 3.2f)) *
                depositionRatio.coerceIn(0.35f, 2.6f) / voltageSpreadFactor +
                gravitySag
            ).coerceIn(0.6f, 7.5f)

        // Penetration increases with amperage & proper stickout, drops if moving too fast or too cold.
        val targetHeatForPlate = when (thickness) {
            PlateThickness.SHEET_18GA -> 7.5f
            PlateThickness.PLATE_1_8 -> 16.0f
            PlateThickness.PLATE_1_4 -> 26.0f
        }
        val heatRatio = heatInputKjPerIn / targetHeatForPlate
        val stickoutPenFactor = (1.0f - max(0f, stickout - 13.0f) * 0.045f).coerceIn(0.45f, 1.05f)
        val anglePenFactor = (1.0f - travelAnglePenalty * 0.35f - (workAngleError / 90f) * 0.3f).coerceIn(0.55f, 1.0f)

        val penetrationMm = (thickness.thicknessMm * 0.48f * heatRatio.coerceIn(0.25f, 2.4f) * stickoutPenFactor * anglePenFactor)
            .coerceIn(0.2f, thickness.thicknessMm * 1.25f)

        // Defect physics
        val burnThrough = when (thickness) {
            PlateThickness.SHEET_18GA -> heatInputKjPerIn > 12.8f || penetrationMm > thickness.thicknessMm * 1.05f
            PlateThickness.PLATE_1_8 -> heatInputKjPerIn > 31.0f || penetrationMm > thickness.thicknessMm * 1.12f
            PlateThickness.PLATE_1_4 -> heatInputKjPerIn > 52.0f
        }

        val gasPorosity = when {
            settings.gasFlowCfh < 8f -> 0.95f
            settings.gasFlowCfh < 15f -> ((15f - settings.gasFlowCfh) / 7f) * 0.75f
            settings.gasFlowCfh > 38f -> ((settings.gasFlowCfh - 38f) / 10f) * 0.35f // Turbulent draft draws air
            else -> 0f
        }
        val stickoutPorosity = if (stickout > 16.5f) ((stickout - 16.5f) / 7.5f).coerceIn(0f, 0.7f) else 0f
        val porosityLevel = max(gasPorosity, stickoutPorosity).coerceIn(0f, 1f)

        // Undercut occurs from excessive voltage, excessive travel speed, or steep work-angle error.
        val rawUndercut =
            max(0f, voltageMismatch - 1.3f) * 0.38f +
                max(0f, effectiveSpeed - recommendation.travelSpeedMaxIpm) * 0.11f +
                max(0f, workAngleError - 14f) * 0.032f
        val undercutMm = rawUndercut.coerceIn(0f, 2.5f)

        // Cold lap / overlap occurs from cold voltage, slow piled-up travel, or vertical-up drip.
        val rawOverlap =
            max(0f, -voltageMismatch - 1.2f) * 0.42f +
                max(0f, recommendation.travelSpeedMinIpm - effectiveSpeed) * 0.18f +
                gravitySag * 0.85f
        val overlapMm = rawOverlap.coerceIn(0f, 2.8f)
        val coldLap = overlapMm > 0.95f || (heatRatio < 0.48f && heightMm > 2.4f)

        // Spatter rises when voltage and WFS disagree, stickout is long, or gas is missing.
        val spatterLevel = (
            abs(voltageMismatch) * 0.18f +
                max(0f, stickout - 14.5f) * 0.05f +
                porosityLevel * 0.45f
            ).coerceIn(0f, 1f)

        val arcStability = (
            1.0f -
                min(0.65f, abs(voltageMismatch) * 0.16f) -
                porosityLevel * 0.38f -
                max(0f, stickout - 15.5f) * 0.04f
            ).coerceIn(0.08f, 1.0f)

        ripplePhase += 0.55f + (recommendation.travelSpeedIdealIpm / effectiveSpeed).coerceIn(0.4f, 1.8f) * 0.35f

        return BeadNode(
            seamMm = sample.seamProgressMm.coerceIn(0f, seamLengthMm),
            lateralMm = sample.lateralOffsetMm.coerceIn(-20f, 20f),
            widthMm = widthMm,
            heightMm = heightMm,
            penetrationMm = penetrationMm,
            travelSpeedIpm = effectiveSpeed,
            heatInputKjPerIn = heatInputKjPerIn,
            undercutMm = undercutMm,
            overlapMm = overlapMm,
            porosityLevel = porosityLevel,
            spatterLevel = spatterLevel,
            burnThrough = burnThrough,
            coldLap = coldLap,
            ripplePhase = ripplePhase,
            arcStability = arcStability
        )
    }

    private fun buildTelemetry(sample: WeldInputSample, speedIpm: Float, active: Boolean): LiveArcTelemetry {
        val synergeticV = DoorChart.synergeticVoltageForWfs(settings.wireFeedIpm)
        val voltageMismatch = settings.voltage - synergeticV
        val gasStarved = settings.gasFlowCfh < 15f
        val latest = _nodes.lastOrNull()

        val hint = when {
            !active -> "Drag along the seam to weld."
            gasStarved -> "Low gas! Check regulator."
            latest?.burnThrough == true -> "Too hot — speed up!"
            speedIpm > 1f && speedIpm < recommendation.travelSpeedMinIpm * 0.88f -> "Too slow — speed up."
            speedIpm > recommendation.travelSpeedMaxIpm * 1.12f -> "Too fast — slow down."
            abs(sample.lateralOffsetMm) > 3.2f && weave == WeaveTechnique.STRINGER -> "Off seam — center back."
            sample.stickoutMm > 15.5f -> "Stickout long — move closer."
            abs(voltageMismatch) > 2.0f ->
                if (voltageMismatch < 0) "Too cold — raise Volts." else "Too hot — lower Volts."
            else -> "Steady arc — keep pace."
        }

        val elapsedSec = arcStartMs?.let { ((sample.timestampMs - it).coerceAtLeast(0L)) / 1000f } ?: 0f

        return LiveArcTelemetry(
            isArcActive = active,
            isStylusActive = sample.isStylus,
            travelSpeedIpm = speedIpm,
            targetSpeedMinIpm = recommendation.travelSpeedMinIpm,
            targetSpeedMaxIpm = recommendation.travelSpeedMaxIpm,
            aimOffsetMm = sample.lateralOffsetMm,
            stickoutMm = sample.stickoutMm,
            travelAngleDeg = sample.travelAngleDeg,
            workAngleDeg = sample.workAngleDeg,
            heatInputKjPerIn = latest?.heatInputKjPerIn ?: 0f,
            arcStability = latest?.arcStability ?: 1f,
            voltageMismatch = voltageMismatch,
            gasStarved = gasStarved,
            elapsedSec = elapsedSec,
            targetDurationSec = targetDurationSec,
            coachingHint = hint
        )
    }
}
