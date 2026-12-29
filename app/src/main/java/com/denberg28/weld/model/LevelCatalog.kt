package com.denberg28.weld.model

// Progression — Career training curriculum (12 levels across SMAW Stick & Gasless MIG; no gas)
// Edit coin rewards, initial machine settings, or coaching visibility here.
object LevelCatalog {

    val levels: List<TrainingLevel> = listOf(
        // Tier 1: Apprentice Basics
        TrainingLevel(
            id = "lvl_01_first_arc",
            number = 1,
            tier = "Apprentice",
            title = "First Arc",
            subtitle = "MIG • Flat Plate • 1/8\"",
            briefing = "Follow the moving tile steadily along the seam.",
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.SHOP_RULES,
            initialSettings = MachineSettings(process = WeldProcess.MIG, voltage = 18.5f, wireFeedIpm = 245f, lensShade = 10),
            machineLocked = true,
            showLiveCoaching = true,
            baseCoinReward = 45
        ),
        TrainingLevel(
            id = "lvl_02_speed_control",
            number = 2,
            tier = "Apprentice",
            title = "Speed Control",
            subtitle = "MIG • Flat Plate • ISO-C",
            briefing = "Match the pacer tile and pause 0.3s at the finish.",
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(process = WeldProcess.MIG, voltage = 18.5f, wireFeedIpm = 245f, lensShade = 10),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 60
        ),
        TrainingLevel(
            id = "lvl_03_dial_machine",
            number = 3,
            tier = "Apprentice",
            title = "Dial In MIG",
            subtitle = "MIG Setup • 1/8\" Plate",
            briefing = "Machine is too cold. Open Chart, fix Volts & Wire, then weld.",
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.SHOP_RULES,
            initialSettings = MachineSettings(process = WeldProcess.MIG, voltage = 14.5f, wireFeedIpm = 340f, lensShade = 10),
            machineLocked = false,
            isSetupChallenge = true,
            showLiveCoaching = true,
            baseCoinReward = 75
        ),

        // Tier 2: Shop Fabricator (MIG + SMAW Stick)
        TrainingLevel(
            id = "lvl_04_thin_sheet_lap",
            number = 4,
            tier = "Fabricator",
            title = "Thin Sheet Lap",
            subtitle = "MIG • 18 ga Lap",
            briefing = "Move briskly on 18 ga sheet to prevent burn-through.",
            jointType = JointType.LAP_JOINT,
            thickness = PlateThickness.SHEET_18GA,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.SHOP_RULES,
            initialSettings = MachineSettings(process = WeldProcess.MIG, voltage = 16.0f, wireFeedIpm = 170f, lensShade = 10),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 80
        ),
        TrainingLevel(
            id = "lvl_05_heavy_lap",
            number = 5,
            tier = "Fabricator",
            title = "Stick Lap — SMAW",
            subtitle = "SMAW • 1/8\" Lap • E7018",
            briefing = "First stick drill! Keep a steady arc and 60° work angle.",
            jointType = JointType.LAP_JOINT,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(process = WeldProcess.SMAW, amperage = 100f, electrode = StickElectrode.E7018_1_8, lensShade = 10),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 90
        ),
        TrainingLevel(
            id = "lvl_06_t_fillet",
            number = 6,
            tier = "Fabricator",
            title = "T-Fillet Basics",
            subtitle = "SMAW • 2F T-Fillet • E7018",
            briefing = "Hold a 45° work angle for equal fillet legs.",
            jointType = JointType.T_FILLET,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.HORIZONTAL,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(process = WeldProcess.SMAW, amperage = 101f, electrode = StickElectrode.E7018_1_8, lensShade = 11),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 100
        ),

        // Tier 3: Structural Welder
        TrainingLevel(
            id = "lvl_07_gas_trouble",
            number = 7,
            tier = "Structural",
            title = "SMAW Amp Check",
            subtitle = "SMAW Setup • 1/4\" T-Fillet",
            briefing = "Amps are set way too low (55A)! Check Chart and dial in ~130A.",
            jointType = JointType.T_FILLET,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.HORIZONTAL,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(process = WeldProcess.SMAW, amperage = 55f, electrode = StickElectrode.E7018_1_8, lensShade = 11),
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
            subtitle = "SMAW • 1/4\" Plate • E6011",
            briefing = "Follow the rhythmic whip-and-pause markers across 1/4\" plate.",
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.WHIP_PAUSE,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(process = WeldProcess.SMAW, amperage = 130f, electrode = StickElectrode.E6011_3_32, lensShade = 11),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 120
        ),
        TrainingLevel(
            id = "lvl_09_v_groove",
            number = 9,
            tier = "Structural",
            title = "V-Groove Fill",
            subtitle = "MIG • 1G V-Groove • C-Weave",
            briefing = "Trace the C-weave path to tie in both bevel walls.",
            jointType = JointType.V_GROOVE,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.C_WEAVE,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(process = WeldProcess.MIG, voltage = 21.4f, wireFeedIpm = 330f, lensShade = 11),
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
            subtitle = "SMAW • 3F Uphill • 1/8\"",
            briefing = "Weld bottom to top with small weaves to prevent puddle sag.",
            jointType = JointType.T_FILLET,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.VERTICAL_UP,
            weave = WeaveTechnique.C_WEAVE,
            standard = InspectionStandard.ISO_5817_C,
            initialSettings = MachineSettings(process = WeldProcess.SMAW, amperage = 90f, electrode = StickElectrode.E7018_1_8, lensShade = 11),
            machineLocked = false,
            showLiveCoaching = true,
            baseCoinReward = 150
        ),
        TrainingLevel(
            id = "lvl_11_aws_fillet",
            number = 11,
            tier = "Master",
            title = "AWS Visual Test",
            subtitle = "MIG • 2F T-Fillet • No HUD",
            briefing = "No coaching gauges. Rely on puddle feel and arc sound.",
            jointType = JointType.T_FILLET,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.HORIZONTAL,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.AWS_D1_1,
            initialSettings = MachineSettings(process = WeldProcess.MIG, voltage = 21.0f, wireFeedIpm = 315f, lensShade = 11),
            machineLocked = false,
            showLiveCoaching = false,
            baseCoinReward = 175
        ),
        TrainingLevel(
            id = "lvl_12_master_groove",
            number = 12,
            tier = "Master",
            title = "Master 3G Groove",
            subtitle = "SMAW Setup • Uphill AWS",
            briefing = "Fix stick Amps first, then weld uphill with no HUD.",
            jointType = JointType.V_GROOVE,
            thickness = PlateThickness.PLATE_1_4,
            position = WeldPosition.VERTICAL_UP,
            weave = WeaveTechnique.C_WEAVE,
            standard = InspectionStandard.AWS_D1_1,
            initialSettings = MachineSettings(process = WeldProcess.SMAW, amperage = 170f, electrode = StickElectrode.E7018_1_8, lensShade = 12),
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

    fun dailyLevelForEpochDay(epochDay: Long): TrainingLevel {
        val index = ((epochDay % levels.size) + levels.size).toInt() % levels.size
        return levels[index]
    }
}
