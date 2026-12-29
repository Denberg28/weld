package com.denberg28.weld

import com.denberg28.weld.model.DefectSeverity
import com.denberg28.weld.model.DefectType
import com.denberg28.weld.model.InspectionStandard
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.MachineSettings
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldInputSample
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.model.WeldProcess
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.sim.WeldInspector
import com.denberg28.weld.sim.WeldPhysicsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeldInspectorTest {

    private fun simulateBead(
        thickness: PlateThickness = PlateThickness.PLATE_1_8,
        joint: JointType = JointType.BEAD_ON_PLATE,
        settings: MachineSettings = MachineSettings(process = WeldProcess.MIG, voltage = 18.5f, wireFeedIpm = 245f),
        speedIpm: Float = 11.0f,
        lateralMm: Float = 0f,
        stickoutMm: Float = 11f,
        seamEndMm: Float = 120f
    ): WeldPhysicsEngine {
        val engine = WeldPhysicsEngine(
            jointType = joint,
            thickness = thickness,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            seamLengthMm = 120f,
            rawSettings = settings
        )
        val mmPerSec = speedIpm / 2.3622f
        val stepMm = 3.0f
        val stepMs = ((stepMm / mmPerSec) * 1000f).toLong().coerceAtLeast(10L)
        var t = 1000L
        var x = 0f
        engine.startArc(WeldInputSample(t, x, lateralMm, 12f, joint.idealWorkAngleDeg, stickoutMm))
        while (x < seamEndMm) {
            x = (x + stepMm).coerceAtMost(seamEndMm)
            t += stepMs
            engine.stepArc(WeldInputSample(t, x, lateralMm, 12f, joint.idealWorkAngleDeg, stickoutMm))
        }
        t += 300L
        engine.stepArc(WeldInputSample(t, seamEndMm, lateralMm, 12f, joint.idealWorkAngleDeg, stickoutMm))
        engine.stopArc()
        return engine
    }

    @Test
    fun cleanIdealBeadPassesStrictAwsStandardWithThreeStars() {
        val rec = DoorChart.recommend(PlateThickness.PLATE_1_8)
        val settings = MachineSettings(process = WeldProcess.MIG, voltage = rec.voltageIdeal, wireFeedIpm = rec.wfsIdealIpm)
        val engine = simulateBead(settings = settings, speedIpm = rec.travelSpeedIdealIpm)

        val report = WeldInspector.inspect(
            nodes = engine.nodes,
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.AWS_D1_1,
            settings = settings,
            seamLengthMm = 120f,
            hasCraterFill = engine.hasCraterFill
        )

        assertTrue("Expected ideal weld to pass AWS standard, score=${report.score}", report.passed)
        assertEquals(3, report.stars)
        assertTrue(report.defects.isEmpty())
        assertTrue(report.coinsEarned > 0)
    }

    @Test
    fun cleanIdealSmawStickBeadPassesAwsStandard() {
        val rec = DoorChart.recommend(PlateThickness.PLATE_1_8)
        val settings = MachineSettings(process = WeldProcess.SMAW, amperage = rec.smawAmpsIdeal)
        val engine = simulateBead(settings = settings, speedIpm = rec.travelSpeedIdealIpm)

        val report = WeldInspector.inspect(
            nodes = engine.nodes,
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.AWS_D1_1,
            settings = settings,
            seamLengthMm = 120f,
            hasCraterFill = engine.hasCraterFill
        )

        assertTrue("Expected ideal SMAW weld to pass AWS standard, score=${report.score}", report.passed)
        assertEquals(3, report.stars)
    }

    @Test
    fun longArcWeldFailsWithCriticalPorosityDefect() {
        val settings = MachineSettings(process = WeldProcess.SMAW, amperage = 100f)
        val engine = simulateBead(settings = settings, speedIpm = 11.0f, stickoutMm = 20f)

        val report = WeldInspector.inspect(
            nodes = engine.nodes,
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.SHOP_RULES,
            settings = settings,
            seamLengthMm = 120f,
            hasCraterFill = engine.hasCraterFill
        )

        assertFalse("Long-arc porous weld must fail inspection", report.passed)
        assertEquals(0, report.stars)
        assertTrue(report.defects.any { it.type == DefectType.POROSITY && it.severity == DefectSeverity.CRITICAL })
    }

    @Test
    fun tooShortBeadFailsGracefully() {
        val report = WeldInspector.inspect(
            nodes = emptyList(),
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.SHOP_RULES,
            settings = MachineSettings(),
            seamLengthMm = 120f,
            hasCraterFill = false
        )
        assertFalse(report.passed)
        assertEquals("F", report.letterGrade)
        assertEquals(0, report.stars)
    }

    @Test
    fun crossSectionSliceComputesLegsThroatAndPenetration() {
        val engine = simulateBead(joint = JointType.T_FILLET)
        val slice = WeldInspector.sliceCrossSection(
            nodes = engine.nodes,
            locationMm = 60f,
            thickness = PlateThickness.PLATE_1_8,
            jointType = JointType.T_FILLET
        )
        assertTrue(slice.beadWidthMm > 4f)
        assertTrue(slice.penetrationMm > 0.5f)
        assertTrue(slice.effectiveThroatMm > 1.0f)
        assertTrue(slice.leftLegMm > 1.0f && slice.rightLegMm > 1.0f)
    }
}
