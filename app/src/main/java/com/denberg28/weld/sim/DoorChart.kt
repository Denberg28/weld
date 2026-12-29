package com.denberg28.weld.sim

import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.StickElectrode
import com.denberg28.weld.model.UnitSystem
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldPosition
import kotlin.math.roundToInt

// Simulation — Shop Door Chart reference (Gasless MIG / Flux Wire & SMAW Stick; no gas cylinder)
// Edit these ranges to tune recommended starting machine settings and target travel speeds.
data class DoorChartRecommendation(
    val voltageMin: Float,
    val voltageIdeal: Float,
    val voltageMax: Float,
    val wfsMinIpm: Float,
    val wfsIdealIpm: Float,
    val wfsMaxIpm: Float,
    val smawAmpsMin: Float,
    val smawAmpsIdeal: Float,
    val smawAmpsMax: Float,
    val recommendedElectrode: StickElectrode,
    val travelSpeedMinIpm: Float,
    val travelSpeedIdealIpm: Float,
    val travelSpeedMaxIpm: Float,
    val stickoutMinMm: Float = 9.5f,
    val stickoutIdealMm: Float = 11.0f,
    val stickoutMaxMm: Float = 13.0f,
    val consumableNote: String
)

object DoorChart {

    fun recommend(
        thickness: PlateThickness,
        jointType: JointType = JointType.BEAD_ON_PLATE,
        position: WeldPosition = WeldPosition.FLAT
    ): DoorChartRecommendation {
        val base = when (thickness) {
            PlateThickness.SHEET_18GA -> DoorChartRecommendation(
                voltageMin = 15.0f,
                voltageIdeal = 16.0f,
                voltageMax = 17.2f,
                wfsMinIpm = 140f,
                wfsIdealIpm = 170f,
                wfsMaxIpm = 200f,
                smawAmpsMin = 55f,
                smawAmpsIdeal = 65f,
                smawAmpsMax = 78f,
                recommendedElectrode = StickElectrode.E6013_3_32,
                travelSpeedMinIpm = 12.0f,
                travelSpeedIdealIpm = 15.0f,
                travelSpeedMaxIpm = 19.0f,
                consumableNote = "MIG: 0.030\" Flux Wire • SMAW: E6013 3/32\""
            )
            PlateThickness.PLATE_1_8 -> DoorChartRecommendation(
                voltageMin = 17.5f,
                voltageIdeal = 18.5f,
                voltageMax = 19.8f,
                wfsMinIpm = 215f,
                wfsIdealIpm = 245f,
                wfsMaxIpm = 280f,
                smawAmpsMin = 85f,
                smawAmpsIdeal = 100f,
                smawAmpsMax = 118f,
                recommendedElectrode = StickElectrode.E7018_1_8,
                travelSpeedMinIpm = 8.5f,
                travelSpeedIdealIpm = 11.0f,
                travelSpeedMaxIpm = 14.0f,
                consumableNote = "MIG: 0.030\" Flux Wire • SMAW: E7018 1/8\""
            )
            PlateThickness.PLATE_1_4 -> DoorChartRecommendation(
                voltageMin = 19.8f,
                voltageIdeal = 21.0f,
                voltageMax = 22.4f,
                wfsMinIpm = 290f,
                wfsIdealIpm = 330f,
                wfsMaxIpm = 370f,
                smawAmpsMin = 115f,
                smawAmpsIdeal = 130f,
                smawAmpsMax = 150f,
                recommendedElectrode = StickElectrode.E7018_1_8,
                travelSpeedMinIpm = 6.5f,
                travelSpeedIdealIpm = 8.5f,
                travelSpeedMaxIpm = 11.0f,
                consumableNote = "MIG: 0.035\" Flux Wire • SMAW: E7018 1/8\""
            )
        }

        // Vertical-up (3F/3G) runs cooler to prevent puddle sag.
        val posVoltageDelta = when (position) {
            WeldPosition.FLAT -> 0.0f
            WeldPosition.HORIZONTAL -> -0.3f
            WeldPosition.VERTICAL_UP -> -1.2f
        }
        val posScale = when (position) {
            WeldPosition.FLAT -> 1.0f
            WeldPosition.HORIZONTAL -> 0.96f
            WeldPosition.VERTICAL_UP -> 0.85f
        }
        val posSpeedScale = when (position) {
            WeldPosition.FLAT -> 1.0f
            WeldPosition.HORIZONTAL -> 0.95f
            WeldPosition.VERTICAL_UP -> 0.78f
        }

        val jointVoltageDelta = when (jointType) {
            JointType.BEAD_ON_PLATE -> 0.0f
            JointType.LAP_JOINT -> 0.0f
            JointType.T_FILLET -> 0.3f
            JointType.V_GROOVE -> 0.4f
        }
        val jointAmpDelta = when (jointType) {
            JointType.BEAD_ON_PLATE -> 0f
            JointType.LAP_JOINT -> 0f
            JointType.T_FILLET -> 5f
            JointType.V_GROOVE -> 5f
        }

        val vDelta = posVoltageDelta + jointVoltageDelta
        return base.copy(
            voltageMin = (base.voltageMin + vDelta).coerceAtLeast(13.5f),
            voltageIdeal = (base.voltageIdeal + vDelta).coerceAtLeast(14.5f),
            voltageMax = (base.voltageMax + vDelta).coerceAtMost(24.5f),
            wfsMinIpm = (base.wfsMinIpm * posScale).roundToInt().toFloat(),
            wfsIdealIpm = (base.wfsIdealIpm * posScale).roundToInt().toFloat(),
            wfsMaxIpm = (base.wfsMaxIpm * posScale).roundToInt().toFloat(),
            smawAmpsMin = (base.smawAmpsMin * posScale + jointAmpDelta).roundToInt().toFloat().coerceIn(45f, 180f),
            smawAmpsIdeal = (base.smawAmpsIdeal * posScale + jointAmpDelta).roundToInt().toFloat().coerceIn(50f, 185f),
            smawAmpsMax = (base.smawAmpsMax * posScale + jointAmpDelta).roundToInt().toFloat().coerceIn(60f, 190f),
            travelSpeedMinIpm = base.travelSpeedMinIpm * posSpeedScale,
            travelSpeedIdealIpm = base.travelSpeedIdealIpm * posSpeedScale,
            travelSpeedMaxIpm = base.travelSpeedMaxIpm * posSpeedScale
        )
    }

    // Synergetic voltage estimate matching a given wire feed speed in MIG/flux-core welding.
    fun synergeticVoltageForWfs(wfsIpm: Float): Float {
        return (12.8f + wfsIpm * 0.0238f).coerceIn(14.0f, 24.0f)
    }

    // Rhythm Pacer — Exact target weld duration (seconds) for a coupon seam at ideal travel speed.
    fun targetDurationSeconds(
        seamLengthMm: Float,
        thickness: PlateThickness,
        jointType: JointType = JointType.BEAD_ON_PLATE,
        position: WeldPosition = WeldPosition.FLAT
    ): Float {
        val rec = recommend(thickness, jointType, position)
        val inches = seamLengthMm / 25.4f
        return ((inches / rec.travelSpeedIdealIpm) * 60f).coerceIn(4f, 45f)
    }

    // Rhythm Pacer — Target lateral offset (mm) along the weld path for Piano-Tile path guide.
    fun targetLateralMmAtProgress(progress01: Float, weave: WeaveTechnique): Float {
        val p = progress01.coerceIn(0f, 1f)
        return when (weave) {
            WeaveTechnique.STRINGER -> 0f
            WeaveTechnique.WHIP_PAUSE ->
                kotlin.math.sin(p * Math.PI * 16.0).toFloat() * 0.9f
            WeaveTechnique.C_WEAVE ->
                kotlin.math.sin(p * Math.PI * 14.0).toFloat() * weave.targetAmplitudeMm
        }
    }

    // Display formatting — Imperial vs Metric toggle
    fun formatSpeed(ipm: Float, units: UnitSystem): String {
        return when (units) {
            UnitSystem.IMPERIAL -> "${"%.1f".format(ipm)} IPM"
            UnitSystem.METRIC -> "${"%.1f".format(ipm * 0.4233f)} mm/s"
        }
    }

    fun formatWfs(ipm: Float, units: UnitSystem): String {
        return when (units) {
            UnitSystem.IMPERIAL -> "${ipm.roundToInt()} IPM"
            UnitSystem.METRIC -> "${"%.1f".format(ipm * 0.0254f)} m/min"
        }
    }

    fun formatLengthMm(mm: Float, units: UnitSystem): String {
        return when (units) {
            UnitSystem.IMPERIAL -> "${"%.2f".format(mm / 25.4f)}\""
            UnitSystem.METRIC -> "${"%.1f".format(mm)} mm"
        }
    }

    fun formatHeatInput(kjPerIn: Float, units: UnitSystem): String {
        return when (units) {
            UnitSystem.IMPERIAL -> "${"%.1f".format(kjPerIn)} kJ/in"
            UnitSystem.METRIC -> "${"%.2f".format(kjPerIn / 25.4f)} kJ/mm"
        }
    }
}
