package com.denberg28.weld

import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.MachineSettings
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.StickElectrode
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldInputSample
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.model.WeldProcess
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.sim.WeldPhysicsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeldPhysicsEngineTest {

    private fun runSteadyDrag(
        engine: WeldPhysicsEngine,
        speedIpm: Float,
        lateralMm: Float = 0f,
        stickoutMm: Float = 11f,
        endDwellMs: Long = 300L
    ) {
        val mmPerSec = speedIpm / 2.3622f
        val stepMm = 3.0f
        val stepMs = ((stepMm / mmPerSec) * 1000f).toLong().coerceAtLeast(10L)
        var t = 1000L
        var x = 0f

        engine.startArc(
            WeldInputSample(
                timestampMs = t,
                seamProgressMm = x,
                lateralOffsetMm = lateralMm,
                travelAngleDeg = 12f,
                workAngleDeg = engine.jointType.idealWorkAngleDeg,
                stickoutMm = stickoutMm
            )
        )

        while (x < engine.seamLengthMm) {
            x = (x + stepMm).coerceAtMost(engine.seamLengthMm)
            t += stepMs
            engine.stepArc(
                WeldInputSample(
                    timestampMs = t,
                    seamProgressMm = x,
                    lateralOffsetMm = lateralMm,
                    travelAngleDeg = 12f,
                    workAngleDeg = engine.jointType.idealWorkAngleDeg,
                    stickoutMm = stickoutMm
                )
            )
        }

        if (endDwellMs > 0L) {
            t += endDwellMs
            engine.stepArc(
                WeldInputSample(
                    timestampMs = t,
                    seamProgressMm = engine.seamLengthMm,
                    lateralOffsetMm = lateralMm,
                    travelAngleDeg = 12f,
                    workAngleDeg = engine.jointType.idealWorkAngleDeg,
                    stickoutMm = stickoutMm
                )
            )
        }
        engine.stopArc()
    }

    @Test
    fun idealSettingsAndSteadySpeedProduceCleanStableMigBead() {
        val rec = DoorChart.recommend(PlateThickness.PLATE_1_8, JointType.BEAD_ON_PLATE, WeldPosition.FLAT)
        val engine = WeldPhysicsEngine(
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            seamLengthMm = 120f,
            rawSettings = MachineSettings(
                process = WeldProcess.MIG,
                voltage = rec.voltageIdeal,
                wireFeedIpm = rec.wfsIdealIpm
            )
        )

        runSteadyDrag(engine, speedIpm = rec.travelSpeedIdealIpm)

        assertTrue("Expected bead nodes", engine.nodes.size >= 30)
        assertTrue("Expected crater fill after 300ms end dwell", engine.hasCraterFill)
        assertTrue(engine.nodes.all { !it.burnThrough })
        assertTrue(engine.nodes.all { it.porosityLevel < 0.05f })
        assertTrue(engine.nodes.map { it.arcStability }.average() > 0.80)
    }

    @Test
    fun idealSmawStickSettingsProduceCleanStableBead() {
        val rec = DoorChart.recommend(PlateThickness.PLATE_1_8, JointType.T_FILLET, WeldPosition.HORIZONTAL)
        val engine = WeldPhysicsEngine(
            jointType = JointType.T_FILLET,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.HORIZONTAL,
            weave = WeaveTechnique.STRINGER,
            seamLengthMm = 120f,
            rawSettings = MachineSettings(
                process = WeldProcess.SMAW,
                amperage = rec.smawAmpsIdeal,
                electrode = StickElectrode.E7018_1_8
            )
        )

        runSteadyDrag(engine, speedIpm = rec.travelSpeedIdealIpm)

        assertTrue("Expected SMAW bead nodes", engine.nodes.size >= 30)
        assertTrue(engine.nodes.all { !it.burnThrough })
        assertTrue(engine.nodes.all { it.porosityLevel < 0.05f })
        assertTrue(engine.nodes.map { it.arcStability }.average() > 0.85)
    }

    @Test
    fun fasterTravelProducesThinnerBeadThanSlowTravel() {
        val settings = MachineSettings(process = WeldProcess.MIG, voltage = 18.5f, wireFeedIpm = 245f)
        val slowEngine = WeldPhysicsEngine(
            JointType.BEAD_ON_PLATE, PlateThickness.PLATE_1_8, WeldPosition.FLAT,
            WeaveTechnique.STRINGER, 120f, settings
        )
        val fastEngine = WeldPhysicsEngine(
            JointType.BEAD_ON_PLATE, PlateThickness.PLATE_1_8, WeldPosition.FLAT,
            WeaveTechnique.STRINGER, 120f, settings
        )

        runSteadyDrag(slowEngine, speedIpm = 6.0f, endDwellMs = 0L)
        runSteadyDrag(fastEngine, speedIpm = 20.0f, endDwellMs = 0L)

        val slowAvgWidth = slowEngine.nodes.map { it.widthMm }.average()
        val fastAvgWidth = fastEngine.nodes.map { it.widthMm }.average()
        assertTrue("Slow bead ($slowAvgWidth) should be wider than fast bead ($fastAvgWidth)", slowAvgWidth > fastAvgWidth)
    }

    @Test
    fun longArcStickoutCausesPorosityWithoutGas() {
        val engine = WeldPhysicsEngine(
            JointType.BEAD_ON_PLATE, PlateThickness.PLATE_1_8, WeldPosition.FLAT,
            WeaveTechnique.STRINGER, 120f,
            MachineSettings(process = WeldProcess.SMAW, amperage = 100f)
        )
        runSteadyDrag(engine, speedIpm = 11.0f, stickoutMm = 20f)
        val avgPorosity = engine.nodes.map { it.porosityLevel }.average()
        assertTrue("Expected severe porosity on long 20mm SMAW arc, got $avgPorosity", avgPorosity > 0.7)
    }

    @Test
    fun excessiveHeatOnThinSheetTriggersBurnThrough() {
        val engine = WeldPhysicsEngine(
            JointType.LAP_JOINT, PlateThickness.SHEET_18GA, WeldPosition.FLAT,
            WeaveTechnique.STRINGER, 120f,
            MachineSettings(process = WeldProcess.MIG, voltage = 21.5f, wireFeedIpm = 310f)
        )
        runSteadyDrag(engine, speedIpm = 5.5f)
        assertTrue("Expected burn-through on 18ga sheet with excessive heat", engine.nodes.any { it.burnThrough })
    }

    @Test
    fun resetClearsAllDepositedNodes() {
        val engine = WeldPhysicsEngine(
            JointType.BEAD_ON_PLATE, PlateThickness.PLATE_1_8, WeldPosition.FLAT,
            WeaveTechnique.STRINGER, 120f, MachineSettings()
        )
        runSteadyDrag(engine, speedIpm = 11.0f)
        assertTrue(engine.nodes.isNotEmpty())
        engine.reset()
        assertEquals(0, engine.nodes.size)
        assertFalse(engine.hasCraterFill)
    }

    @Test
    fun highFrequency120HzTouchDragDoesNotFalseBurnThrough() {
        // Regression for real 120 Hz Android touchscreens sending sub-mm steps every ~8 ms.
        val rec = DoorChart.recommend(PlateThickness.PLATE_1_4, JointType.V_GROOVE, WeldPosition.FLAT)
        val engine = WeldPhysicsEngine(
            jointType = JointType.V_GROOVE,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.C_WEAVE,
            seamLengthMm = 120f,
            rawSettings = MachineSettings(process = WeldProcess.MIG, voltage = rec.voltageIdeal, wireFeedIpm = rec.wfsIdealIpm)
        )

        val targetSec = engine.targetDurationSec
        assertTrue("Target duration should be realistic (10..40s), was $targetSec", targetSec in 10f..40f)

        val dtMs = 8L
        val totalSteps = ((targetSec * 1000f) / dtMs).toInt()
        val mmPerStep = 120f / totalSteps
        var t = 1000L
        var x = 0f

        engine.startArc(WeldInputSample(t, x, 0f, 12f, 90f, 11f))
        for (i in 1..totalSteps) {
            t += dtMs
            x = (i * mmPerStep).coerceAtMost(120f)
            val lat = DoorChart.targetLateralMmAtProgress(x / 120f, WeaveTechnique.C_WEAVE)
            engine.stepArc(WeldInputSample(t, x, lat, 12f, 90f, 11f))
        }
        engine.stopArc()

        assertTrue("Expected full bead deposited", engine.nodes.size >= 40)
        assertFalse("120 Hz steady drag must NOT false-trigger burn-through", engine.nodes.any { it.burnThrough })
        val avgSpeed = engine.nodes.map { it.travelSpeedIpm }.average().toFloat()
        assertTrue(
            "Average speed ($avgSpeed IPM) should track ideal (${rec.travelSpeedIdealIpm} IPM)",
            kotlin.math.abs(avgSpeed - rec.travelSpeedIdealIpm) < 2.2f
        )
    }
}
