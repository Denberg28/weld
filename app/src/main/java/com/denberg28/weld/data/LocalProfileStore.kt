package com.denberg28.weld.data

import com.denberg28.weld.model.PlayerProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

// Storage — 100% local offline JSON persistence with atomic write & corruption recovery
// Edit MAX_SAVED_COUPONS to change local coupon history retention.
data class ProfileLoadResult(
    val profile: PlayerProfile,
    val recoveredFromCorruption: Boolean = false
)

class LocalProfileStore(
    private val storageFile: File
) {
    companion object {
        const val MAX_SAVED_COUPONS = 30
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(): ProfileLoadResult {
        if (!storageFile.exists()) {
            return ProfileLoadResult(PlayerProfile(), recoveredFromCorruption = false)
        }
        return try {
            val raw = storageFile.readText(Charsets.UTF_8)
            val parsed = json.decodeFromString<PlayerProfile>(raw)
            ProfileLoadResult(sanitize(parsed), recoveredFromCorruption = false)
        } catch (_: Throwable) {
            // Preserve the unreadable file for inspection and recover cleanly to defaults.
            try {
                val backup = File(storageFile.parentFile, "${storageFile.name}.corrupt")
                storageFile.copyTo(backup, overwrite = true)
            } catch (_: Throwable) {
                // Ignore backup error if disk is read-only.
            }
            ProfileLoadResult(PlayerProfile(), recoveredFromCorruption = true)
        }
    }

    fun save(profile: PlayerProfile): Boolean {
        val sanitized = sanitize(profile)
        return try {
            storageFile.parentFile?.mkdirs()
            val tempFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tempFile.writeText(json.encodeToString(sanitized), Charsets.UTF_8)
            if (!tempFile.renameTo(storageFile)) {
                tempFile.copyTo(storageFile, overwrite = true)
                tempFile.delete()
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun sanitize(profile: PlayerProfile): PlayerProfile {
        val owned = profile.ownedItemIds + setOf("hood_classic", "lens_green")
        val equippedHood = if (profile.equippedHoodId in owned) profile.equippedHoodId else "hood_classic"
        val equippedLens = if (profile.equippedLensId in owned) profile.equippedLensId else "lens_green"
        return profile.copy(
            coins = profile.coins.coerceAtLeast(0),
            xp = profile.xp.coerceAtLeast(0),
            dailyStreak = profile.dailyStreak.coerceAtLeast(0),
            ownedItemIds = owned,
            equippedHoodId = equippedHood,
            equippedLensId = equippedLens,
            savedCoupons = profile.savedCoupons.take(MAX_SAVED_COUPONS)
        )
    }
}
