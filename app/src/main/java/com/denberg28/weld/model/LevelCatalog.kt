package com.denberg28.weld.model

// Progression — Career training curriculum (12 levels across 4 tiers)
// Edit coin rewards, initial machine settings, or coaching visibility here.
object LevelCatalog {

    val levels: List<TrainingLevel> = listOf(
        // Tier 1: Apprentice Basics
        TrainingLevel(
            id = "lvl_01_first_arc",
            number = 1,
            tier = "Tier 1 • Apprentice",
            title = "First Arc — Steady Stringer",
            subtitle = "Flat Bead on Plate • 1/8\" Steel",
            briefing = "Touch the start tack and drag steadily to the right. Watch the molten puddle and listen for a crisp 'frying bacon' crackle.",
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.SHOP_RULES,
            initialSettings = MachineSettings(voltage = 18.5f, wireFeedIpm = 245f, gasFlowCfh = 25f, lensShade = 10),
            machineLocked = true,
            showLiveCoaching = true,
            baseCoinReward = 45
        ),
        TrainingLevel(
            id = "lvl_02_speed_control",
            number = 2,
            tier = "Tier 1 • Apprentice",
            title = "Stack of Dimes — Speed Lock",
            subtitle = "Flat Bead on Plate • ISO-C Tolerance",
            briefing = "Hold your travel speed right inside the green zone (8.5–14 IPM). Pause ~0.3s at the finish to fill the crater before lifting.",
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(voltage = 18.5f, wireFeedIpm = 245f, gasFlowCfh = 25f, lensShade = 10),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 60
        ),
        TrainingLevel(
            id = "lvl_03_dial_machine",
            number = 3,
            tier = "Tier 1 • Apprentice",
            title = "Dial In The Machine",
            subtitle = "Setup Challenge • 1/8\" Plate",
            briefing = "The previous shift left the welder way too cold and stubbing! Open the Door Chart, set Volts (~18.5V) and Wire Speed (~245 IPM), then lay a clean bead.",
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.SHOP_RULES,
            initialSettings = MachineSettings(voltage = 14.5f, wireFeedIpm = 340f, gasFlowCfh = 25f, lensShade = 10),
            machineLocked = false,
            isSetupChallenge = true,
            showLiveCoaching = true,
            baseCoinReward = 75
        ),

        // Tier 2: Shop Fabricator
        TrainingLevel(
            id = "lvl_04_thin_sheet_lap",
            number = 4,
            tier = "Tier 2 • Shop Fabricator",
            title = "Thin Sheet Lap Joint",
            subtitle = "18 ga Lap Joint • Burn-Through Control",
            briefing = "18-gauge sheet melts fast! Keep your travel speed brisk (12–19 IPM) and avoid dwelling in one spot so you don't blow a hole through the plate.",
            jointType = JointType.LAP_JOINT,
            thickness = PlateThickness.SHEET_18GA,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.SHOP_RULES,
            initialSettings = MachineSettings(voltage = 16.0f, wireFeedIpm = 170f, gasFlowCfh = 22f, lensShade = 10),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 80
        ),
        TrainingLevel(
            id = "lvl_05_heavy_lap",
            number = 5,
            tier = "Tier 2 • Shop Fabricator",
            title = "Heavy Lap — Full Fusion",
            subtitle = "1/8\" Lap Joint • ISO-C Inspection",
            briefing = "Tie the top edge smoothly into the bottom plate without cold lap. Aim directly at the corner seam and keep a steady 60° work angle.",
            jointType = JointType.LAP_JOINT,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(voltage = 18.5f, wireFeedIpm = 245f, gasFlowCfh = 25f, lensShade = 10),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 90
        ),
        TrainingLevel(
            id = "lvl_06_t_fillet",
            number = 6,
            tier = "Tier 2 • Shop Fabricator",
            title = "T-Joint Fillet Fundamentals",
            subtitle = "Horizontal 2F T-Fillet • Equal Legs",
            briefing = "Classic fabrication joint. Keep your work angle near 45° so both fillet legs match and you avoid undercutting the vertical plate.",
            jointType = JointType.T_FILLET,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.HORIZONTAL,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(voltage = 18.5f, wireFeedIpm = 235f, gasFlowCfh = 25f, lensShade = 11),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 100
        ),

        // Tier 3: Structural Welder
        TrainingLevel(
            id = "lvl_07_gas_trouble",
            number = 7,
            tier = "Tier 3 • Structural",
            title = "Porosity Patrol — Gas Check",
            subtitle = "Setup Challenge • T-Fillet 1/4\" Plate",
            briefing = "The regulator was barely cracked open (6 CFH)! Fix shielding gas (20–30 CFH) and dial in 1/4\" settings before striking an arc.",
            jointType = JointType.T_FILLET,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.HORIZONTAL,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(voltage = 19.2f, wireFeedIpm = 260f, gasFlowCfh = 6f, lensShade = 11),
            machineLocked = false,
            isSetupChallenge = true,
            showLiveCoaching = true,
            baseCoinReward = 115
        ),
        TrainingLevel(
            id = "lvl_08_whip_pause",
            number = 8,
            tier = "Tier 3 • Structural",
            title = "Whip & Pause Rhythm",
            subtitle = "1/4\" Plate • Controlled Puddle Wash",
            briefing = "Use a rhythmic whip-and-pause or slight crescent motion to build a wider, uniform bead on 1/4\" steel without piling up cold metal.",
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.WHIP_PAUSE,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(voltage = 21.0f, wireFeedIpm = 330f, gasFlowCfh = 25f, lensShade = 11),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 120
        ),
        TrainingLevel(
            id = "lvl_09_v_groove",
            number = 9,
            tier = "Tier 3 • Structural",
            title = "Backed V-Groove Fill",
            subtitle = "Flat 1G V-Groove • C-Weave Tie-In",
            briefing = "Run a tight C-weave across the beveled walls so both toes wet in cleanly. Slice the cross-section afterward to verify root penetration.",
            jointType = JointType.V_GROOVE,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.C_WEAVE,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(voltage = 21.4f, wireFeedIpm = 330f, gasFlowCfh = 26f, lensShade = 11),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 135
        ),

        // Tier 4: Code & Out-of-Position Mastery
        TrainingLevel(
            id = "lvl_10_vertical_up",
            number = 10,
            tier = "Tier 4 • Code & Master",
            title = "Vertical-Up 3F Fillet",
            subtitle = "3F Uphill • Fight Gravity Sag",
            briefing = "Weld from bottom to top! Notice the cooler machine settings. Cross the middle quickly and pause briefly on the edges so gravity doesn't drip the puddle.",
            jointType = JointType.T_FILLET,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.VERTICAL_UP,
            weave = WeaveTechnique.C_WEAVE,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(voltage = 17.6f, wireFeedIpm = 205f, gasFlowCfh = 25f, lensShade = 11),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 150
        ),
        TrainingLevel(
            id = "lvl_11_aws_fillet",
            number = 11,
            tier = "Tier 4 • Code & Master",
            title = "AWS Visual Qualification",
            subtitle = "2F T-Fillet • No Live Coaching HUD",
            briefing = "Live coaching hints are turned OFF. Rely on the puddle shape, travel feel, and arc crackle to pass strict AWS D1.1-style visual inspection.",
            jointType = JointType.T_FILLET,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.HORIZONTAL,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.AWS_D1_1,
            initialSettings = MachineSettings(voltage = 21.0f, wireFeedIpm = 315f, gasFlowCfh = 25f, lensShade = 11),
            machineLocked = false,
            showLiveCoaching = false,
            baseCoinReward = 175
        ),
        TrainingLevel(
            id = "lvl_12_master_groove",
            number = 12,
            tier = "Tier 4 • Code & Master",
            title = "Master Code Coupon — 3G Groove",
            subtitle = "Vertical-Up V-Groove • AWS Style",
            briefing = "Final shop test: verify machine setup, weld bottom-to-top with tight crescent tie-ins, no coaching aids, under strict AWS-style acceptance limits.",
            jointType = JointType.V_GROOVE,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.VERTICAL_UP,
            weave = WeaveTechnique.C_WEAVE,
            standard = InspectionStandard.AWS_D1_1,
            initialSettings = MachineSettings(voltage = 22.8f, wireFeedIpm = 365f, gasFlowCfh = 14f, lensShade = 12),
            machineLocked = false,
            isSetupChallenge = true,
            showLiveCoaching = false,
            baseCoinReward = 220
        )
    )

    fun byId(id: String): TrainingLevel? = levels.firstOrNull { it.id == id }

    fun isUnlocked(level: TrainingLevel, progress: Map<String, LevelProgress>): Boolean {
        if (level.number <= 1) return true
        val prev = levels.firstOrNull { it.number == level.number - 1 } ?: return true
        val prevProgress = progress[prev.id] ?: return false
        return prevProgress.bestStars >= prev.targetStarsToUnlockNext
    }

    // Deterministic daily drill rotating through the catalog offline by calendar epoch day.
    fun dailyLevelForEpochDay(epochDay: Long): TrainingLevel {
        val index = ((epochDay % levels.size) + levels.size).toInt() % levels.size
        return levels[index]
    }
}
