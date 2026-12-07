package com.tufdora.libretaoffline.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tufdora.libretaoffline.data.LibretaRepository
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.navigation.NO_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Estados posibles del detalle de una ficha y su historial 1:N.
 */
sealed interface FichaDetailUiState {
    data object Loading : FichaDetailUiState
    data object NotFound : FichaDetailUiState
    data class Success(val detail: FichaDetail) : FichaDetailUiState
}

/**
 * ViewModel de detalle de ficha que observa la relación 1:N y gestiona borrados.
 */
@HiltViewModel
class FichaDetailViewModel @Inject constructor(
    private val repository: LibretaRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val fichaId: Long = savedStateHandle.get<Long>(ARG_FICHA_ID) ?: NO_ID

    private val _isFichaDeleted = MutableStateFlow(false)
    val isFichaDeleted: StateFlow<Boolean> = _isFichaDeleted.asStateFlow()

    val uiState: StateFlow<FichaDetailUiState> = if (fichaId == NO_ID) {
        flowOf(FichaDetailUiState.NotFound)
    } else {
        repository.observeFichaDetail(fichaId).map { detail ->
            if (detail == null) {
                FichaDetailUiState.NotFound
            } else {
                FichaDetailUiState.Success(detail)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FichaDetailUiState.Loading,
    )

    fun deleteFicha() {
        if (fichaId == NO_ID) return
        viewModelScope.launch {
            repository.deleteFicha(fichaId)
            _isFichaDeleted.value = true
        }
    }

    fun deleteRegistro(registroId: Long) {
        viewModelScope.launch {
            repository.deleteRegistro(registroId)
        }
    }

    companion object {
        const val ARG_FICHA_ID = "fichaId"
    }
}
