package com.denberg28.weld.sim

import com.denberg28.weld.model.BeadNode
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.LiveArcTelemetry
import com.denberg28.weld.model.MachineSettings
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldInputSample
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.model.WeldProcess
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// Simulation — Real-time SMAW (Stick) & Gasless MIG puddle & bead physics engine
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

        // Measure true dwell from anchor (prevents 60–120 Hz sub-mm touch event inflation).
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
                process = settings.process,
                targetSpeedMinIpm = recommendation.travelSpeedMinIpm,
                targetSpeedMaxIpm = recommendation.travelSpeedMaxIpm,
                targetDurationSec = targetDurationSec
            )
        }
    }

    // Physics — Compute single bead slice for either Gasless MIG or SMAW Stick
    private fun computeBeadNode(sample: WeldInputSample, speedIpm: Float): BeadNode {
        val stickout = sample.stickoutMm.coerceIn(6f, 24f)
        val effectiveSpeed = speedIpm.coerceIn(2.0f, 38.0f)

        val arcVolts: Float
        val estimatedAmps: Float
        val mismatch: Float
        val depositionRatio: Float

        if (settings.process == WeldProcess.SMAW) {
            // SMAW Constant-Current (CC) physics: amperage set directly; arc voltage rises with arc length.
            estimatedAmps = settings.amperage.coerceIn(45f, 190f)
            arcVolts = (20.5f + (stickout - 10.5f) * 0.45f).coerceIn(17.5f, 29.0f)
            val ampDelta = estimatedAmps - recommendation.smawAmpsIdeal
            mismatch = (ampDelta / 12.0f).coerceIn(-4.5f, 4.5f)
            depositionRatio = (estimatedAmps / recommendation.smawAmpsIdeal) /
                (effectiveSpeed / recommendation.travelSpeedIdealIpm)
        } else {
            // Gasless MIG Constant-Voltage (CV) physics: current scales with wire feed speed & stickout.
            val stickoutCurrentFactor = (1.0f - 0.018f * (stickout - 11.0f)).coerceIn(0.70f, 1.18f)
            estimatedAmps = (settings.wireFeedIpm * 0.50f * stickoutCurrentFactor).coerceIn(45f, 250f)
            arcVolts = settings.voltage
            val synergeticV = DoorChart.synergeticVoltageForWfs(settings.wireFeedIpm)
            mismatch = settings.voltage - synergeticV
            depositionRatio = (settings.wireFeedIpm / recommendation.wfsIdealIpm) /
                (effectiveSpeed / recommendation.travelSpeedIdealIpm)
        }

        // Standard welding heat input formula: HI (kJ/in) = (V * I * 60) / (1000 * travelSpeedIPM)
        val heatInputKjPerIn = (arcVolts * estimatedAmps * 60f) / (1000f * effectiveSpeed)

        val workAngleError = abs(sample.workAngleDeg - jointType.idealWorkAngleDeg)
        val travelAnglePenalty = when {
            sample.travelAngleDeg in -18f..20f -> 0f
            sample.travelAngleDeg in -28f..28f -> 0.15f
            else -> 0.45f
        }

        val spreadFactor = (1.0f + mismatch * 0.065f).coerceIn(0.75f, 1.38f)
        val idealBaseWidthMm = when (thickness) {
            PlateThickness.SHEET_18GA -> 5.2f
            PlateThickness.PLATE_1_8 -> 7.4f
            PlateThickness.PLATE_1_4 -> 9.8f
        } * jointType.baseWidthMultiplier

        val widthMm = (idealBaseWidthMm * kotlin.math.sqrt(depositionRatio.coerceIn(0.30f, 2.8f)) * spreadFactor)
            .coerceIn(2.8f, 18.0f)

        val gravitySag = if (position == WeldPosition.VERTICAL_UP && effectiveSpeed < recommendation.travelSpeedMinIpm) {
            position.gravitySagFactor * (recommendation.travelSpeedMinIpm - effectiveSpeed) * 0.22f
        } else {
            0f
        }
        val heightMm = (
            (1.9f + 0.35f * (thickness.thicknessMm / 3.2f)) *
                depositionRatio.coerceIn(0.35f, 2.6f) / spreadFactor +
                gravitySag
            ).coerceIn(0.6f, 7.5f)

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

        val burnThrough = when (thickness) {
            PlateThickness.SHEET_18GA -> heatInputKjPerIn > 12.8f || penetrationMm > thickness.thicknessMm * 1.05f
            PlateThickness.PLATE_1_8 -> heatInputKjPerIn > 31.0f || penetrationMm > thickness.thicknessMm * 1.12f
            PlateThickness.PLATE_1_4 -> heatInputKjPerIn > 52.0f
        }

        // No gas cylinder: porosity forms when arc length / stickout is held too long (flux-shield breakdown).
        val porosityThresholdMm = if (settings.process == WeldProcess.SMAW) 14.5f else 16.0f
        val porosityLevel = if (stickout > porosityThresholdMm) {
            ((stickout - porosityThresholdMm) / 5.5f).coerceIn(0f, 1.0f)
        } else {
            0f
        }

        val rawUndercut =
            max(0f, mismatch - 1.3f) * 0.38f +
                max(0f, effectiveSpeed - recommendation.travelSpeedMaxIpm) * 0.11f +
                max(0f, workAngleError - 14f) * 0.032f
        val undercutMm = rawUndercut.coerceIn(0f, 2.5f)

        val rawOverlap =
            max(0f, -mismatch - 1.2f) * 0.42f +
                max(0f, recommendation.travelSpeedMinIpm - effectiveSpeed) * 0.18f +
                gravitySag * 0.85f
        val overlapMm = rawOverlap.coerceIn(0f, 2.8f)
        val coldLap = overlapMm > 0.95f || (heatRatio < 0.48f && heightMm > 2.4f)

        val spatterLevel = (
            abs(mismatch) * 0.18f +
                max(0f, stickout - 14.0f) * 0.06f +
                porosityLevel * 0.45f
            ).coerceIn(0f, 1f)

        val arcStability = (
            1.0f -
                min(0.65f, abs(mismatch) * 0.16f) -
                porosityLevel * 0.38f -
                max(0f, stickout - 15.0f) * 0.04f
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
        val mismatch = if (settings.process == WeldProcess.SMAW) {
            ((settings.amperage - recommendation.smawAmpsIdeal) / 12.0f).coerceIn(-4.5f, 4.5f)
        } else {
            settings.voltage - DoorChart.synergeticVoltageForWfs(settings.wireFeedIpm)
        }
        val arcTooLong = sample.stickoutMm > (if (settings.process == WeldProcess.SMAW) 14.5f else 16.0f)
        val latest = _nodes.lastOrNull()

        val hint = when {
            !active -> "Follow the moving tile along the seam."
            arcTooLong -> "Arc too long — tighten closer."
            latest?.burnThrough == true -> "Too hot — speed up!"
            speedIpm > 1f && speedIpm < recommendation.travelSpeedMinIpm * 0.88f -> "Too slow — speed up."
            speedIpm > recommendation.travelSpeedMaxIpm * 1.12f -> "Too fast — slow down."
            abs(sample.lateralOffsetMm) > 3.2f && weave == WeaveTechnique.STRINGER -> "Off seam — center back."
            abs(mismatch) > 2.0f ->
                if (settings.process == WeldProcess.SMAW) {
                    if (mismatch < 0) "Too cold — raise Amps." else "Too hot — lower Amps."
                } else {
                    if (mismatch < 0) "Too cold — raise Volts." else "Too hot — lower Volts."
                }
            else -> "Steady arc — keep pace."
        }

        val elapsedSec = arcStartMs?.let { ((sample.timestampMs - it).coerceAtLeast(0L)) / 1000f } ?: 0f

        return LiveArcTelemetry(
            isArcActive = active,
            isStylusActive = sample.isStylus,
            process = settings.process,
            travelSpeedIpm = speedIpm,
            targetSpeedMinIpm = recommendation.travelSpeedMinIpm,
            targetSpeedMaxIpm = recommendation.travelSpeedMaxIpm,
            aimOffsetMm = sample.lateralOffsetMm,
            stickoutMm = sample.stickoutMm,
            travelAngleDeg = sample.travelAngleDeg,
            workAngleDeg = sample.workAngleDeg,
            heatInputKjPerIn = latest?.heatInputKjPerIn ?: 0f,
            arcStability = latest?.arcStability ?: 1f,
            voltageMismatch = mismatch,
            arcTooLong = arcTooLong,
            elapsedSec = elapsedSec,
            targetDurationSec = targetDurationSec,
            coachingHint = hint
        )
    }
}
