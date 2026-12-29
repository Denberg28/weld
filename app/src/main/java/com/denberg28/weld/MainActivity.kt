package com.denberg28.weld

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.denberg28.weld.audio.ArcSoundEngine
import com.denberg28.weld.audio.HapticArcFeedback
import com.denberg28.weld.data.LocalProfileStore
import com.denberg28.weld.ui.screens.CouponsScreen
import com.denberg28.weld.ui.screens.HomeScreen
import com.denberg28.weld.ui.screens.InspectionScreen
import com.denberg28.weld.ui.screens.LevelSelectScreen
import com.denberg28.weld.ui.screens.SafetyScreen
import com.denberg28.weld.ui.screens.SetupScreen
import com.denberg28.weld.ui.screens.WeldSessionScreen
import com.denberg28.weld.ui.screens.WorkshopScreen
import com.denberg28.weld.ui.state.WeldAppController
import com.denberg28.weld.ui.state.WeldDestination
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldTheme
import java.io.File

// App Entry — Lifecycle wiring between Android Activity, procedural MIG audio, haptics, and Compose UI
class MainActivity : ComponentActivity() {

    private lateinit var controller: WeldAppController
    private lateinit var audioEngine: ArcSoundEngine
    private lateinit var haptics: HapticArcFeedback

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        val profileFile = File(filesDir, "weld_profile.json")
        controller = WeldAppController(LocalProfileStore(profileFile))
        audioEngine = ArcSoundEngine()
        haptics = HapticArcFeedback(this)

        setContent {
            WeldTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = WeldColors.BgSteel
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                    ) {
                        WeldAppRoot(
                            controller = controller,
                            audioEngine = audioEngine,
                            haptics = haptics
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Safe lifecycle behavior: immediately extinguish live arc audio on backgrounding.
        controller.onArcStop()
        audioEngine.stop()
    }

    override fun onResume() {
        super.onResume()
        audioEngine.start()
    }

    override fun onDestroy() {
        audioEngine.stop()
        super.onDestroy()
    }
}

@Composable
private fun WeldAppRoot(
    controller: WeldAppController,
    audioEngine: ArcSoundEngine,
    haptics: HapticArcFeedback
) {
    val state by controller.uiState.collectAsState()

    LaunchedEffect(state.profile.soundEnabled) {
        audioEngine.setEnabled(state.profile.soundEnabled)
    }

    DisposableEffect(Unit) {
        audioEngine.start()
        onDispose { audioEngine.stop() }
    }

    BackHandler(enabled = state.destination != WeldDestination.HOME) {
        when (state.destination) {
            WeldDestination.SESSION -> {
                controller.onArcStop()
                audioEngine.updateTelemetry(controller.uiState.value.liveTelemetry)
                controller.navigate(WeldDestination.SETUP)
            }
            WeldDestination.SETUP -> {
                val target = if (state.sessionConfig.level != null && !state.sessionConfig.isDailyDrill) {
                    WeldDestination.LEVELS
                } else {
                    WeldDestination.HOME
                }
                controller.navigate(target)
            }
            else -> controller.navigate(WeldDestination.HOME)
        }
    }

    when (state.destination) {
        WeldDestination.HOME -> HomeScreen(
            profile = state.profile,
            statusBanner = state.statusBanner,
            onOpenDaily = { controller.openDailyDrill() },
            onOpenLevels = { controller.navigate(WeldDestination.LEVELS) },
            onOpenFreePractice = { controller.openFreePractice() },
            onNavigate = { controller.navigate(it) },
            onToggleUnits = { controller.toggleUnits() },
            onToggleSound = { controller.toggleSound() },
            onToggleHaptics = { controller.toggleHaptics() }
        )

        WeldDestination.LEVELS -> LevelSelectScreen(
            profile = state.profile,
            onSelectLevel = { controller.openLevelSetup(it) },
            onBack = { controller.navigate(WeldDestination.HOME) }
        )

        WeldDestination.SETUP -> SetupScreen(
            config = state.sessionConfig,
            units = state.profile.unitSystem,
            onUpdateConfig = { controller.updateSessionConfig(it) },
            onApplyDoorChart = { controller.applyDoorChartDefaults() },
            onStartWeld = { controller.startWeldSession() },
            onBack = {
                val target = if (state.sessionConfig.level != null && !state.sessionConfig.isDailyDrill) {
                    WeldDestination.LEVELS
                } else {
                    WeldDestination.HOME
                }
                controller.navigate(target)
            }
        )

        WeldDestination.SESSION -> WeldSessionScreen(
            config = state.sessionConfig,
            profile = state.profile,
            nodes = controller.physicsEngine.nodes.toList(),
            telemetry = state.liveTelemetry,
            onToggleSound = { controller.toggleSound() },
            onArcStart = { sample ->
                val tel = controller.onArcStart(sample)
                audioEngine.updateTelemetry(tel)
                haptics.onArcStrike(state.profile.hapticsEnabled)
            },
            onArcStep = { sample ->
                val tel = controller.onArcStep(sample)
                audioEngine.updateTelemetry(tel)
                haptics.onSpatterOrInstability(state.profile.hapticsEnabled, tel.arcStability, sample.timestampMs)
            },
            onArcStop = {
                val tel = controller.onArcStop()
                audioEngine.updateTelemetry(tel)
            },
            onReset = {
                controller.resetCurrentWeld()
                audioEngine.updateTelemetry(controller.uiState.value.liveTelemetry)
            },
            onFinishAndInspect = {
                val tel = controller.onArcStop()
                audioEngine.updateTelemetry(tel)
                val coupon = controller.finishAndInspect()
                if (coupon.report.passed) {
                    haptics.onWeldPassed(state.profile.hapticsEnabled)
                }
            },
            onBackToSetup = {
                val tel = controller.onArcStop()
                audioEngine.updateTelemetry(tel)
                controller.navigate(WeldDestination.SETUP)
            }
        )

        WeldDestination.INSPECTION -> {
            val coupon = state.activeCoupon
            if (coupon != null) {
                InspectionScreen(
                    coupon = coupon,
                    profile = state.profile,
                    dailyBonusAwarded = state.dailyBonusAwardedLastRun,
                    nextUnlockedLevel = controller.nextLevelAfter(coupon.levelId),
                    onRetry = {
                        val level = coupon.levelId?.let { com.denberg28.weld.model.LevelCatalog.byId(it) }
                        if (level != null) {
                            controller.openLevelSetup(level)
                        } else {
                            controller.startWeldSession()
                        }
                    },
                    onNextLevel = { next -> controller.openLevelSetup(next) },
                    onBackHome = { controller.navigate(WeldDestination.HOME) }
                )
            } else {
                controller.navigate(WeldDestination.HOME)
            }
        }

        WeldDestination.WORKSHOP -> WorkshopScreen(
            profile = state.profile,
            statusBanner = state.statusBanner,
            onBuyOrEquip = { controller.buyOrEquipShopItem(it) },
            onBack = { controller.navigate(WeldDestination.HOME) }
        )

        WeldDestination.COUPONS -> CouponsScreen(
            coupons = state.profile.savedCoupons,
            onInspectCoupon = { controller.inspectSavedCoupon(it) },
            onDeleteCoupon = { controller.deleteSavedCoupon(it) },
            onBack = { controller.navigate(WeldDestination.HOME) }
        )

        WeldDestination.SAFETY -> SafetyScreen(
            acknowledged = state.profile.safetyAcknowledged,
            onAcknowledge = { controller.acknowledgeSafety() },
            onBack = { controller.navigate(WeldDestination.HOME) }
        )
    }
}
