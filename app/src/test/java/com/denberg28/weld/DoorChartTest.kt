package com.denberg28.weld

import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.UnitSystem
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.sim.DoorChart
import org.junit.Assert.assertTrue
import org.junit.Test

class DoorChartTest {

    @Test
    fun thickerPlateRequiresHigherVoltageAndWireFeed() {
        val sheet = DoorChart.recommend(PlateThickness.SHEET_18GA)
        val eighth = DoorChart.recommend(PlateThickness.PLATE_1_8)
        val quarter = DoorChart.recommend(PlateThickness.PLATE_1_4)

        assertTrue(sheet.voltageIdeal < eighth.voltageIdeal)
        assertTrue(eighth.voltageIdeal < quarter.voltageIdeal)
        assertTrue(sheet.wfsIdealIpm < eighth.wfsIdealIpm)
        assertTrue(eighth.wfsIdealIpm < quarter.wfsIdealIpm)
        // Thin sheet requires faster travel speed than thick plate to prevent burn-through
        assertTrue(sheet.travelSpeedIdealIpm > quarter.travelSpeedIdealIpm)
    }

    @Test
    fun verticalUpRunsCoolerThanFlat() {
        val flat = DoorChart.recommend(PlateThickness.PLATE_1_8, JointType.T_FILLET, WeldPosition.FLAT)
        val vert = DoorChart.recommend(PlateThickness.PLATE_1_8, JointType.T_FILLET, WeldPosition.VERTICAL_UP)

        assertTrue(vert.voltageIdeal < flat.voltageIdeal)
        assertTrue(vert.wfsIdealIpm < flat.wfsIdealIpm)
    }

    @Test
    fun unitFormattersReflectSelectedSystem() {
        assertTrue(DoorChart.formatSpeed(10f, UnitSystem.IMPERIAL).contains("IPM"))
        assertTrue(DoorChart.formatSpeed(10f, UnitSystem.METRIC).contains("mm/s"))
        assertTrue(DoorChart.formatGas(25f, UnitSystem.IMPERIAL).contains("CFH"))
        assertTrue(DoorChart.formatGas(25f, UnitSystem.METRIC).contains("L/min"))
    }
}
