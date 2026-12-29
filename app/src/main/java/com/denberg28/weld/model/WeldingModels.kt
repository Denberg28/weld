package com.denberg28.weld.model

import kotlinx.serialization.Serializable

// Domain — Units and standards
// Edit display conversions here when adding new measurement units or code standards.
@Serializable
enum class UnitSystem(val label: String) {
    IMPERIAL("Imperial (in, IPM)"),
    METRIC("Metric (mm, m/min)")
}

@Serializable
enum class WeldProcess(val shortLabel: String, val title: String) {
    MIG("MIG", "MIG (Flux Wire)"),
    SMAW("SMAW", "SMAW (Stick)")
}

@Serializable
enum class StickElectrode(
    val code: String,
    val diameter: String,
    val ampsMin: Float,
    val ampsMax: Float
) {
    E6011_3_32("E6011", "3/32\"", 50f, 85f),
    E6013_3_32("E6013", "3/32\"", 60f, 95f),
    E7018_1_8("E7018", "1/8\"", 95f, 150f)
}

@Serializable
enum class InspectionStandard(
    val title: String,
    val shortLabel: String,
    val description: String,
    val speedToleranceScale: Float,
    val aimToleranceMm: Float,
    val maxUndercutMm: Float,
    val maxOverlapMm: Float,
    val maxPorosityRatio: Float,
    val minPassScore: Int
) {
    SHOP_RULES(
        title = "Shop Rules",
        shortLabel = "Shop",
        description = "Forgiving shop tolerances.",
        speedToleranceScale = 1.35f,
        aimToleranceMm = 2.6f,
        maxUndercutMm = 1.4f,
        maxOverlapMm = 1.6f,
        maxPorosityRatio = 0.16f,
        minPassScore = 65
    ),
    ISO_5817_C(
        title = "ISO-C Style",
        shortLabel = "ISO-C",
        description = "Intermediate fabrication limits.",
        speedToleranceScale = 1.05f,
        aimToleranceMm = 1.9f,
        maxUndercutMm = 1.0f,
        maxOverlapMm = 1.1f,
        maxPorosityRatio = 0.08f,
        minPassScore = 74
    ),
    AWS_D1_1(
        title = "AWS Style",
        shortLabel = "AWS",
        description = "Strict visual limits (practice only).",
        speedToleranceScale = 0.85f,
        aimToleranceMm = 1.35f,
        maxUndercutMm = 0.65f,
        maxOverlapMm = 0.70f,
        maxPorosityRatio = 0.04f,
        minPassScore = 82
    )
}

// Domain — Plate thickness, joint geometry, and welding positions
// Authoritative physical dimensions in millimeters (mm) for all physics calculations.
@Serializable
enum class PlateThickness(
    val labelImperial: String,
    val labelMetric: String,
    val thicknessMm: Float,
    val shortCode: String
) {
    SHEET_18GA("18 ga", "1.2 mm", 1.2f, "18ga"),
    PLATE_1_8("1/8\"", "3.2 mm", 3.2f, "1/8\""),
    PLATE_1_4("1/4\"", "6.4 mm", 6.4f, "1/4\"")
}

@Serializable
enum class JointType(
    val title: String,
    val shortTitle: String,
    val idealWorkAngleDeg: Float,
    val baseWidthMultiplier: Float,
    val description: String
) {
    BEAD_ON_PLATE(
        title = "Bead on Plate",
        shortTitle = "Plate",
        idealWorkAngleDeg = 90f,
        baseWidthMultiplier = 1.0f,
        description = "Flat plate practice for steady speed and aim."
    ),
    LAP_JOINT(
        title = "Lap Joint",
        shortTitle = "Lap",
        idealWorkAngleDeg = 60f,
        baseWidthMultiplier = 1.05f,
        description = "Overlapping plates; avoid edge melt-back."
    ),
    T_FILLET(
        title = "T-Fillet",
        shortTitle = "T-Fillet",
        idealWorkAngleDeg = 45f,
        baseWidthMultiplier = 1.12f,
        description = "90° fillet; hold 45° for equal legs."
    ),
    V_GROOVE(
        title = "V-Groove",
        shortTitle = "V-Groove",
        idealWorkAngleDeg = 90f,
        baseWidthMultiplier = 1.28f,
        description = "Beveled butt joint; fuse both side walls."
    )
}

@Serializable
enum class WeldPosition(
    val code: String,
    val title: String,
    val gravitySagFactor: Float,
    val travelDirectionHint: String
) {
    FLAT("1F/1G", "Flat", 0.0f, "Left → Right"),
    HORIZONTAL("2F", "Horizontal", 0.35f, "Left → Right"),
    VERTICAL_UP("3F/3G", "Vertical Up", 0.85f, "Bottom → Top")
}

@Serializable
enum class WeaveTechnique(
    val title: String,
    val targetAmplitudeMm: Float,
    val description: String
) {
    STRINGER("Stringer", 0.0f, "Steady straight line."),
    WHIP_PAUSE("Whip & Pause", 1.8f, "Step forward, pause, repeat."),
    C_WEAVE("C-Weave", 3.2f, "Small crescent loops.")
}

// Domain — Welder machine configuration (SMAW Stick and Gasless MIG only; no gas cylinder)
@Serializable
data class MachineSettings(
    val process: WeldProcess = WeldProcess.MIG,
    val voltage: Float = 18.5f,          // MIG Volts (13.0 .. 25.0 V)
    val wireFeedIpm: Float = 240f,       // MIG Wire feed speed in IPM (80 .. 420 IPM)
    val amperage: Float = 105f,          // SMAW Stick current in Amps (45 .. 190 A)
    val electrode: StickElectrode = StickElectrode.E7018_1_8,
    val lensShade: Int = 10,             // Auto-darkening hood shade (9 .. 13)
    val targetStickoutMm: Float = 11f    // MIG CTWD / SMAW arc length control (6 .. 24 mm)
) {
    fun clamped(): MachineSettings = copy(
        voltage = voltage.coerceIn(13.0f, 25.0f),
        wireFeedIpm = wireFeedIpm.coerceIn(80f, 420f),
        amperage = amperage.coerceIn(45f, 190f),
        lensShade = lensShade.coerceIn(9, 13),
        targetStickoutMm = targetStickoutMm.coerceIn(6f, 24f)
    )
}

// Domain — Real-time input sample from finger or stylus/pen
// Coordinates are normalized to the coupon weld seam space in millimeters (mm).
@Serializable
data class WeldInputSample(
    val timestampMs: Long,
    val seamProgressMm: Float,      // Distance along seam (0 .. seamLengthMm)
    val lateralOffsetMm: Float,     // Perpendicular deviation from seam centerline (-20 .. +20 mm)
    val travelAngleDeg: Float,      // Push (+5..+20°) vs Drag (-5..-20°); 0 = perpendicular
    val workAngleDeg: Float,        // Angle to base plate (ideal 90° flat, 45° T-fillet)
    val stickoutMm: Float,          // Simulated CTWD / arc length in mm (9.5..12.7 mm sweet spot)
    val isStylus: Boolean = false,
    val stylusPressure: Float = 0.5f
)

// Domain — Simulated bead segment produced along the coupon
@Serializable
data class BeadNode(
    val seamMm: Float,
    val lateralMm: Float,
    val widthMm: Float,
    val heightMm: Float,
    val penetrationMm: Float,
    val travelSpeedIpm: Float,
    val heatInputKjPerIn: Float,
    val undercutMm: Float,
    val overlapMm: Float,
    val porosityLevel: Float,       // 0.0 (clean) .. 1.0 (severe flux-shield breakdown pinholes)
    val spatterLevel: Float,        // 0.0 .. 1.0
    val burnThrough: Boolean,
    val coldLap: Boolean,
    val ripplePhase: Float,
    val arcStability: Float         // 0.0 (erratic/stubbing) .. 1.0 (crisp steady arc)
)

// Domain — Real-time telemetry snapshot for HUD gauges and audio synthesizer
data class LiveArcTelemetry(
    val isArcActive: Boolean = false,
    val isStylusActive: Boolean = false,
    val process: WeldProcess = WeldProcess.MIG,
    val travelSpeedIpm: Float = 0f,
    val targetSpeedMinIpm: Float = 8f,
    val targetSpeedMaxIpm: Float = 13f,
    val aimOffsetMm: Float = 0f,
    val stickoutMm: Float = 11f,
    val travelAngleDeg: Float = 12f,
    val workAngleDeg: Float = 90f,
    val heatInputKjPerIn: Float = 0f,
    val arcStability: Float = 1f,
    val voltageMismatch: Float = 0f,   // Negative = cold/stubbing, Positive = hot/long-arc
    val arcTooLong: Boolean = false,
    val elapsedSec: Float = 0f,
    val targetDurationSec: Float = 15f,
    val coachingHint: String = "Follow the moving tile along the seam."
)

// Domain — Inspection findings and cross-section geometry
@Serializable
enum class DefectType(val title: String, val shopFix: String) {
    UNDERCUT("Undercut", "Lower Volts/Amps or hold a cleaner work angle."),
    OVERLAP("Cold Lap", "Move faster or raise Volts/Amps slightly."),
    POROSITY("Porosity", "Keep arc length / stickout tight under 1/2\" (12 mm)."),
    BURN_THROUGH("Burn-Through", "Lower heat settings and travel faster."),
    INCOMPLETE_FUSION("Off-Seam", "Stay centered on the joint root."),
    EXCESSIVE_SPATTER("Spatter", "Match machine settings to the Door Chart and keep arc tight."),
    CRATER_DEFECT("End Crater", "Pause 0.3s at the finish before lifting."),
    INCONSISTENT_SPEED("Uneven Speed", "Keep a steady travel pace end to end.")
}

@Serializable
enum class DefectSeverity { MINOR, MAJOR, CRITICAL }

@Serializable
data class WeldDefect(
    val type: DefectType,
    val severity: DefectSeverity,
    val locationMm: Float,
    val detail: String
)

@Serializable
data class CrossSectionSlice(
    val locationMm: Float,
    val plateThicknessMm: Float,
    val jointType: JointType,
    val beadWidthMm: Float,
    val crownHeightMm: Float,
    val penetrationMm: Float,
    val leftLegMm: Float,
    val rightLegMm: Float,
    val effectiveThroatMm: Float,
    val undercutMm: Float,
    val overlapMm: Float,
    val porosityLevel: Float,
    val burnThrough: Boolean,
    val lateralOffsetMm: Float
)

@Serializable
data class WeldInspectionReport(
    val score: Int,                     // 0 .. 100
    val letterGrade: String,            // A+, A, B, C, D, F
    val stars: Int,                     // 0 .. 3
    val passed: Boolean,
    val standard: InspectionStandard,
    val coverageRatio: Float,           // 0 .. 1 fraction of seam welded
    val avgTravelSpeedIpm: Float,
    val targetSpeedMinIpm: Float,
    val targetSpeedMaxIpm: Float,
    val avgAimErrorMm: Float,
    val avgPenetrationMm: Float,
    val avgHeatInputKjPerIn: Float,
    val speedScore: Int,
    val aimScore: Int,
    val fusionScore: Int,
    val profileScore: Int,
    val defects: List<WeldDefect>,
    val primaryCoachingTip: String,
    val coinsEarned: Int,
    val xpEarned: Int
)

// Domain — Saved weld coupon record stored locally offline
@Serializable
data class SavedCoupon(
    val id: String,
    val timestampMs: Long,
    val levelId: String?,               // null for Free Practice
    val title: String,
    val jointType: JointType,
    val thickness: PlateThickness,
    val position: WeldPosition,
    val weave: WeaveTechnique,
    val standard: InspectionStandard,
    val settings: MachineSettings,
    val seamLengthMm: Float,
    val nodes: List<BeadNode>,
    val report: WeldInspectionReport
)

// Domain — Career level definition
data class TrainingLevel(
    val id: String,
    val number: Int,
    val tier: String,
    val title: String,
    val subtitle: String,
    val briefing: String,
    val jointType: JointType,
    val thickness: PlateThickness,
    val position: WeldPosition,
    val weave: WeaveTechnique,
    val standard: InspectionStandard,
    val seamLengthMm: Float = 120f,
    val initialSettings: MachineSettings,
    val machineLocked: Boolean = false,
    val isSetupChallenge: Boolean = false,
    val showLiveCoaching: Boolean = true,
    val baseCoinReward: Int = 50,
    val targetStarsToUnlockNext: Int = 1
)

// Domain — Workshop unlockable gear (100% earned via offline coins)
@Serializable
enum class ShopCategory(val label: String) {
    HOOD("Welding Hoods"),
    LENS("Auto-Dark Lenses"),
    TOOL("Shop Tools")
}

data class WorkshopItem(
    val id: String,
    val category: ShopCategory,
    val name: String,
    val description: String,
    val costCoins: Int,
    val previewColorHex: Long,
    val accentColorHex: Long
)

// Domain — Persistent local offline player profile
@Serializable
data class LevelProgress(
    val bestScore: Int = 0,
    val bestStars: Int = 0,
    val completions: Int = 0
)

@Serializable
data class PlayerProfile(
    val schemaVersion: Int = 1,
    val coins: Int = 75,
    val xp: Int = 0,
    val dailyStreak: Int = 0,
    val lastDailyEpochDay: Long = -1L,
    val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val safetyAcknowledged: Boolean = false,
    val equippedHoodId: String = "hood_classic",
    val equippedLensId: String = "lens_green",
    val ownedItemIds: Set<String> = setOf("hood_classic", "lens_green"),
    val levelProgress: Map<String, LevelProgress> = emptyMap(),
    val savedCoupons: List<SavedCoupon> = emptyList()
) {
    val rankTitle: String
        get() = when {
            xp >= 2500 -> "Master Structural Welder"
            xp >= 1500 -> "Certified Code Welder"
            xp >= 800 -> "Lead Shop Fabricator"
            xp >= 350 -> "Journeyman Welder"
            xp >= 120 -> "Apprentice MIG Welder"
            else -> "Shop Helper"
        }

    val totalStars: Int
        get() = levelProgress.values.sumOf { it.bestStars }
}
