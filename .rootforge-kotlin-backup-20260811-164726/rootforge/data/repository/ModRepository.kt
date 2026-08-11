package com.omerta.rootforge.data.repository

import com.omerta.rootforge.data.model.ModItem
import com.omerta.rootforge.data.network.ApiClientProvider
import javax.inject.Inject
import javax.inject.Singleton

/** Same treatment as GuideRepository: content moved to the backend's mods.json. */
@Singleton
class ModRepository @Inject constructor(private val apiClientProvider: ApiClientProvider) {
    suspend fun getMods(category: String? = null): Result<List<ModItem>> =
        runCatching { apiClientProvider.get().listMods(category) }

    companion object {
        val CATEGORIES = listOf(
            "lock_removal" to "Lock Removal",
            "system_mod" to "System Mods",
            "custom_rom" to "Custom ROMs",
            "kernel_mod" to "Kernel Mods",
            "camera_mod" to "Camera Mods",
            "audio_mod" to "Audio Mods",
            "theme_mod" to "Theme & Customization",
            "performance" to "Performance Tuning",
            "privacy" to "Privacy & Security",
            "debloat" to "Debloat",
        )
    }
}
