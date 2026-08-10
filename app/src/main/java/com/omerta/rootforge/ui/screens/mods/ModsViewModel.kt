package com.omerta.rootforge.ui.screens.mods

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omerta.rootforge.data.model.ModItem
import com.omerta.rootforge.data.repository.ModRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModsUiState(
    val mods: List<ModItem> = emptyList(),
    val selectedCategory: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ModsViewModel @Inject constructor(private val repository: ModRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ModsUiState())
    val uiState: StateFlow<ModsUiState> = _uiState.asStateFlow()

    fun loadMods(category: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, selectedCategory = category)
            repository.getMods(category).fold(
                onSuccess = { mods -> _uiState.value = _uiState.value.copy(loading = false, mods = mods) },
                onFailure = { e -> _uiState.value = _uiState.value.copy(loading = false, error = e.message) },
            )
        }
    }
}
