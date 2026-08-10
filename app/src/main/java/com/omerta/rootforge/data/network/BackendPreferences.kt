package com.omerta.rootforge.data.network

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "omerta_rootforge_prefs")

/**
 * Persists the real backend connection details the person enters in Settings,
 * plus the OMERTA UI customization (fonts, colors, background, logo, thumbnails)
 * required by the framework for every app in the suite.
 */
@Singleton
class BackendPreferences @Inject constructor(@ApplicationContext private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("backend_base_url")
        val API_TOKEN = stringPreferencesKey("backend_api_token")
        val THEME_PRIMARY_COLOR = stringPreferencesKey("theme_primary_color")
        val THEME_BACKGROUND_COLOR = stringPreferencesKey("theme_background_color")
        val THEME_ACCENT_COLOR = stringPreferencesKey("theme_accent_color")
        val THEME_FONT_URI = stringPreferencesKey("theme_font_uri")
        val THEME_BACKGROUND_IMAGE_URI = stringPreferencesKey("theme_background_image_uri")
        val THEME_LOGO_URI = stringPreferencesKey("theme_logo_uri")
    }

    val baseUrl: Flow<String> = context.dataStore.data.map {
        it[Keys.BASE_URL] ?: BackendConfigDefaults.DEFAULT_BASE_URL
    }
    val apiToken: Flow<String> = context.dataStore.data.map { it[Keys.API_TOKEN] ?: "" }

    suspend fun setBaseUrl(url: String) {
        val normalized = if (url.endsWith("/")) url else "$url/"
        context.dataStore.edit { it[Keys.BASE_URL] = normalized }
    }

    suspend fun setApiToken(token: String) {
        context.dataStore.edit { it[Keys.API_TOKEN] = token }
    }

    // --- OMERTA UI customization: fonts, colors, backgrounds, logo, thumbnails ---

    val primaryColor: Flow<String?> = context.dataStore.data.map { it[Keys.THEME_PRIMARY_COLOR] }
    val backgroundColor: Flow<String?> = context.dataStore.data.map { it[Keys.THEME_BACKGROUND_COLOR] }
    val accentColor: Flow<String?> = context.dataStore.data.map { it[Keys.THEME_ACCENT_COLOR] }
    val fontUri: Flow<String?> = context.dataStore.data.map { it[Keys.THEME_FONT_URI] }
    val backgroundImageUri: Flow<String?> = context.dataStore.data.map { it[Keys.THEME_BACKGROUND_IMAGE_URI] }
    val logoUri: Flow<String?> = context.dataStore.data.map { it[Keys.THEME_LOGO_URI] }

    suspend fun setPrimaryColor(hex: String) = context.dataStore.edit { it[Keys.THEME_PRIMARY_COLOR] = hex }
    suspend fun setBackgroundColor(hex: String) = context.dataStore.edit { it[Keys.THEME_BACKGROUND_COLOR] = hex }
    suspend fun setAccentColor(hex: String) = context.dataStore.edit { it[Keys.THEME_ACCENT_COLOR] = hex }
    suspend fun setFontUri(uri: String) = context.dataStore.edit { it[Keys.THEME_FONT_URI] = uri }
    suspend fun setBackgroundImageUri(uri: String) = context.dataStore.edit { it[Keys.THEME_BACKGROUND_IMAGE_URI] = uri }
    suspend fun setLogoUri(uri: String) = context.dataStore.edit { it[Keys.THEME_LOGO_URI] = uri }

    suspend fun resetTheme() = context.dataStore.edit {
        it.remove(Keys.THEME_PRIMARY_COLOR)
        it.remove(Keys.THEME_BACKGROUND_COLOR)
        it.remove(Keys.THEME_ACCENT_COLOR)
        it.remove(Keys.THEME_FONT_URI)
        it.remove(Keys.THEME_BACKGROUND_IMAGE_URI)
        it.remove(Keys.THEME_LOGO_URI)
    }
}
