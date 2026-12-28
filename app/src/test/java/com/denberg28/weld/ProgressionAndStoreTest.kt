package com.denberg28.weld

import com.denberg28.weld.data.LocalProfileStore
import com.denberg28.weld.model.LevelCatalog
import com.denberg28.weld.model.WeldInputSample
import com.denberg28.weld.ui.state.WeldAppController
import com.denberg28.weld.ui.state.WeldDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ProgressionAndStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun performCleanWeldOnController(controller: WeldAppController) {
        val rec = controller.physicsEngine.recommendation
        val mmPerSec = rec.travelSpeedIdealIpm / 2.3622f
        val stepMm = 3.0f
        val stepMs = ((stepMm / mmPerSec) * 1000f).toLong().coerceAtLeast(10L)
        var t = 5000L
        var x = 0f
        val workAngle = controller.physicsEngine.jointType.idealWorkAngleDeg

        controller.onArcStart(WeldInputSample(t, x, 0f, 12f, workAngle, 11f, isStylus = true))
        while (x < controller.physicsEngine.seamLengthMm) {
            x = (x + stepMm).coerceAtMost(controller.physicsEngine.seamLengthMm)
            t += stepMs
            controller.onArcStep(WeldInputSample(t, x, 0f, 12f, workAngle, 11f, isStylus = true))
        }
        t += 300L
        controller.onArcStep(WeldInputSample(t, controller.physicsEngine.seamLengthMm, 0f, 12f, workAngle, 11f, isStylus = true))
        controller.onArcStop()
    }

    @Test
    fun completingLevelOneAwardsCoinsUnlocksLevelTwoAndPersists() {
        val file = File(tempFolder.root, "weld_profile.json")
        var currentDay = 20500L
        val controller = WeldAppController(
            store = LocalProfileStore(file),
            epochDayProvider = { currentDay }
        )

        val level1 = LevelCatalog.levels[0]
        val level2 = LevelCatalog.levels[1]
        assertFalse(LevelCatalog.isUnlocked(level2, controller.uiState.value.profile.levelProgress))

        val initialCoins = controller.uiState.value.profile.coins
        controller.openLevelSetup(level1)
        controller.startWeldSession()
        performCleanWeldOnController(controller)
        val coupon = controller.finishAndInspect()

        assertTrue(coupon.report.passed)
        assertEquals(WeldDestination.INSPECTION, controller.uiState.value.destination)
        assertTrue(controller.uiState.value.profile.coins > initialCoins)
        assertTrue(LevelCatalog.isUnlocked(level2, controller.uiState.value.profile.levelProgress))
        assertEquals(1, controller.uiState.value.profile.savedCoupons.size)

        // Reload in a brand-new controller to verify full offline persistence.
        val reloaded = WeldAppController(LocalProfileStore(file), epochDayProvider = { currentDay })
        assertEquals(controller.uiState.value.profile.coins, reloaded.uiState.value.profile.coins)
        assertTrue(LevelCatalog.isUnlocked(level2, reloaded.uiState.value.profile.levelProgress))
        assertEquals(1, reloaded.uiState.value.profile.savedCoupons.size)
    }

    @Test
    fun workshopPurchaseValidatesCoinsAndEquipsGear() {
        val file = File(tempFolder.root, "weld_profile.json")
        val controller = WeldAppController(LocalProfileStore(file))

        // Starting balance is 75 coins -> cannot buy 180-coin True-Color lens yet.
        assertFalse(controller.buyOrEquipShopItem("lens_true_color"))

        // Complete Daily Drill (Day 1 & Day 2) to earn enough coins.
        var day = 20500L
        val dailyController = WeldAppController(LocalProfileStore(file), epochDayProvider = { day })
        dailyController.openDailyDrill()
        dailyController.applyDoorChartDefaults()
        dailyController.startWeldSession()
        performCleanWeldOnController(dailyController)
        dailyController.finishAndInspect()
        assertEquals(1, dailyController.uiState.value.profile.dailyStreak)

        day += 1L
        dailyController.openDailyDrill()
        dailyController.applyDoorChartDefaults()
        dailyController.startWeldSession()
        performCleanWeldOnController(dailyController)
        dailyController.finishAndInspect()
        assertEquals(2, dailyController.uiState.value.profile.dailyStreak)

        assertTrue("Expected enough coins after 2 dailies", dailyController.uiState.value.profile.coins >= 180)
        assertTrue(dailyController.buyOrEquipShopItem("lens_true_color"))
        assertEquals("lens_true_color", dailyController.uiState.value.profile.equippedLensId)
        assertTrue("lens_true_color" in dailyController.uiState.value.profile.ownedItemIds)
    }
}
