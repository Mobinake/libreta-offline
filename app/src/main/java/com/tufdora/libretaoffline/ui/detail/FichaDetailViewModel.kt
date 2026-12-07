package com.tufdora.libretaoffline.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tufdora.libretaoffline.data.LibretaRepository
import com.tufdora.libretaoffline.data.media.PhotoStorage
import com.tufdora.libretaoffline.data.pdf.PdfExportResult
import com.tufdora.libretaoffline.data.pdf.PdfExporter
import com.tufdora.libretaoffline.data.reminder.ReminderScheduler
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.navigation.NO_ID
import com.tufdora.libretaoffline.util.ReminderDelayOption
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Estados posibles del detalle de una ficha y su historial 1:N.
 */
sealed interface FichaDetailUiState {
    data object Loading : FichaDetailUiState
    data object NotFound : FichaDetailUiState
    data class Success(
        val detail: FichaDetail,
        val photoFilePaths: Map<Long, String> = emptyMap(),
    ) : FichaDetailUiState
}

/**
 * Estado transitorio de generación y entrega de comprobantes PDF.
 */
data class PdfExportUiState(
    val isExporting: Boolean = false,
    val exportedPdf: PdfExportResult? = null,
    val errorMessage: String? = null,
)

/**
 * ViewModel de detalle de ficha que observa la relación 1:N, resuelve fotos, exporta PDFs
 * y gestiona recordatorios programados vía [ReminderScheduler].
 */
@HiltViewModel
class FichaDetailViewModel @Inject constructor(
    private val repository: LibretaRepository,
    private val photoStorage: PhotoStorage,
    private val pdfExporter: PdfExporter,
    private val reminderScheduler: ReminderScheduler,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val fichaId: Long = savedStateHandle.get<Long>(ARG_FICHA_ID) ?: NO_ID

    private val _isFichaDeleted = MutableStateFlow(false)
    val isFichaDeleted: StateFlow<Boolean> = _isFichaDeleted.asStateFlow()

    private val _pdfExportState = MutableStateFlow(PdfExportUiState())
    val pdfExportState: StateFlow<PdfExportUiState> = _pdfExportState.asStateFlow()

    private val _reminderMessage = MutableStateFlow<String?>(null)
    val reminderMessage: StateFlow<String?> = _reminderMessage.asStateFlow()

    val isReminderScheduled: StateFlow<Boolean> = if (fichaId == NO_ID) {
        flowOf(false)
    } else {
        reminderScheduler.observeFichaReminder(fichaId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    val uiState: StateFlow<FichaDetailUiState> = if (fichaId == NO_ID) {
        flowOf(FichaDetailUiState.NotFound)
    } else {
        repository.observeFichaDetail(fichaId).map { detail ->
            if (detail == null) {
                FichaDetailUiState.NotFound
            } else {
                val resolvedPhotos = buildMap {
                    detail.registros.forEach { registro ->
                        val resolved = photoStorage.resolveFile(registro.photoPath)?.absolutePath
                        if (resolved != null) {
                            put(registro.id, resolved)
                        }
                    }
                }
                FichaDetailUiState.Success(
                    detail = detail,
                    photoFilePaths = resolvedPhotos,
                )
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
            reminderScheduler.cancelFichaReminder(fichaId)
            repository.deleteFicha(fichaId)
            _isFichaDeleted.value = true
        }
    }

    fun deleteRegistro(registroId: Long) {
        viewModelScope.launch {
            repository.deleteRegistro(registroId)
        }
    }

    fun scheduleReminder(option: ReminderDelayOption, note: String) {
        val detail = (uiState.value as? FichaDetailUiState.Success)?.detail ?: return
        reminderScheduler.scheduleFichaReminder(
            fichaId = fichaId,
            fichaTitle = detail.ficha.title,
            delaySeconds = option.delaySeconds,
            note = note,
        )
        _reminderMessage.value = "Recordatorio programado (${option.label.lowercase()})."
    }

    fun cancelReminder() {
        if (fichaId == NO_ID) return
        reminderScheduler.cancelFichaReminder(fichaId)
        _reminderMessage.value = "Recordatorio cancelado."
    }

    fun onConsumeReminderMessage() {
        _reminderMessage.value = null
    }

    fun onExportFichaPdfClick() {
        val detail = (uiState.value as? FichaDetailUiState.Success)?.detail ?: return
        if (_pdfExportState.value.isExporting) return

        _pdfExportState.update { it.copy(isExporting = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val result = pdfExporter.exportFichaPdf(detail)
                _pdfExportState.update {
                    it.copy(isExporting = false, exportedPdf = result)
                }
            } catch (e: Exception) {
                _pdfExportState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = e.message ?: "No se pudo generar el PDF de la ficha.",
                    )
                }
            }
        }
    }

    fun onExportRegistroPdfClick(registroId: Long) {
        val detail = (uiState.value as? FichaDetailUiState.Success)?.detail ?: return
        val registro = detail.registros.firstOrNull { it.id == registroId } ?: return
        if (_pdfExportState.value.isExporting) return

        _pdfExportState.update { it.copy(isExporting = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val result = pdfExporter.exportRegistroPdf(detail.ficha, registro)
                _pdfExportState.update {
                    it.copy(isExporting = false, exportedPdf = result)
                }
            } catch (e: Exception) {
                _pdfExportState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = e.message ?: "No se pudo generar el comprobante PDF.",
                    )
                }
            }
        }
    }

    fun onDismissExportedPdf() {
        _pdfExportState.update { it.copy(exportedPdf = null) }
    }

    fun onConsumeExportError() {
        _pdfExportState.update { it.copy(errorMessage = null) }
    }

    companion object {
        const val ARG_FICHA_ID = "fichaId"
    }
}
