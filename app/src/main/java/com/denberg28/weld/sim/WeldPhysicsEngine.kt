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
    private var smoothedSpeedIpm: Float = recommendation.travelSpeedIdealIpm
    private var ripplePhase: Float = 0f
    private var endDwellMs: Long = 0L
    private var continuousDwellMs: Long = 0L
    private var lastSeamMm: Float = -1f
    private var strokeActive: Boolean = false

    val hasCraterFill: Boolean get() = endDwellMs >= 220L

    fun reset() {
        _nodes.clear()
        lastSample = null
        smoothedSpeedIpm = recommendation.travelSpeedIdealIpm
        ripplePhase = 0f
        endDwellMs = 0L
        continuousDwellMs = 0L
        lastSeamMm = -1f
        strokeActive = false
    }

    fun startArc(sample: WeldInputSample): LiveArcTelemetry {
        strokeActive = true
        lastSample = sample
        lastSeamMm = sample.seamProgressMm
        endDwellMs = 0L
        continuousDwellMs = 0L
        return buildTelemetry(sample, speedIpm = 0f, active = true)
    }

    fun stepArc(sample: WeldInputSample): LiveArcTelemetry {
        if (!strokeActive) {
            return startArc(sample)
        }
        val prev = lastSample ?: return startArc(sample)
        val dtMs = (sample.timestampMs - prev.timestampMs).coerceAtLeast(1L)
        val dtSec = dtMs / 1000f

        val dSeam = sample.seamProgressMm - prev.seamProgressMm
        val dLat = sample.lateralOffsetMm - prev.lateralOffsetMm
        val totalDistMm = hypot(dSeam.toDouble(), dLat.toDouble()).toFloat()

        // Track stationary dwell time for crater-fill detection vs. prolonged overheat burn-through.
        val isNearFinish = sample.seamProgressMm >= seamLengthMm * 0.85f
        if (totalDistMm < 1.2f) {
            continuousDwellMs += dtMs
            if (isNearFinish) {
                endDwellMs += dtMs
            }
        } else {
            continuousDwellMs = 0L
        }

        // Convert physical drag velocity (mm/s) into inches per minute (IPM): 1 mm/s = 2.3622 IPM.
        val minStepMm = 1.6f
        if (totalDistMm >= minStepMm || (_nodes.isEmpty() && dtMs >= 80L)) {
            val instantSpeedIpm = if (dtSec > 0.001f) (totalDistMm / dtSec) * 2.3622f else smoothedSpeedIpm
            smoothedSpeedIpm = (smoothedSpeedIpm * 0.65f + instantSpeedIpm * 0.35f).coerceIn(0.5f, 45f)

            val steps = max(1, (totalDistMm / minStepMm).toInt().coerceAtMost(8))
            for (i in 1..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val interpSample = sample.copy(
                    seamProgressMm = prev.seamProgressMm + dSeam * frac,
                    lateralOffsetMm = prev.lateralOffsetMm + dLat * frac
                )
                val node = computeBeadNode(interpSample, smoothedSpeedIpm)
                _nodes.add(node)
            }
            lastSample = sample
            lastSeamMm = sample.seamProgressMm
        } else {
            // Brief end-of-seam pause (<= 600 ms) fills the crater cleanly; longer dwell piles up heat.
            val overheatDwellThresholdMs = when (thickness) {
                PlateThickness.SHEET_18GA -> 360L
                PlateThickness.PLATE_1_8 -> 650L
                PlateThickness.PLATE_1_4 -> 850L
            }
            if (continuousDwellMs >= overheatDwellThresholdMs) {
                smoothedSpeedIpm = (smoothedSpeedIpm * 0.55f).coerceIn(1.5f, 45f)
                _nodes.add(computeBeadNode(sample, smoothedSpeedIpm))
                lastSample = sample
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
            !active -> "Hold & drag along the seam to strike an arc."
            gasStarved -> "GAS LOW! Porosity forming — check regulator (20–30 CFH)."
            latest?.burnThrough == true -> "TOO HOT! Speed up to prevent burn-through."
            speedIpm > 1f && speedIpm < recommendation.travelSpeedMinIpm * 0.88f ->
                "TOO SLOW — puddle piling up, move a little faster."
            speedIpm > recommendation.travelSpeedMaxIpm * 1.12f ->
                "TOO FAST — thin bead, slow down to wet the toes."
            abs(sample.lateralOffsetMm) > 3.2f && weave == WeaveTechnique.STRINGER ->
                "DRIFTING OFF SEAM — steer back onto the root line."
            sample.stickoutMm > 15.5f ->
                "STICKOUT LONG — tighten closer (3/8\"–1/2\")."
            abs(voltageMismatch) > 2.0f ->
                if (voltageMismatch < 0) "ARC COLD / STUBBING — raise Volts or lower WFS."
                else "ARC LONG / HOT — lower Volts or raise WFS."
            else -> "CRISP ARC — steady rhythm, hold the puddle width."
        }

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
            coachingHint = hint
        )
    }
}
