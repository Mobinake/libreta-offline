package com.tufdora.libretaoffline.ui.fichas

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tufdora.libretaoffline.data.LibretaRepository
import com.tufdora.libretaoffline.model.FichaSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Estado de UI inmutable para la pantalla principal de fichas.
 */
data class FichasListUiState(
    val query: String = "",
    val summaries: List<FichaSummary> = emptyList(),
    val isLoading: Boolean = true,
)

/**
 * ViewModel del listado maestro de fichas con búsqueda reactiva respaldada en [SavedStateHandle].
 */
@HiltViewModel
class FichasListViewModel @Inject constructor(
    private val repository: LibretaRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val queryFlow: StateFlow<String> =
        savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, "")

    @OptIn(ExperimentalCoroutinesApi::class)
    private val summariesFlow = queryFlow.flatMapLatest { query ->
        repository.observeFichaSummaries(query)
    }

    val uiState: StateFlow<FichasListUiState> = combine(
        queryFlow,
        summariesFlow,
    ) { query, summaries ->
        FichasListUiState(
            query = query,
            summaries = summaries,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FichasListUiState(
            query = savedStateHandle[KEY_SEARCH_QUERY] ?: "",
            isLoading = true,
        ),
    )

    fun onQueryChange(newQuery: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = newQuery
    }

    fun onClearQuery() {
        savedStateHandle[KEY_SEARCH_QUERY] = ""
    }

    companion object {
        const val KEY_SEARCH_QUERY = "search_query"
    }
}
