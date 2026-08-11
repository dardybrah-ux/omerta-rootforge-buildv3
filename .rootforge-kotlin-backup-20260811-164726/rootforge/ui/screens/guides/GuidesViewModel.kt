package com.omerta.rootforge.ui.screens.guides

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omerta.rootforge.data.model.GuideItem
import com.omerta.rootforge.data.repository.GuideRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GuidesUiState(
    val guides: List<GuideItem> = emptyList(),
    val selectedCategory: String? = null,
    val expandedGuideId: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
)

/**
 * Same content as the original GuideRepository (it was genuinely good, real
 * instructional content) but now fetched live from the backend's editable
 * guides.json instead of being permanently compiled into the APK.
 */
@HiltViewModel
class GuidesViewModel @Inject constructor(private val repository: GuideRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(GuidesUiState())
    val uiState: StateFlow<GuidesUiState> = _uiState.asStateFlow()

    fun loadGuides(category: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, selectedCategory = category)
            repository.getGuides(category).fold(
                onSuccess = { guides -> _uiState.value = _uiState.value.copy(loading = false, guides = guides) },
                onFailure = { e -> _uiState.value = _uiState.value.copy(loading = false, error = e.message) },
            )
        }
    }

    fun toggleExpanded(guideId: String) {
        _uiState.value = _uiState.value.copy(
            expandedGuideId = if (_uiState.value.expandedGuideId == guideId) null else guideId
        )
    }
}
