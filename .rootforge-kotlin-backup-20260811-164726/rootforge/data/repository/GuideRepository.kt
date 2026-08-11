package com.omerta.rootforge.data.repository

import com.omerta.rootforge.data.model.GuideItem
import com.omerta.rootforge.data.network.ApiClientProvider
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The original GuideRepository was a static list compiled permanently into the APK.
 * The content itself was genuinely good — real, accurate instructions — so it was
 * migrated as-is into the backend's guides.json (editable without an app rebuild),
 * and this repository now fetches it live.
 */
@Singleton
class GuideRepository @Inject constructor(private val apiClientProvider: ApiClientProvider) {
    suspend fun getGuides(category: String? = null): Result<List<GuideItem>> =
        runCatching { apiClientProvider.get().listGuides(category) }

    suspend fun getGuide(id: String): Result<GuideItem> = runCatching { apiClientProvider.get().getGuide(id) }

    companion object {
        val CATEGORIES = listOf(
            "rooting" to "Rooting",
            "bootloader" to "Bootloader Unlock",
            "flashing" to "Flashing Firmware",
            "recovery" to "Custom Recovery",
            "unlock" to "Lock Removal",
            "recovery_rescue" to "Unbrick & Recovery",
            "custom_rom" to "Custom ROMs",
            "safetynet" to "SafetyNet & Play Integrity",
            "backup" to "Backup & Restore",
        )
    }
}
