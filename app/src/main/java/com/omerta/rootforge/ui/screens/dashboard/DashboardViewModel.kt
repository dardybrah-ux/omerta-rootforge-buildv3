package com.omerta.rootforge.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omerta.rootforge.data.model.DeviceInfo
import com.omerta.rootforge.data.model.RootCheckResult
import com.omerta.rootforge.data.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val loading: Boolean = false,
    val backendReachable: Boolean? = null,
    val devices: List<DeviceInfo> = emptyList(),
    val selectedSerial: String? = null,
    val rootCheck: RootCheckResult? = null,
    val error: String? = null,
)

/**
 * Replaces the original DashboardViewModel.runRootCheck, whose 18 delay() calls
 * produced a canned "device status" every single time regardless of the connected
 * device. Every field here comes from a real adb shell command run against the
 * real selected device by the backend.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(private val deviceRepository: DeviceRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    fun refreshDevices() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            val reachable = deviceRepository.isBackendReachable()
            if (!reachable) {
                _uiState.value = _uiState.value.copy(loading = false, backendReachable = false)
                return@launch
            }
            deviceRepository.listDevices().fold(
                onSuccess = { resp ->
                    _uiState.value = _uiState.value.copy(
                        loading = false, backendReachable = true, devices = resp.devices,
                        selectedSerial = _uiState.value.selectedSerial ?: resp.devices.firstOrNull()?.serial,
                    )
                },
                onFailure = { e ->
                    _uiState.value = _uiState.value.copy(loading = false, backendReachable = true, error = e.message)
                },
            )
        }
    }

    fun selectDevice(serial: String) {
        _uiState.value = _uiState.value.copy(selectedSerial = serial, rootCheck = null)
    }

    fun runRootCheck() {
        val serial = _uiState.value.selectedSerial ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            deviceRepository.rootCheck(serial).fold(
                onSuccess = { result -> _uiState.value = _uiState.value.copy(loading = false, rootCheck = result) },
                onFailure = { e -> _uiState.value = _uiState.value.copy(loading = false, error = e.message) },
            )
        }
    }
}
