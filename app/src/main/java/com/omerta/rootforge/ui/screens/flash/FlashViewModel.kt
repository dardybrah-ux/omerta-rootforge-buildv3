package com.omerta.rootforge.ui.screens.flash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omerta.rootforge.data.model.*
import com.omerta.rootforge.data.repository.DeviceRepository
import com.omerta.rootforge.data.repository.FirmwareRepository
import com.omerta.rootforge.data.repository.FlashRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FlashUiState(
    val tools: List<FlashTool> = emptyList(),
    val selectedTool: FlashTool? = null,
    val slots: List<FlashSlot> = emptyList(),
    val selectedSlot: FlashSlot? = null,
    val devices: List<DeviceInfo> = emptyList(),
    val selectedSerial: String? = null,
    val firmwareFiles: List<FirmwareFile> = emptyList(),
    val selectedFirmwareId: String? = null,
    val consoleLines: List<String> = emptyList(),
    val activeJob: FlashJob? = null,
    val running: Boolean = false,
    val error: String? = null,
)

/**
 * Replaces FlashViewModel.startFlash, which fired a scripted sequence of
 * delay(200..800ms) + hardcoded console lines that always ended in success
 * regardless of what tool/device/firmware was "selected." Every line in
 * consoleLines here comes from the backend's live WebSocket stream of the
 * actual subprocess it's running.
 */
@HiltViewModel
class FlashViewModel @Inject constructor(
    private val flashRepository: FlashRepository,
    private val deviceRepository: DeviceRepository,
    private val firmwareRepository: FirmwareRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlashUiState())
    val uiState: StateFlow<FlashUiState> = _uiState.asStateFlow()

    fun loadInitialData() {
        viewModelScope.launch {
            flashRepository.listTools().onSuccess { tools -> _uiState.value = _uiState.value.copy(tools = tools) }
            deviceRepository.listDevices().onSuccess { resp ->
                _uiState.value = _uiState.value.copy(
                    devices = resp.devices,
                    selectedSerial = _uiState.value.selectedSerial ?: resp.devices.firstOrNull()?.serial,
                )
            }
            firmwareRepository.listFirmware().onSuccess { files ->
                _uiState.value = _uiState.value.copy(firmwareFiles = files)
            }
        }
    }

    fun selectTool(tool: FlashTool) {
        _uiState.value = _uiState.value.copy(selectedTool = tool, selectedSlot = null, slots = emptyList())
        viewModelScope.launch {
            flashRepository.listSlots(tool.tool_type.name).onSuccess { slots ->
                _uiState.value = _uiState.value.copy(slots = slots)
            }
        }
    }

    fun selectSlot(slot: FlashSlot) { _uiState.value = _uiState.value.copy(selectedSlot = slot) }
    fun selectDevice(serial: String) { _uiState.value = _uiState.value.copy(selectedSerial = serial) }
    fun selectFirmware(id: String) { _uiState.value = _uiState.value.copy(selectedFirmwareId = id) }

    fun startFlash() {
        val state = _uiState.value
        val tool = state.selectedTool ?: return
        val slot = state.selectedSlot ?: return
        val serial = state.selectedSerial ?: return
        val firmwareId = state.selectedFirmwareId ?: return

        viewModelScope.launch {
            _uiState.value = state.copy(running = true, consoleLines = emptyList(), error = null)
            val req = FlashJobRequest(serial = serial, tool = tool.tool_type, slot = slot.id, firmware_id = firmwareId)
            flashRepository.startFlash(req).fold(
                onSuccess = { job ->
                    _uiState.value = _uiState.value.copy(activeJob = job)
                    val stream = flashRepository.consoleStream(job.id)
                    stream.collect { line ->
                        _uiState.value = _uiState.value.copy(consoleLines = _uiState.value.consoleLines + line)
                        if (line == "[done]") {
                            flashRepository.getJob(job.id).onSuccess { updated ->
                                _uiState.value = _uiState.value.copy(activeJob = updated, running = false)
                            }
                        }
                    }
                },
                onFailure = { e -> _uiState.value = _uiState.value.copy(running = false, error = e.message) },
            )
        }
    }
}
