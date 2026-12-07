package com.tufdora.libretaoffline.ui.fichaform

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tufdora.libretaoffline.data.LibretaRepository
import com.tufdora.libretaoffline.navigation.NO_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Estado de UI inmutable del formulario reutilizable de alta/edición de ficha.
 */
data class FichaFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val isTargetMissing: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val titleError: String? = null,
    val isFormValid: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * ViewModel del formulario de ficha con borrador persistido en [SavedStateHandle] ante Process Death.
 */
@HiltViewModel
class FichaFormViewModel @Inject constructor(
    private val repository: LibretaRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val fichaId: Long = savedStateHandle.get<Long>(ARG_FICHA_ID) ?: NO_ID
    private val isEditing: Boolean = fichaId != NO_ID

    private var titleTouched: Boolean = false

    private val _uiState = MutableStateFlow(
        FichaFormUiState(
            isEditing = isEditing,
            isLoading = true,
        ),
    )
    val uiState: StateFlow<FichaFormUiState> = _uiState.asStateFlow()

    init {
        initializeDraft()
    }

    private fun initializeDraft() {
        val alreadyInitialized = savedStateHandle.get<Boolean>(KEY_DRAFT_INITIALIZED) == true
        if (alreadyInitialized) {
            val draftTitle = savedStateHandle.get<String>(KEY_DRAFT_TITLE).orEmpty()
            val draftSubtitle = savedStateHandle.get<String>(KEY_DRAFT_SUBTITLE).orEmpty()
            _uiState.update {
                buildState(
                    base = it,
                    title = draftTitle,
                    subtitle = draftSubtitle,
                    isLoading = false,
                )
            }
            return
        }

        if (!isEditing) {
            savedStateHandle[KEY_DRAFT_TITLE] = ""
            savedStateHandle[KEY_DRAFT_SUBTITLE] = ""
            savedStateHandle[KEY_DRAFT_INITIALIZED] = true
            _uiState.update {
                buildState(
                    base = it,
                    title = "",
                    subtitle = "",
                    isLoading = false,
                )
            }
            return
        }

        viewModelScope.launch {
            val existing = repository.getFicha(fichaId)
            if (existing == null) {
                _uiState.update { it.copy(isLoading = false, isTargetMissing = true) }
            } else {
                savedStateHandle[KEY_DRAFT_TITLE] = existing.title
                savedStateHandle[KEY_DRAFT_SUBTITLE] = existing.subtitle
                savedStateHandle[KEY_DRAFT_INITIALIZED] = true
                _uiState.update {
                    buildState(
                        base = it,
                        title = existing.title,
                        subtitle = existing.subtitle,
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun onTitleChange(newTitle: String) {
        titleTouched = true
        savedStateHandle[KEY_DRAFT_TITLE] = newTitle
        _uiState.update {
            buildState(
                base = it.copy(errorMessage = null),
                title = newTitle,
                subtitle = it.subtitle,
            )
        }
    }

    fun onSubtitleChange(newSubtitle: String) {
        savedStateHandle[KEY_DRAFT_SUBTITLE] = newSubtitle
        _uiState.update {
            buildState(
                base = it.copy(errorMessage = null),
                title = it.title,
                subtitle = newSubtitle,
            )
        }
    }

    fun onSaveClick() {
        val snapshot = _uiState.value
        if (snapshot.isSaving || snapshot.isSaved || snapshot.isTargetMissing) return

        titleTouched = true
        val validated = buildState(snapshot, snapshot.title, snapshot.subtitle)
        if (!validated.isFormValid) {
            _uiState.value = validated
            return
        }

        _uiState.value = validated.copy(isSaving = true, errorMessage = null)
        viewModelScope.launch {
            try {
                repository.saveFicha(
                    fichaId = if (isEditing) fichaId else null,
                    title = validated.title,
                    subtitle = validated.subtitle,
                )
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.message ?: "No se pudo guardar la ficha",
                    )
                }
            }
        }
    }

    private fun buildState(
        base: FichaFormUiState,
        title: String,
        subtitle: String,
        isLoading: Boolean = base.isLoading,
    ): FichaFormUiState {
        val isTitleValid = title.trim().length >= MIN_TITLE_LENGTH
        val titleError = if (titleTouched && !isTitleValid) {
            "Ingresá un título de al menos $MIN_TITLE_LENGTH caracteres"
        } else {
            null
        }
        return base.copy(
            isLoading = isLoading,
            title = title,
            subtitle = subtitle,
            titleError = titleError,
            isFormValid = isTitleValid,
        )
    }

    companion object {
        const val ARG_FICHA_ID = "fichaId"
        const val KEY_DRAFT_TITLE = "draft_ficha_title"
        const val KEY_DRAFT_SUBTITLE = "draft_ficha_subtitle"
        const val KEY_DRAFT_INITIALIZED = "draft_ficha_initialized"
        private const val MIN_TITLE_LENGTH = 2
    }
}
