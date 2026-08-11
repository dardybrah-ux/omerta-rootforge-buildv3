package com.omerta.rootforge.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omerta.rootforge.data.network.BackendPreferences
import com.omerta.rootforge.data.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val baseUrl: String = "",
    val apiToken: String = "",
    val testing: Boolean = false,
    val reachable: Boolean? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: BackendPreferences,
    private val deviceRepository: DeviceRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = SettingsUiState(baseUrl = prefs.baseUrl.first(), apiToken = prefs.apiToken.first())
        }
    }

    fun updateBaseUrl(url: String) {
        _uiState.value = _uiState.value.copy(baseUrl = url, reachable = null)
    }

    fun updateToken(token: String) {
        _uiState.value = _uiState.value.copy(apiToken = token, reachable = null)
    }

    fun saveAndTest() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(testing = true)
            prefs.setBaseUrl(_uiState.value.baseUrl)
            prefs.setApiToken(_uiState.value.apiToken)
            val reachable = deviceRepository.isBackendReachable()
            _uiState.value = _uiState.value.copy(testing = false, reachable = reachable)
        }
    }
}
