package com.tufdora.libretaoffline.ui.registroform

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tufdora.libretaoffline.data.LibretaRepository
import com.tufdora.libretaoffline.data.media.PhotoStorage
import com.tufdora.libretaoffline.model.RegistroCategory
import com.tufdora.libretaoffline.navigation.NO_ID
import com.tufdora.libretaoffline.util.AmountParseResult
import com.tufdora.libretaoffline.util.LibretaDateTime
import com.tufdora.libretaoffline.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Estado de UI inmutable del formulario reutilizable de alta/edición de registro.
 */
data class RegistroFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val isTargetMissing: Boolean = false,
    val title: String = "",
    val amountInput: String = "",
    val observation: String = "",
    val occurredAtEpochMillis: Long = 0L,
    val dateDisplay: String = "",
    val timeDisplay: String = "",
    val selectedDateUtcMillis: Long = 0L,
    val selectedHour: Int = 10,
    val selectedMinute: Int = 0,
    val category: String = RegistroCategory.DEFAULT_LABEL,
    val photoPath: String? = null,
    val photoFilePath: String? = null,
    val isImportingPhoto: Boolean = false,
    val photoError: String? = null,
    val titleError: String? = null,
    val amountError: String? = null,
    val isFormValid: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * ViewModel del formulario de registro hijo con borrador y foto temporal en [SavedStateHandle].
 */
@HiltViewModel
class RegistroFormViewModel @Inject constructor(
    private val repository: LibretaRepository,
    private val photoStorage: PhotoStorage,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val fichaId: Long = savedStateHandle.get<Long>(ARG_FICHA_ID) ?: NO_ID
    val registroId: Long = savedStateHandle.get<Long>(ARG_REGISTRO_ID) ?: NO_ID
    private val isEditing: Boolean = registroId != NO_ID

    private var titleTouched: Boolean = false
    private var amountTouched: Boolean = false

    private val _uiState = MutableStateFlow(
        RegistroFormUiState(
            isEditing = isEditing,
            isLoading = true,
        ),
    )
    val uiState: StateFlow<RegistroFormUiState> = _uiState.asStateFlow()

    init {
        initializeDraft()
    }

    private fun initializeDraft() {
        if (fichaId == NO_ID) {
            _uiState.update { it.copy(isLoading = false, isTargetMissing = true) }
            return
        }

        val alreadyInitialized = savedStateHandle.get<Boolean>(KEY_DRAFT_INITIALIZED) == true
        if (alreadyInitialized) {
            val draftTitle = savedStateHandle.get<String>(KEY_DRAFT_TITLE).orEmpty()
            val draftAmount = savedStateHandle.get<String>(KEY_DRAFT_AMOUNT).orEmpty()
            val draftObservation = savedStateHandle.get<String>(KEY_DRAFT_OBSERVATION).orEmpty()
            val draftOccurredAt = savedStateHandle.get<Long>(KEY_DRAFT_OCCURRED_AT)
                ?: System.currentTimeMillis()
            val draftCategory = savedStateHandle.get<String>(KEY_DRAFT_CATEGORY)
                ?: RegistroCategory.DEFAULT_LABEL
            val draftPhotoPath = savedStateHandle.get<String>(KEY_DRAFT_PHOTO_PATH)

            _uiState.update {
                buildState(
                    base = it,
                    title = draftTitle,
                    amountInput = draftAmount,
                    observation = draftObservation,
                    occurredAtEpochMillis = draftOccurredAt,
                    category = draftCategory,
                    photoPath = draftPhotoPath,
                    isLoading = false,
                )
            }
            return
        }

        viewModelScope.launch {
            if (!isEditing) {
                val parent = repository.getFicha(fichaId)
                if (parent == null) {
                    _uiState.update { it.copy(isLoading = false, isTargetMissing = true) }
                    return@launch
                }

                val now = System.currentTimeMillis()
                persistDraftToSavedState(
                    title = "",
                    amountInput = "",
                    observation = "",
                    occurredAtEpochMillis = now,
                    category = RegistroCategory.DEFAULT_LABEL,
                    photoPath = null,
                    originalPhotoPath = null,
                )
                _uiState.update {
                    buildState(
                        base = it,
                        title = "",
                        amountInput = "",
                        observation = "",
                        occurredAtEpochMillis = now,
                        category = RegistroCategory.DEFAULT_LABEL,
                        photoPath = null,
                        isLoading = false,
                    )
                }
            } else {
                val existing = repository.getRegistro(registroId)
                if (existing == null || existing.fichaId != fichaId) {
                    _uiState.update { it.copy(isLoading = false, isTargetMissing = true) }
                    return@launch
                }

                val initialAmount = existing.amountCents
                    ?.let(MoneyFormatter::formatCentsForInput)
                    .orEmpty()
                persistDraftToSavedState(
                    title = existing.title,
                    amountInput = initialAmount,
                    observation = existing.observation,
                    occurredAtEpochMillis = existing.occurredAtEpochMillis,
                    category = existing.category,
                    photoPath = existing.photoPath,
                    originalPhotoPath = existing.photoPath,
                )
                _uiState.update {
                    buildState(
                        base = it,
                        title = existing.title,
                        amountInput = initialAmount,
                        observation = existing.observation,
                        occurredAtEpochMillis = existing.occurredAtEpochMillis,
                        category = existing.category,
                        photoPath = existing.photoPath,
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
                amountInput = it.amountInput,
                observation = it.observation,
                occurredAtEpochMillis = it.occurredAtEpochMillis,
                category = it.category,
                photoPath = it.photoPath,
            )
        }
    }

    fun onAmountChange(newAmount: String) {
        amountTouched = true
        savedStateHandle[KEY_DRAFT_AMOUNT] = newAmount
        _uiState.update {
            buildState(
                base = it.copy(errorMessage = null),
                title = it.title,
                amountInput = newAmount,
                observation = it.observation,
                occurredAtEpochMillis = it.occurredAtEpochMillis,
                category = it.category,
                photoPath = it.photoPath,
            )
        }
    }

    fun onObservationChange(newObservation: String) {
        savedStateHandle[KEY_DRAFT_OBSERVATION] = newObservation
        _uiState.update {
            buildState(
                base = it.copy(errorMessage = null),
                title = it.title,
                amountInput = it.amountInput,
                observation = newObservation,
                occurredAtEpochMillis = it.occurredAtEpochMillis,
                category = it.category,
                photoPath = it.photoPath,
            )
        }
    }

    fun onCategoryChange(newCategory: String) {
        val normalized = RegistroCategory.fromLabel(newCategory).label
        savedStateHandle[KEY_DRAFT_CATEGORY] = normalized
        _uiState.update {
            buildState(
                base = it.copy(errorMessage = null),
                title = it.title,
                amountInput = it.amountInput,
                observation = it.observation,
                occurredAtEpochMillis = it.occurredAtEpochMillis,
                category = normalized,
                photoPath = it.photoPath,
            )
        }
    }

    fun onDateSelected(utcDateMillis: Long) {
        val current = _uiState.value
        val (hour, minute) = LibretaDateTime.extractHourMinute(current.occurredAtEpochMillis)
        val updatedMillis = LibretaDateTime.combineUtcDateAndTime(utcDateMillis, hour, minute)
        savedStateHandle[KEY_DRAFT_OCCURRED_AT] = updatedMillis
        _uiState.update {
            buildState(
                base = it.copy(errorMessage = null),
                title = it.title,
                amountInput = it.amountInput,
                observation = it.observation,
                occurredAtEpochMillis = updatedMillis,
                category = it.category,
                photoPath = it.photoPath,
            )
        }
    }

    fun onTimeSelected(hour: Int, minute: Int) {
        val current = _uiState.value
        val utcDateMillis = LibretaDateTime.toUtcDatePickerMillis(current.occurredAtEpochMillis)
        val updatedMillis = LibretaDateTime.combineUtcDateAndTime(utcDateMillis, hour, minute)
        savedStateHandle[KEY_DRAFT_OCCURRED_AT] = updatedMillis
        _uiState.update {
            buildState(
                base = it.copy(errorMessage = null),
                title = it.title,
                amountInput = it.amountInput,
                observation = it.observation,
                occurredAtEpochMillis = updatedMillis,
                category = it.category,
                photoPath = it.photoPath,
            )
        }
    }

    fun onGalleryPhotoPicked(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        if (_uiState.value.isImportingPhoto) return

        _uiState.update { it.copy(isImportingPhoto = true, photoError = null) }
        viewModelScope.launch {
            try {
                val importedPath = photoStorage.importFromContentUri(uriString)
                replaceDraftPhoto(importedPath)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isImportingPhoto = false,
                        photoError = e.message ?: "No se pudo copiar la foto seleccionada.",
                    )
                }
            }
        }
    }

    fun prepareCameraCapture(): String? {
        cleanupPendingCameraFile()
        return try {
            val target = photoStorage.createCameraCaptureTarget()
            savedStateHandle[KEY_PENDING_CAMERA_PATH] = target.relativePath
            _uiState.update { it.copy(photoError = null) }
            target.contentUriString
        } catch (_: Exception) {
            _uiState.update { it.copy(photoError = "No se pudo preparar la captura de cámara.") }
            null
        }
    }

    fun onCameraCaptureResult(success: Boolean) {
        val pendingPath = savedStateHandle.get<String>(KEY_PENDING_CAMERA_PATH)
        savedStateHandle[KEY_PENDING_CAMERA_PATH] = null
        if (pendingPath.isNullOrBlank()) return

        if (success && photoStorage.resolveFile(pendingPath) != null) {
            replaceDraftPhoto(pendingPath)
        } else {
            photoStorage.deletePhoto(pendingPath)
            if (success) {
                _uiState.update { it.copy(photoError = "La foto capturada está vacía.") }
            }
        }
    }

    fun onCameraLaunchFailed() {
        cleanupPendingCameraFile()
        _uiState.update { it.copy(photoError = "No encontramos una app de cámara disponible.") }
    }

    fun onRemovePhotoClick() {
        val currentPath = _uiState.value.photoPath
        val originalPath = savedStateHandle.get<String>(KEY_ORIGINAL_PHOTO_PATH)
        if (currentPath != null && currentPath != originalPath) {
            photoStorage.deletePhoto(currentPath)
        }
        savedStateHandle[KEY_DRAFT_PHOTO_PATH] = null
        _uiState.update {
            it.copy(
                photoPath = null,
                photoFilePath = null,
                photoError = null,
            )
        }
    }

    fun onSaveClick() {
        val snapshot = _uiState.value
        if (snapshot.isSaving || snapshot.isSaved || snapshot.isTargetMissing || snapshot.isImportingPhoto) {
            return
        }

        titleTouched = true
        amountTouched = true
        val validated = buildState(
            base = snapshot,
            title = snapshot.title,
            amountInput = snapshot.amountInput,
            observation = snapshot.observation,
            occurredAtEpochMillis = snapshot.occurredAtEpochMillis,
            category = snapshot.category,
            photoPath = snapshot.photoPath,
        )
        if (!validated.isFormValid) {
            _uiState.value = validated
            return
        }

        val amountCents = when (val parsed = MoneyFormatter.parseToCents(validated.amountInput)) {
            AmountParseResult.Empty -> null
            is AmountParseResult.Valid -> parsed.cents
            AmountParseResult.Invalid -> return
        }

        _uiState.value = validated.copy(isSaving = true, errorMessage = null)
        viewModelScope.launch {
            try {
                repository.saveRegistro(
                    registroId = if (isEditing) registroId else null,
                    fichaId = fichaId,
                    title = validated.title,
                    amountCents = amountCents,
                    observation = validated.observation,
                    occurredAtEpochMillis = validated.occurredAtEpochMillis,
                    photoPath = validated.photoPath,
                    category = validated.category,
                )
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.message ?: "No se pudo guardar el registro",
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (!_uiState.value.isSaved) {
            cleanupPendingCameraFile()
            val currentPath = _uiState.value.photoPath
            val originalPath = savedStateHandle.get<String>(KEY_ORIGINAL_PHOTO_PATH)
            if (currentPath != null && currentPath != originalPath) {
                photoStorage.deletePhoto(currentPath)
            }
        }
    }

    private fun replaceDraftPhoto(newRelativePath: String) {
        val previousPath = _uiState.value.photoPath
        val originalPath = savedStateHandle.get<String>(KEY_ORIGINAL_PHOTO_PATH)
        if (previousPath != null && previousPath != originalPath && previousPath != newRelativePath) {
            photoStorage.deletePhoto(previousPath)
        }
        savedStateHandle[KEY_DRAFT_PHOTO_PATH] = newRelativePath
        val resolvedFilePath = photoStorage.resolveFile(newRelativePath)?.absolutePath
        _uiState.update {
            it.copy(
                photoPath = newRelativePath,
                photoFilePath = resolvedFilePath,
                isImportingPhoto = false,
                photoError = null,
            )
        }
    }

    private fun cleanupPendingCameraFile() {
        val pendingPath = savedStateHandle.get<String>(KEY_PENDING_CAMERA_PATH)
        savedStateHandle[KEY_PENDING_CAMERA_PATH] = null
        if (pendingPath.isNullOrBlank()) return
        val currentDraft = _uiState.value.photoPath
        val originalPath = savedStateHandle.get<String>(KEY_ORIGINAL_PHOTO_PATH)
        if (pendingPath != currentDraft && pendingPath != originalPath) {
            photoStorage.deletePhoto(pendingPath)
        }
    }

    private fun persistDraftToSavedState(
        title: String,
        amountInput: String,
        observation: String,
        occurredAtEpochMillis: Long,
        category: String,
        photoPath: String?,
        originalPhotoPath: String?,
    ) {
        savedStateHandle[KEY_DRAFT_TITLE] = title
        savedStateHandle[KEY_DRAFT_AMOUNT] = amountInput
        savedStateHandle[KEY_DRAFT_OBSERVATION] = observation
        savedStateHandle[KEY_DRAFT_OCCURRED_AT] = occurredAtEpochMillis
        savedStateHandle[KEY_DRAFT_CATEGORY] = category
        savedStateHandle[KEY_DRAFT_PHOTO_PATH] = photoPath
        savedStateHandle[KEY_ORIGINAL_PHOTO_PATH] = originalPhotoPath
        savedStateHandle[KEY_DRAFT_INITIALIZED] = true
    }

    private fun buildState(
        base: RegistroFormUiState,
        title: String,
        amountInput: String,
        observation: String,
        occurredAtEpochMillis: Long,
        category: String,
        photoPath: String?,
        isLoading: Boolean = base.isLoading,
    ): RegistroFormUiState {
        val isTitleValid = title.trim().length >= MIN_TITLE_LENGTH
        val titleError = if (titleTouched && !isTitleValid) {
            "Ingresá un concepto de al menos $MIN_TITLE_LENGTH caracteres"
        } else {
            null
        }

        val amountResult = MoneyFormatter.parseToCents(amountInput)
        val isAmountValid = amountResult !is AmountParseResult.Invalid
        val amountError = if (amountTouched && !isAmountValid) {
            "Ingresá un monto válido (ej. 1500 o 1500,50)"
        } else {
            null
        }

        val (hour, minute) = LibretaDateTime.extractHourMinute(occurredAtEpochMillis)
        val resolvedFilePath = photoPath?.let { photoStorage.resolveFile(it)?.absolutePath }

        return base.copy(
            isLoading = isLoading,
            title = title,
            amountInput = amountInput,
            observation = observation,
            occurredAtEpochMillis = occurredAtEpochMillis,
            dateDisplay = LibretaDateTime.formatDate(occurredAtEpochMillis),
            timeDisplay = LibretaDateTime.formatTime(occurredAtEpochMillis),
            selectedDateUtcMillis = LibretaDateTime.toUtcDatePickerMillis(occurredAtEpochMillis),
            selectedHour = hour,
            selectedMinute = minute,
            category = category,
            photoPath = photoPath,
            photoFilePath = resolvedFilePath,
            titleError = titleError,
            amountError = amountError,
            isFormValid = isTitleValid && isAmountValid,
        )
    }

    companion object {
        const val ARG_FICHA_ID = "fichaId"
        const val ARG_REGISTRO_ID = "registroId"
        const val KEY_DRAFT_TITLE = "draft_registro_title"
        const val KEY_DRAFT_AMOUNT = "draft_registro_amount"
        const val KEY_DRAFT_OBSERVATION = "draft_registro_observation"
        const val KEY_DRAFT_OCCURRED_AT = "draft_registro_occurred_at"
        const val KEY_DRAFT_CATEGORY = "draft_registro_category"
        const val KEY_DRAFT_PHOTO_PATH = "draft_registro_photo_path"
        const val KEY_ORIGINAL_PHOTO_PATH = "draft_registro_original_photo_path"
        const val KEY_PENDING_CAMERA_PATH = "draft_registro_pending_camera_path"
        const val KEY_DRAFT_INITIALIZED = "draft_registro_initialized"
        private const val MIN_TITLE_LENGTH = 2
    }
}
