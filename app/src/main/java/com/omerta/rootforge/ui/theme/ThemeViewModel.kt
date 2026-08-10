package com.omerta.rootforge.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omerta.rootforge.data.network.BackendPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(private val prefs: BackendPreferences) : ViewModel() {

    val primaryColor: StateFlow<String?> = prefs.primaryColor.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val backgroundColor: StateFlow<String?> = prefs.backgroundColor.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val accentColor: StateFlow<String?> = prefs.accentColor.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val fontUri: StateFlow<String?> = prefs.fontUri.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val backgroundImageUri: StateFlow<String?> = prefs.backgroundImageUri.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val logoUri: StateFlow<String?> = prefs.logoUri.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setPrimaryColor(hex: String) = viewModelScope.launch { prefs.setPrimaryColor(hex) }
    fun setBackgroundColor(hex: String) = viewModelScope.launch { prefs.setBackgroundColor(hex) }
    fun setAccentColor(hex: String) = viewModelScope.launch { prefs.setAccentColor(hex) }
    fun setFontUri(uri: String) = viewModelScope.launch { prefs.setFontUri(uri) }
    fun setBackgroundImageUri(uri: String) = viewModelScope.launch { prefs.setBackgroundImageUri(uri) }
    fun setLogoUri(uri: String) = viewModelScope.launch { prefs.setLogoUri(uri) }
    fun resetTheme() = viewModelScope.launch { prefs.resetTheme() }
}
