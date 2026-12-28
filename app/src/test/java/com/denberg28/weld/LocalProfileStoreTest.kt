package com.denberg28.weld

import com.denberg28.weld.data.LocalProfileStore
import com.denberg28.weld.model.LevelProgress
import com.denberg28.weld.model.PlayerProfile
import com.denberg28.weld.model.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalProfileStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun saveAndLoadRoundTripPreservesOfflineProfile() {
        val file = File(tempFolder.root, "weld_profile.json")
        val store = LocalProfileStore(file)
        val original = PlayerProfile(
            coins = 420,
            xp = 910,
            dailyStreak = 4,
            lastDailyEpochDay = 20500L,
            unitSystem = UnitSystem.METRIC,
            soundEnabled = false,
            safetyAcknowledged = true,
            equippedHoodId = "hood_carbon_pro",
            ownedItemIds = setOf("hood_classic", "lens_green", "hood_carbon_pro"),
            levelProgress = mapOf("lvl_01_first_arc" to LevelProgress(bestScore = 96, bestStars = 3, completions = 2))
        )

        assertTrue(store.save(original))
        val loaded = store.load()

        assertFalse(loaded.recoveredFromCorruption)
        assertEquals(420, loaded.profile.coins)
        assertEquals(910, loaded.profile.xp)
        assertEquals(UnitSystem.METRIC, loaded.profile.unitSystem)
        assertEquals("hood_carbon_pro", loaded.profile.equippedHoodId)
        assertEquals(3, loaded.profile.levelProgress["lvl_01_first_arc"]?.bestStars)
    }

    @Test
    fun corruptJsonRecoversCleanlyAndPreservesBackup() {
        val file = File(tempFolder.root, "weld_profile.json")
        file.writeText("{ broken json !!!")
        val store = LocalProfileStore(file)

        val loaded = store.load()

        assertTrue(loaded.recoveredFromCorruption)
        assertEquals(75, loaded.profile.coins)
        assertTrue(File(tempFolder.root, "weld_profile.json.corrupt").exists())
    }

    @Test
    fun sanitizeClampsInvalidFieldsAndRestoresDefaultOwnedItems() {
        val file = File(tempFolder.root, "weld_profile.json")
        val store = LocalProfileStore(file)
        store.save(
            PlayerProfile(
                coins = -50,
                xp = -10,
                equippedHoodId = "nonexistent_hood",
                ownedItemIds = emptySet()
            )
        )
        val loaded = store.load().profile
        assertEquals(0, loaded.coins)
        assertEquals(0, loaded.xp)
        assertEquals("hood_classic", loaded.equippedHoodId)
        assertTrue("hood_classic" in loaded.ownedItemIds)
        assertTrue("lens_green" in loaded.ownedItemIds)
    }
}
