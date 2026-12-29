package com.denberg28.weld.model

// Progression — Career training curriculum (12 levels across 4 tiers)
// Edit coin rewards, initial machine settings, or coaching visibility here.
object LevelCatalog {

    val levels: List<TrainingLevel> = listOf(
        // Tier 1: Apprentice Basics
        TrainingLevel(
            id = "lvl_01_first_arc",
            number = 1,
            tier = "Apprentice",
            title = "First Arc",
            subtitle = "Flat Plate • 1/8\"",
            briefing = "Drag steadily left to right along the seam.",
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
            tier = "Apprentice",
            title = "Speed Control",
            subtitle = "Flat Plate • ISO-C",
            briefing = "Stay in the green speed zone. Pause 0.3s at the finish.",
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
            tier = "Apprentice",
            title = "Dial In Machine",
            subtitle = "Setup Challenge • 1/8\"",
            briefing = "Machine is set too cold. Check the Door Chart, fix Volts & Wire, then weld.",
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
            tier = "Fabricator",
            title = "Thin Sheet Lap",
            subtitle = "18 ga Lap • Flat",
            briefing = "Move briskly on 18 ga sheet to prevent burn-through.",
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
            tier = "Fabricator",
            title = "Heavy Lap",
            subtitle = "1/8\" Lap • ISO-C",
            briefing = "Aim cleanly at the corner seam with a 60° work angle.",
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
            tier = "Fabricator",
            title = "T-Fillet Basics",
            subtitle = "2F T-Fillet • 1/8\"",
            briefing = "Hold a 45° work angle for equal fillet legs.",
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
            tier = "Structural",
            title = "Gas Check",
            subtitle = "Setup Challenge • 1/4\"",
            briefing = "Shielding gas is too low (6 CFH). Fix gas and 1/4\" settings first.",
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
            tier = "Structural",
            title = "Whip & Pause",
            subtitle = "1/4\" Plate • Flat",
            briefing = "Use a steady whip-and-pause rhythm across the 1/4\" plate.",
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
            tier = "Structural",
            title = "V-Groove Fill",
            subtitle = "1G V-Groove • C-Weave",
            briefing = "Run a tight C-weave to tie in both bevel walls.",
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
            tier = "Master",
            title = "Vertical-Up 3F",
            subtitle = "3F Uphill • 1/8\"",
            briefing = "Weld bottom to top with small weaves to prevent puddle sag.",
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
            tier = "Master",
            title = "AWS Visual Test",
            subtitle = "2F T-Fillet • No HUD",
            briefing = "No coaching gauges. Rely on puddle feel and arc sound.",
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
            tier = "Master",
            title = "Master 3G Groove",
            subtitle = "Vertical-Up • AWS",
            briefing = "Fix machine setup first, then weld uphill with no HUD.",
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
