package com.denberg28.weld.sim

import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.UnitSystem
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldPosition
import kotlin.math.roundToInt

// Simulation — Shop Door Chart reference (ER70S-6, 0.030"/0.035" wire, 75/25 Ar/CO2)
// Edit these ranges to tune recommended starting machine settings and target travel speeds.
data class DoorChartRecommendation(
    val voltageMin: Float,
    val voltageIdeal: Float,
    val voltageMax: Float,
    val wfsMinIpm: Float,
    val wfsIdealIpm: Float,
    val wfsMaxIpm: Float,
    val travelSpeedMinIpm: Float,
    val travelSpeedIdealIpm: Float,
    val travelSpeedMaxIpm: Float,
    val gasMinCfh: Float = 20f,
    val gasIdealCfh: Float = 25f,
    val gasMaxCfh: Float = 30f,
    val stickoutMinMm: Float = 9.5f,
    val stickoutIdealMm: Float = 11.0f,
    val stickoutMaxMm: Float = 13.0f,
    val wireDiameterNote: String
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
                travelSpeedMinIpm = 12.0f,
                travelSpeedIdealIpm = 15.0f,
                travelSpeedMaxIpm = 19.0f,
                wireDiameterNote = "0.023\"–0.030\" ER70S-6 • 75/25 Ar/CO₂"
            )
            PlateThickness.PLATE_1_8 -> DoorChartRecommendation(
                voltageMin = 17.5f,
                voltageIdeal = 18.5f,
                voltageMax = 19.8f,
                wfsMinIpm = 215f,
                wfsIdealIpm = 245f,
                wfsMaxIpm = 280f,
                travelSpeedMinIpm = 8.5f,
                travelSpeedIdealIpm = 11.0f,
                travelSpeedMaxIpm = 14.0f,
                wireDiameterNote = "0.030\" ER70S-6 • 75/25 Ar/CO₂"
            )
            PlateThickness.PLATE_1_4 -> DoorChartRecommendation(
                voltageMin = 19.8f,
                voltageIdeal = 21.0f,
                voltageMax = 22.4f,
                wfsMinIpm = 290f,
                wfsIdealIpm = 330f,
                wfsMaxIpm = 370f,
                travelSpeedMinIpm = 6.5f,
                travelSpeedIdealIpm = 8.5f,
                travelSpeedMaxIpm = 11.0f,
                wireDiameterNote = "0.035\" ER70S-6 • 75/25 Ar/CO₂"
            )
        }

        // Vertical-up (3F/3G) runs slightly cooler to keep the molten puddle from sagging.
        val posVoltageDelta = when (position) {
            WeldPosition.FLAT -> 0.0f
            WeldPosition.HORIZONTAL -> -0.3f
            WeldPosition.VERTICAL_UP -> -1.2f
        }
        val posWfsScale = when (position) {
            WeldPosition.FLAT -> 1.0f
            WeldPosition.HORIZONTAL -> 0.96f
            WeldPosition.VERTICAL_UP -> 0.84f
        }
        val posSpeedScale = when (position) {
            WeldPosition.FLAT -> 1.0f
            WeldPosition.HORIZONTAL -> 0.95f
            WeldPosition.VERTICAL_UP -> 0.78f
        }

        // T-fillets and V-grooves absorb slightly more heat into the joint walls.
        val jointVoltageDelta = when (jointType) {
            JointType.BEAD_ON_PLATE -> 0.0f
            JointType.LAP_JOINT -> 0.0f
            JointType.T_FILLET -> 0.3f
            JointType.V_GROOVE -> 0.4f
        }

        val vDelta = posVoltageDelta + jointVoltageDelta
        return base.copy(
            voltageMin = (base.voltageMin + vDelta).coerceAtLeast(13.5f),
            voltageIdeal = (base.voltageIdeal + vDelta).coerceAtLeast(14.5f),
            voltageMax = (base.voltageMax + vDelta).coerceAtMost(24.5f),
            wfsMinIpm = (base.wfsMinIpm * posWfsScale).roundToInt().toFloat(),
            wfsIdealIpm = (base.wfsIdealIpm * posWfsScale).roundToInt().toFloat(),
            wfsMaxIpm = (base.wfsMaxIpm * posWfsScale).roundToInt().toFloat(),
            travelSpeedMinIpm = base.travelSpeedMinIpm * posSpeedScale,
            travelSpeedIdealIpm = base.travelSpeedIdealIpm * posSpeedScale,
            travelSpeedMaxIpm = base.travelSpeedMaxIpm * posSpeedScale
        )
    }

    // Synergetic voltage estimate matching a given wire feed speed in short-circuit GMAW.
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
            com.denberg28.weld.model.WeaveTechnique.STRINGER -> 0f
            com.denberg28.weld.model.WeaveTechnique.WHIP_PAUSE ->
                kotlin.math.sin(p * Math.PI * 16.0).toFloat() * 0.9f
            com.denberg28.weld.model.WeaveTechnique.C_WEAVE ->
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

    fun formatGas(cfh: Float, units: UnitSystem): String {
        return when (units) {
            UnitSystem.IMPERIAL -> "${cfh.roundToInt()} CFH"
            UnitSystem.METRIC -> "${"%.1f".format(cfh * 0.4719f)} L/min"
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
