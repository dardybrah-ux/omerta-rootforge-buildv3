package com.omerta.rootforge.ui.screens.otg

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omerta.rootforge.data.model.UsbDeviceInfo
import com.omerta.rootforge.data.repository.UsbRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OtgUiState(
    val usbHostSupported: Boolean = false,
    val devices: List<UsbDeviceInfo> = emptyList(),
    val scanning: Boolean = false,
)

/**
 * Replaces the original OtgViewModel.scanDevices, which appended 3 hardcoded fake
 * devices (sim_1000/1001/1002 — fake Samsung/Pixel/Qualcomm) to whatever the real
 * UsbManager returned, and faked "permission granted" for them with a delay().
 * This only ever shows what UsbRepository.getConnectedDevices() actually finds.
 */
@HiltViewModel
class OtgViewModel @Inject constructor(
    private val usbRepository: UsbRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OtgUiState())
    val uiState: StateFlow<OtgUiState> = _uiState.asStateFlow()

    fun scanDevices() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(scanning = true)
            val supported = usbRepository.isUsbHostSupported()
            val devices = usbRepository.getConnectedDevices()
            _uiState.value = _uiState.value.copy(usbHostSupported = supported, devices = devices, scanning = false)
        }
    }

    fun requestPermission(device: UsbDeviceInfo) {
        usbRepository.requestPermission(device)
    }
}
