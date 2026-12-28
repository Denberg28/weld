package com.denberg28.weld.sim

import com.denberg28.weld.model.BeadNode
import com.denberg28.weld.model.CrossSectionSlice
import com.denberg28.weld.model.DefectSeverity
import com.denberg28.weld.model.DefectType
import com.denberg28.weld.model.InspectionStandard
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.MachineSettings
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldDefect
import com.denberg28.weld.model.WeldInspectionReport
import com.denberg28.weld.model.WeldPosition
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Inspection — Post-weld grading, defect detection, and interactive cross-section slicing
// Edit standard tolerances in WeldingModels.kt (InspectionStandard) and reward weights below.
object WeldInspector {

    fun inspect(
        nodes: List<BeadNode>,
        jointType: JointType,
        thickness: PlateThickness,
        position: WeldPosition,
        weave: WeaveTechnique,
        standard: InspectionStandard,
        settings: MachineSettings,
        seamLengthMm: Float,
        hasCraterFill: Boolean,
        baseCoinReward: Int = 50
    ): WeldInspectionReport {
        val rec = DoorChart.recommend(thickness, jointType, position)

        if (nodes.size < 4) {
            return WeldInspectionReport(
                score = 0,
                letterGrade = "F",
                stars = 0,
                passed = false,
                standard = standard,
                coverageRatio = 0f,
                avgTravelSpeedIpm = 0f,
                targetSpeedMinIpm = rec.travelSpeedMinIpm,
                targetSpeedMaxIpm = rec.travelSpeedMaxIpm,
                avgAimErrorMm = 0f,
                avgPenetrationMm = 0f,
                avgHeatInputKjPerIn = 0f,
                speedScore = 0,
                aimScore = 0,
                fusionScore = 0,
                profileScore = 0,
                defects = listOf(
                    WeldDefect(
                        type = DefectType.INCOMPLETE_FUSION,
                        severity = DefectSeverity.CRITICAL,
                        locationMm = 0f,
                        detail = "Weld run was too short to inspect. Drag across the full seam."
                    )
                ),
                primaryCoachingTip = "Drag steadily from the start mark all the way to the finish tack.",
                coinsEarned = 0,
                xpEarned = 5
            )
        }

        val minSeam = nodes.minOf { it.seamMm }
        val maxSeam = nodes.maxOf { it.seamMm }
        val coverageRatio = ((maxSeam - minSeam) / seamLengthMm).coerceIn(0f, 1f)

        val avgSpeed = nodes.map { it.travelSpeedIpm }.average().toFloat()
        val avgAimErr = nodes.map { abs(it.lateralMm) }.average().toFloat()
        val avgPen = nodes.map { it.penetrationMm }.average().toFloat()
        val avgHeat = nodes.map { it.heatInputKjPerIn }.average().toFloat()

        // Speed score: rewards staying within the Door Chart speed band AND consistent speed.
        val bandHalfWidth = ((rec.travelSpeedMaxIpm - rec.travelSpeedMinIpm) * 0.5f) * standard.speedToleranceScale
        val inBandFraction = nodes.count {
            abs(it.travelSpeedIpm - rec.travelSpeedIdealIpm) <= bandHalfWidth
        }.toFloat() / nodes.size.toFloat()

        val speedStdDev = standardDeviation(nodes.map { it.travelSpeedIpm })
        val speedConsistencyPenalty = max(0f, speedStdDev - 2.2f) * 8f
        val speedScore = (inBandFraction * 100f - speedConsistencyPenalty).roundToInt().coerceIn(0, 100)

        // Aim & weave score: Stringer checks centerline tightness; C-Weave checks balanced oscillation.
        val aimScore = if (weave == WeaveTechnique.C_WEAVE) {
            val meanOffset = abs(nodes.map { it.lateralMm }.average().toFloat())
            val maxLat = nodes.maxOf { abs(it.lateralMm) }
            val weaveBalance = (100f - meanOffset * 16f - max(0f, abs(maxLat - weave.targetAmplitudeMm) - 2.2f) * 10f)
            weaveBalance.roundToInt().coerceIn(0, 100)
        } else {
            val aimTol = standard.aimToleranceMm + if (weave == WeaveTechnique.WHIP_PAUSE) 0.9f else 0f
            val onTargetFraction = nodes.count { abs(it.lateralMm) <= aimTol }.toFloat() / nodes.size.toFloat()
            val excessErrPenalty = max(0f, avgAimErr - aimTol) * 18f
            (onTargetFraction * 100f - excessErrPenalty).roundToInt().coerceIn(0, 100)
        }

        // Fusion & metallurgy score: checks penetration, porosity, burn-through, and cold lap.
        val idealMinPen = thickness.thicknessMm * 0.25f
        val adequatePenFraction = nodes.count { it.penetrationMm >= idealMinPen && !it.coldLap }.toFloat() / nodes.size
        val avgPorosity = nodes.map { it.porosityLevel }.average().toFloat()
        val burnCount = nodes.count { it.burnThrough }
        val fusionScore = (
            adequatePenFraction * 100f -
                avgPorosity * 75f -
                (burnCount.toFloat() / nodes.size) * 110f
            ).roundToInt().coerceIn(0, 100)

        // Visual profile score: checks undercut, overlap, spatter, width uniformity, and crater fill.
        val maxUndercut = nodes.maxOf { it.undercutMm }
        val maxOverlap = nodes.maxOf { it.overlapMm }
        val avgSpatter = nodes.map { it.spatterLevel }.average().toFloat()
        val widthStdDev = standardDeviation(nodes.map { it.widthMm })
        val profileScore = (
            100f -
                max(0f, maxUndercut - standard.maxUndercutMm * 0.45f) * 32f -
                max(0f, maxOverlap - standard.maxOverlapMm * 0.45f) * 28f -
                max(0f, avgSpatter - 0.22f) * 45f -
                max(0f, widthStdDev - 0.85f) * 14f -
                (if (!hasCraterFill && standard != InspectionStandard.SHOP_RULES) 8f else 0f)
            ).roundToInt().coerceIn(0, 100)

        // Collect concrete shop defects with locations along the seam.
        val defects = mutableListOf<WeldDefect>()

        if (burnCount > 0) {
            val firstBurn = nodes.first { it.burnThrough }
            defects.add(
                WeldDefect(
                    type = DefectType.BURN_THROUGH,
                    severity = DefectSeverity.CRITICAL,
                    locationMm = firstBurn.seamMm,
                    detail = "Excessive heat melted through ${thickness.shortCode} base metal ($burnCount spots)."
                )
            )
        }

        val worstPorosityNode = nodes.maxBy { it.porosityLevel }
        if (avgPorosity > standard.maxPorosityRatio || worstPorosityNode.porosityLevel > 0.35f) {
            defects.add(
                WeldDefect(
                    type = DefectType.POROSITY,
                    severity = if (avgPorosity > 0.25f) DefectSeverity.CRITICAL else DefectSeverity.MAJOR,
                    locationMm = worstPorosityNode.seamMm,
                    detail = "Gas porosity detected (Gas ${settings.gasFlowCfh.roundToInt()} CFH; keep 20–30 CFH & short stickout)."
                )
            )
        }

        val worstUndercutNode = nodes.maxBy { it.undercutMm }
        if (worstUndercutNode.undercutMm > standard.maxUndercutMm) {
            defects.add(
                WeldDefect(
                    type = DefectType.UNDERCUT,
                    severity = if (worstUndercutNode.undercutMm > standard.maxUndercutMm * 1.5f) DefectSeverity.MAJOR else DefectSeverity.MINOR,
                    locationMm = worstUndercutNode.seamMm,
                    detail = "Toe undercut of ${"%.1f".format(worstUndercutNode.undercutMm)} mm exceeds ${standard.shortLabel} limit."
                )
            )
        }

        val worstOverlapNode = nodes.maxBy { it.overlapMm }
        if (worstOverlapNode.overlapMm > standard.maxOverlapMm) {
            defects.add(
                WeldDefect(
                    type = DefectType.OVERLAP,
                    severity = if (worstOverlapNode.overlapMm > standard.maxOverlapMm * 1.5f) DefectSeverity.MAJOR else DefectSeverity.MINOR,
                    locationMm = worstOverlapNode.seamMm,
                    detail = "Cold lap / overlap of ${"%.1f".format(worstOverlapNode.overlapMm)} mm along toe."
                )
            )
        }

        if (avgAimErr > standard.aimToleranceMm * 1.15f && weave != WeaveTechnique.C_WEAVE) {
            val worstAim = nodes.maxBy { abs(it.lateralMm) }
            defects.add(
                WeldDefect(
                    type = DefectType.INCOMPLETE_FUSION,
                    severity = DefectSeverity.MAJOR,
                    locationMm = worstAim.seamMm,
                    detail = "Bead drifted ${"%.1f".format(abs(worstAim.lateralMm))} mm off joint centerline."
                )
            )
        }

        if (avgSpatter > 0.42f) {
            val worstSpatter = nodes.maxBy { it.spatterLevel }
            defects.add(
                WeldDefect(
                    type = DefectType.EXCESSIVE_SPATTER,
                    severity = DefectSeverity.MINOR,
                    locationMm = worstSpatter.seamMm,
                    detail = "Heavy spatter from mismatched voltage (${"%.1f".format(settings.voltage)}V) vs wire speed (${settings.wireFeedIpm.roundToInt()} IPM)."
                )
            )
        }

        if (speedStdDev > 4.2f) {
            defects.add(
                WeldDefect(
                    type = DefectType.INCONSISTENT_SPEED,
                    severity = DefectSeverity.MINOR,
                    locationMm = seamLengthMm * 0.5f,
                    detail = "Travel speed varied unevenly (±${"%.1f".format(speedStdDev)} IPM)."
                )
            )
        }

        if (!hasCraterFill && coverageRatio > 0.7f && standard != InspectionStandard.SHOP_RULES) {
            defects.add(
                WeldDefect(
                    type = DefectType.CRATER_DEFECT,
                    severity = DefectSeverity.MINOR,
                    locationMm = maxSeam,
                    detail = "Abrupt arc termination left an unfilled end crater."
                )
            )
        }

        // Coverage penalty if user stopped way short of the coupon finish.
        val coverageMultiplier = if (coverageRatio >= 0.78f) 1.0f else (coverageRatio / 0.78f).coerceIn(0.25f, 1f)
        val rawScore = (
            speedScore * 0.28f +
                aimScore * 0.24f +
                fusionScore * 0.26f +
                profileScore * 0.22f
            ) * coverageMultiplier

        // Critical defects cap the maximum grade to prevent passing a burned-through or swiss-cheese weld.
        val hasCritical = defects.any { it.severity == DefectSeverity.CRITICAL }
        val finalScore = if (hasCritical) {
            min(rawScore.roundToInt(), standard.minPassScore - 6).coerceIn(0, 100)
        } else {
            rawScore.roundToInt().coerceIn(0, 100)
        }

        val passed = finalScore >= standard.minPassScore && !hasCritical && coverageRatio >= 0.70f

        val stars = when {
            !passed -> 0
            finalScore >= 92 -> 3
            finalScore >= 82 -> 2
            else -> 1
        }

        val letterGrade = when {
            finalScore >= 95 -> "A+"
            finalScore >= 90 -> "A"
            finalScore >= 82 -> "B"
            finalScore >= 72 -> "C"
            finalScore >= 60 -> "D"
            else -> "F"
        }

        // Progression — Coin and XP reward calculation
        val coinsEarned = if (passed) {
            val starBonus = when (stars) {
                3 -> 1.45f
                2 -> 1.15f
                else -> 0.85f
            }
            (baseCoinReward * starBonus).roundToInt().coerceAtLeast(15)
        } else {
            // Small effort coin payout so failed attempts still teach without frustration.
            (baseCoinReward * 0.20f * coverageMultiplier).roundToInt().coerceAtLeast(5)
        }
        val xpEarned = if (passed) 35 + stars * 20 else 12

        val primaryTip = when {
            coverageRatio < 0.70f ->
                "Weld all the way across the coupon (at least 75% of the seam) before lifting."
            defects.isNotEmpty() -> {
                val topDefect = defects.sortedByDescending { it.severity.ordinal }.first()
                "${topDefect.type.title}: ${topDefect.type.shopFix}"
            }
            finalScore >= 92 ->
                "Clean, uniform bead! Try a tighter inspection standard or vertical-up position next."
            speedScore <= min(aimScore, min(fusionScore, profileScore)) ->
                if (avgSpeed < rec.travelSpeedMinIpm)
                    "Speed up slightly toward ${"%.1f".format(rec.travelSpeedIdealIpm)} IPM to keep the crown sleek."
                else
                    "Slow down slightly toward ${"%.1f".format(rec.travelSpeedIdealIpm)} IPM to improve fusion."
            aimScore <= min(fusionScore, profileScore) ->
                "Keep your eyes on the leading edge of the puddle so you track the joint centerline."
            else ->
                "Solid pass — lock in consistent travel speed and a 0.3s crater pause at the end."
        }

        return WeldInspectionReport(
            score = finalScore,
            letterGrade = letterGrade,
            stars = stars,
            passed = passed,
            standard = standard,
            coverageRatio = coverageRatio,
            avgTravelSpeedIpm = avgSpeed,
            targetSpeedMinIpm = rec.travelSpeedMinIpm,
            targetSpeedMaxIpm = rec.travelSpeedMaxIpm,
            avgAimErrorMm = avgAimErr,
            avgPenetrationMm = avgPen,
            avgHeatInputKjPerIn = avgHeat,
            speedScore = speedScore,
            aimScore = aimScore,
            fusionScore = fusionScore,
            profileScore = profileScore,
            defects = defects,
            primaryCoachingTip = primaryTip,
            coinsEarned = coinsEarned,
            xpEarned = xpEarned
        )
    }

    // Cross-section cutter — slices the bead at any mm position along the coupon
    fun sliceCrossSection(
        nodes: List<BeadNode>,
        locationMm: Float,
        thickness: PlateThickness,
        jointType: JointType
    ): CrossSectionSlice {
        val node = nodes.minByOrNull { abs(it.seamMm - locationMm) }
        if (node == null) {
            return CrossSectionSlice(
                locationMm = locationMm,
                plateThicknessMm = thickness.thicknessMm,
                jointType = jointType,
                beadWidthMm = 0f,
                crownHeightMm = 0f,
                penetrationMm = 0f,
                leftLegMm = 0f,
                rightLegMm = 0f,
                effectiveThroatMm = 0f,
                undercutMm = 0f,
                overlapMm = 0f,
                porosityLevel = 0f,
                burnThrough = false,
                lateralOffsetMm = 0f
            )
        }

        val halfW = node.widthMm * 0.5f
        val leftLeg = (halfW - node.lateralMm * 0.35f).coerceAtLeast(1.0f)
        val rightLeg = (halfW + node.lateralMm * 0.35f).coerceAtLeast(1.0f)
        val throat = (min(leftLeg, rightLeg) * 0.707f + node.penetrationMm * 0.35f).coerceAtLeast(0.8f)

        return CrossSectionSlice(
            locationMm = node.seamMm,
            plateThicknessMm = thickness.thicknessMm,
            jointType = jointType,
            beadWidthMm = node.widthMm,
            crownHeightMm = node.heightMm,
            penetrationMm = node.penetrationMm,
            leftLegMm = leftLeg,
            rightLegMm = rightLeg,
            effectiveThroatMm = throat,
            undercutMm = node.undercutMm,
            overlapMm = node.overlapMm,
            porosityLevel = node.porosityLevel,
            burnThrough = node.burnThrough,
            lateralOffsetMm = node.lateralMm
        )
    }

    private fun standardDeviation(values: List<Float>): Float {
        if (values.size < 2) return 0f
        val mean = values.average()
        val variance = values.map { (it - mean) * (it - mean) }.average()
        return sqrt(variance).toFloat()
    }
}
