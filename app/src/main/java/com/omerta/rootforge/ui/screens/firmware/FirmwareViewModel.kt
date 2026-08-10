package com.omerta.rootforge.ui.screens.firmware

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omerta.rootforge.data.model.FirmwareFile
import com.omerta.rootforge.data.model.FirmwareMatch
import com.omerta.rootforge.data.repository.FirmwareRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FirmwareUiState(
    val files: List<FirmwareFile> = emptyList(),
    val uploading: Boolean = false,
    val matches: List<FirmwareMatch> = emptyList(),
    val error: String? = null,
)

/**
 * Replaces FirmwareViewModel.uploadFirmware (0 delay() calls — a pure UI state flip
 * with no file I/O at all) and its extractFirmware (scripted fake progress). Upload
 * here performs a real streamed multipart request; matching queries the real device
 * model over adb and compares it against real uploaded firmware records.
 */
@HiltViewModel
class FirmwareViewModel @Inject constructor(private val repository: FirmwareRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(FirmwareUiState())
    val uiState: StateFlow<FirmwareUiState> = _uiState.asStateFlow()

    fun loadFirmware() {
        viewModelScope.launch {
            repository.listFirmware().fold(
                onSuccess = { files -> _uiState.value = _uiState.value.copy(files = files) },
                onFailure = { e -> _uiState.value = _uiState.value.copy(error = e.message) },
            )
        }
    }

    fun upload(uri: Uri, fileName: String, deviceModel: String?, androidVersion: String?, region: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(uploading = true, error = null)
            repository.uploadFirmware(uri, fileName, deviceModel, androidVersion, region).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(uploading = false)
                    loadFirmware()
                },
                onFailure = { e -> _uiState.value = _uiState.value.copy(uploading = false, error = e.message) },
            )
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            repository.deleteFirmware(id).onSuccess { loadFirmware() }
        }
    }

    fun autoMatch(serial: String) {
        viewModelScope.launch {
            repository.autoMatch(serial).onSuccess { matches -> _uiState.value = _uiState.value.copy(matches = matches) }
        }
    }
}
