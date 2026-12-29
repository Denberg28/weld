package com.denberg28.weld.ui.state

import com.denberg28.weld.data.LocalProfileStore
import com.denberg28.weld.model.InspectionStandard
import com.denberg28.weld.model.JointType
import com.denberg28.weld.model.LevelCatalog
import com.denberg28.weld.model.LevelProgress
import com.denberg28.weld.model.LiveArcTelemetry
import com.denberg28.weld.model.MachineSettings
import com.denberg28.weld.model.PlateThickness
import com.denberg28.weld.model.PlayerProfile
import com.denberg28.weld.model.SavedCoupon
import com.denberg28.weld.model.ShopCategory
import com.denberg28.weld.model.TrainingLevel
import com.denberg28.weld.model.UnitSystem
import com.denberg28.weld.model.WeaveTechnique
import com.denberg28.weld.model.WeldInputSample
import com.denberg28.weld.model.WeldPosition
import com.denberg28.weld.model.WorkshopCatalog
import com.denberg28.weld.sim.DoorChart
import com.denberg28.weld.sim.WeldInspector
import com.denberg28.weld.sim.WeldPhysicsEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

// State — App navigation destinations
enum class WeldDestination {
    HOME,
    LEVELS,
    SETUP,
    SESSION,
    INSPECTION,
    WORKSHOP,
    COUPONS,
    SAFETY
}

// State — Active weld drill configuration
data class SessionConfig(
    val level: TrainingLevel? = null,
    val isDailyDrill: Boolean = false,
    val jointType: JointType = JointType.BEAD_ON_PLATE,
    val thickness: PlateThickness = PlateThickness.PLATE_1_8,
    val position: WeldPosition = WeldPosition.FLAT,
    val weave: WeaveTechnique = WeaveTechnique.STRINGER,
    val standard: InspectionStandard = InspectionStandard.SHOP_RULES,
    val settings: MachineSettings = MachineSettings(),
    val seamLengthMm: Float = 120f,
    val showLiveCoaching: Boolean = true
)

data class WeldUiState(
    val destination: WeldDestination = WeldDestination.HOME,
    val profile: PlayerProfile = PlayerProfile(),
    val sessionConfig: SessionConfig = SessionConfig(),
    val liveTelemetry: LiveArcTelemetry = LiveArcTelemetry(),
    val currentNodesCount: Int = 0,
    val activeCoupon: SavedCoupon? = null,
    val dailyBonusAwardedLastRun: Int = 0,
    val statusBanner: String? = null
)

// State — Single-owner application controller
// Owns navigation, active physics session, progression rewards, and offline persistence.
class WeldAppController(
    private val store: LocalProfileStore,
    private val epochDayProvider: () -> Long = { System.currentTimeMillis() / 86_400_000L },
    private val clockMsProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val _uiState = MutableStateFlow(WeldUiState())
    val uiState: StateFlow<WeldUiState> = _uiState.asStateFlow()

    var physicsEngine: WeldPhysicsEngine = buildEngine(SessionConfig())
        private set

    init {
        val loaded = store.load()
        _uiState.update {
            it.copy(
                profile = loaded.profile,
                statusBanner = if (loaded.recoveredFromCorruption) {
                    "Recovered from a damaged save file with a fresh offline profile."
                } else {
                    null
                }
            )
        }
    }

    fun navigate(destination: WeldDestination) {
        _uiState.update { it.copy(destination = destination, statusBanner = null) }
    }

    fun acknowledgeSafety() {
        updateProfile { it.copy(safetyAcknowledged = true) }
    }

    fun toggleUnits() {
        updateProfile {
            val next = if (it.unitSystem == UnitSystem.IMPERIAL) UnitSystem.METRIC else UnitSystem.IMPERIAL
            it.copy(unitSystem = next)
        }
    }

    fun toggleSound() {
        updateProfile { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun toggleHaptics() {
        updateProfile { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    }

    fun openLevelSetup(level: TrainingLevel, isDaily: Boolean = false) {
        val cfg = SessionConfig(
            level = level,
            isDailyDrill = isDaily,
            jointType = level.jointType,
            thickness = level.thickness,
            position = level.position,
            weave = level.weave,
            standard = level.standard,
            settings = level.initialSettings,
            seamLengthMm = level.seamLengthMm,
            showLiveCoaching = level.showLiveCoaching
        )
        _uiState.update {
            it.copy(
                sessionConfig = cfg,
                destination = WeldDestination.SETUP,
                statusBanner = null
            )
        }
    }

    fun openDailyDrill() {
        val dailyLevel = LevelCatalog.dailyLevelForEpochDay(epochDayProvider())
        openLevelSetup(dailyLevel, isDaily = true)
    }

    fun openFreePractice() {
        val rec = DoorChart.recommend(PlateThickness.PLATE_1_8, JointType.BEAD_ON_PLATE, WeldPosition.FLAT)
        val cfg = SessionConfig(
            level = null,
            isDailyDrill = false,
            jointType = JointType.BEAD_ON_PLATE,
            thickness = PlateThickness.PLATE_1_8,
            position = WeldPosition.FLAT,
            weave = WeaveTechnique.STRINGER,
            standard = InspectionStandard.SHOP_RULES,
            settings = MachineSettings(
                process = com.denberg28.weld.model.WeldProcess.MIG,
                voltage = rec.voltageIdeal,
                wireFeedIpm = rec.wfsIdealIpm,
                amperage = rec.smawAmpsIdeal,
                electrode = rec.recommendedElectrode,
                lensShade = 10
            ),
            seamLengthMm = 120f,
            showLiveCoaching = true
        )
        _uiState.update {
            it.copy(
                sessionConfig = cfg,
                destination = WeldDestination.SETUP,
                statusBanner = null
            )
        }
    }

    fun updateSessionConfig(transform: (SessionConfig) -> SessionConfig) {
        _uiState.update { state ->
            val updated = transform(state.sessionConfig)
            state.copy(sessionConfig = updated.copy(settings = updated.settings.clamped()))
        }
    }

    fun applyDoorChartDefaults() {
        updateSessionConfig { cfg ->
            val rec = DoorChart.recommend(cfg.thickness, cfg.jointType, cfg.position)
            cfg.copy(
                settings = cfg.settings.copy(
                    voltage = rec.voltageIdeal,
                    wireFeedIpm = rec.wfsIdealIpm,
                    amperage = rec.smawAmpsIdeal,
                    electrode = rec.recommendedElectrode,
                    targetStickoutMm = rec.stickoutIdealMm
                )
            )
        }
    }

    fun startWeldSession() {
        val cfg = _uiState.value.sessionConfig
        physicsEngine = buildEngine(cfg)
        _uiState.update {
            it.copy(
                liveTelemetry = LiveArcTelemetry(
                    isArcActive = false,
                    process = cfg.settings.process,
                    targetSpeedMinIpm = physicsEngine.recommendation.travelSpeedMinIpm,
                    targetSpeedMaxIpm = physicsEngine.recommendation.travelSpeedMaxIpm,
                    stickoutMm = cfg.settings.targetStickoutMm,
                    workAngleDeg = cfg.jointType.idealWorkAngleDeg,
                    elapsedSec = 0f,
                    targetDurationSec = physicsEngine.targetDurationSec
                ),
                currentNodesCount = 0,
                dailyBonusAwardedLastRun = 0,
                destination = WeldDestination.SESSION
            )
        }
    }

    fun resetCurrentWeld() {
        physicsEngine.reset()
        val cfg = _uiState.value.sessionConfig
        _uiState.update {
            it.copy(
                liveTelemetry = LiveArcTelemetry(
                    isArcActive = false,
                    process = cfg.settings.process,
                    targetSpeedMinIpm = physicsEngine.recommendation.travelSpeedMinIpm,
                    targetSpeedMaxIpm = physicsEngine.recommendation.travelSpeedMaxIpm,
                    stickoutMm = cfg.settings.targetStickoutMm,
                    workAngleDeg = cfg.jointType.idealWorkAngleDeg,
                    elapsedSec = 0f,
                    targetDurationSec = physicsEngine.targetDurationSec
                ),
                currentNodesCount = 0
            )
        }
    }

    fun onArcStart(sample: WeldInputSample): LiveArcTelemetry {
        val telemetry = physicsEngine.startArc(sample)
        _uiState.update { it.copy(liveTelemetry = telemetry, currentNodesCount = physicsEngine.nodes.size) }
        return telemetry
    }

    fun onArcStep(sample: WeldInputSample): LiveArcTelemetry {
        val telemetry = physicsEngine.stepArc(sample)
        _uiState.update { it.copy(liveTelemetry = telemetry, currentNodesCount = physicsEngine.nodes.size) }
        return telemetry
    }

    fun onArcStop(): LiveArcTelemetry {
        val telemetry = physicsEngine.stopArc()
        _uiState.update { it.copy(liveTelemetry = telemetry, currentNodesCount = physicsEngine.nodes.size) }
        return telemetry
    }

    fun finishAndInspect(): SavedCoupon {
        val cfg = _uiState.value.sessionConfig
        val nodesSnapshot = physicsEngine.nodes.toList()
        val report = WeldInspector.inspect(
            nodes = nodesSnapshot,
            jointType = cfg.jointType,
            thickness = cfg.thickness,
            position = cfg.position,
            weave = cfg.weave,
            standard = cfg.standard,
            settings = cfg.settings,
            seamLengthMm = cfg.seamLengthMm,
            hasCraterFill = physicsEngine.hasCraterFill,
            baseCoinReward = cfg.level?.baseCoinReward ?: 40
        )

        val coupon = SavedCoupon(
            id = UUID.randomUUID().toString(),
            timestampMs = clockMsProvider(),
            levelId = cfg.level?.id,
            title = cfg.level?.title ?: "Free Practice • ${cfg.jointType.shortTitle}",
            jointType = cfg.jointType,
            thickness = cfg.thickness,
            position = cfg.position,
            weave = cfg.weave,
            standard = cfg.standard,
            settings = cfg.settings,
            seamLengthMm = cfg.seamLengthMm,
            nodes = nodesSnapshot,
            report = report
        )

        var dailyBonus = 0
        val today = epochDayProvider()

        updateProfile { profile ->
            val updatedProgress = profile.levelProgress.toMutableMap()
            var firstClearBonus = 0
            if (cfg.level != null) {
                val prev = updatedProgress[cfg.level.id] ?: LevelProgress()
                if (report.passed && prev.completions == 0) {
                    firstClearBonus = 30
                }
                updatedProgress[cfg.level.id] = LevelProgress(
                    bestScore = maxOf(prev.bestScore, report.score),
                    bestStars = maxOf(prev.bestStars, report.stars),
                    completions = prev.completions + if (report.passed) 1 else 0
                )
            }

            var newStreak = profile.dailyStreak
            var newLastDaily = profile.lastDailyEpochDay
            if (cfg.isDailyDrill && report.passed && profile.lastDailyEpochDay != today) {
                newStreak = if (profile.lastDailyEpochDay == today - 1L) profile.dailyStreak + 1 else 1
                newLastDaily = today
                dailyBonus = 40 + (newStreak.coerceAtMost(7) * 10)
            }

            val updatedCoupons = (listOf(coupon) + profile.savedCoupons).take(LocalProfileStore.MAX_SAVED_COUPONS)

            profile.copy(
                coins = profile.coins + report.coinsEarned + firstClearBonus + dailyBonus,
                xp = profile.xp + report.xpEarned,
                dailyStreak = newStreak,
                lastDailyEpochDay = newLastDaily,
                levelProgress = updatedProgress,
                savedCoupons = updatedCoupons
            )
        }

        _uiState.update {
            it.copy(
                activeCoupon = coupon,
                dailyBonusAwardedLastRun = dailyBonus,
                destination = WeldDestination.INSPECTION
            )
        }
        return coupon
    }

    fun inspectSavedCoupon(coupon: SavedCoupon) {
        _uiState.update {
            it.copy(
                activeCoupon = coupon,
                dailyBonusAwardedLastRun = 0,
                destination = WeldDestination.INSPECTION
            )
        }
    }

    fun deleteSavedCoupon(couponId: String) {
        updateProfile { profile ->
            profile.copy(savedCoupons = profile.savedCoupons.filterNot { it.id == couponId })
        }
    }

    fun buyOrEquipShopItem(itemId: String): Boolean {
        val item = WorkshopCatalog.byId(itemId) ?: return false
        val profile = _uiState.value.profile
        val alreadyOwned = item.id in profile.ownedItemIds

        if (!alreadyOwned && profile.coins < item.costCoins) {
            _uiState.update { it.copy(statusBanner = "Need ${item.costCoins - profile.coins} more Weld Coins.") }
            return false
        }

        updateProfile { current ->
            val newCoins = if (alreadyOwned) current.coins else current.coins - item.costCoins
            val newOwned = current.ownedItemIds + item.id
            when (item.category) {
                ShopCategory.HOOD -> current.copy(coins = newCoins, ownedItemIds = newOwned, equippedHoodId = item.id)
                ShopCategory.LENS -> current.copy(coins = newCoins, ownedItemIds = newOwned, equippedLensId = item.id)
                ShopCategory.TOOL -> current.copy(coins = newCoins, ownedItemIds = newOwned)
            }
        }
        _uiState.update {
            it.copy(statusBanner = if (alreadyOwned) "Equipped ${item.name}" else "Unlocked ${item.name}!")
        }
        return true
    }

    fun nextLevelAfter(levelId: String?): TrainingLevel? {
        if (levelId == null) return null
        val current = LevelCatalog.byId(levelId) ?: return null
        val next = LevelCatalog.levels.firstOrNull { it.number == current.number + 1 } ?: return null
        return if (LevelCatalog.isUnlocked(next, _uiState.value.profile.levelProgress)) next else null
    }

    private fun updateProfile(transform: (PlayerProfile) -> PlayerProfile) {
        val updated = transform(_uiState.value.profile)
        store.save(updated)
        _uiState.update { it.copy(profile = updated) }
    }

    private fun buildEngine(cfg: SessionConfig): WeldPhysicsEngine {
        return WeldPhysicsEngine(
            jointType = cfg.jointType,
            thickness = cfg.thickness,
            position = cfg.position,
            weave = cfg.weave,
            seamLengthMm = cfg.seamLengthMm,
            rawSettings = cfg.settings
        )
    }
}
