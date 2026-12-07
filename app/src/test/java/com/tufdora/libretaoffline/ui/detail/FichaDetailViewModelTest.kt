package com.tufdora.libretaoffline.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.tufdora.libretaoffline.MainDispatcherRule
import com.tufdora.libretaoffline.data.FakeLibretaRepository
import com.tufdora.libretaoffline.data.FakePdfExporter
import com.tufdora.libretaoffline.data.FakePhotoStorage
import com.tufdora.libretaoffline.data.FakeReminderScheduler
import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.Registro
import com.tufdora.libretaoffline.util.ReminderDelayOption
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FichaDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun uiState_emitsOrderedRegistrosResolvesPhotosAndCascadesDeleteWithReminderCancel() = runTest {
        val repository = FakeLibretaRepository(
            initialFichas = listOf(Ficha(1L, "Depto 1A", "Centro", 1_000L, 2_000L)),
            initialRegistros = listOf(
                Registro(10L, 1L, "Antiguo", 10_000_00L, "", null, 1_000L, 1_000L),
                Registro(11L, 1L, "Reciente", 25_000_00L, "", "photos/r11.jpg", 3_000L, 3_000L),
            ),
        )
        val photoStorage = FakePhotoStorage(initialFiles = setOf("photos/r11.jpg"))
        val pdfExporter = FakePdfExporter()
        val reminderScheduler = FakeReminderScheduler()
        val viewModel = FichaDetailViewModel(
            repository,
            photoStorage,
            pdfExporter,
            reminderScheduler,
            SavedStateHandle(mapOf(FichaDetailViewModel.ARG_FICHA_ID to 1L)),
        )
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val reminderCollector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.isReminderScheduled.collect()
        }

        val success = viewModel.uiState.value as FichaDetailUiState.Success
        assertEquals(listOf(11L, 10L), success.detail.registros.map { it.id })
        assertEquals(35_000_00L, success.detail.totalAmountCents)
        assertTrue(success.photoFilePaths.containsKey(11L))

        viewModel.scheduleReminder(ReminderDelayOption.TEN_SECONDS, "Revisar")
        assertTrue(viewModel.isReminderScheduled.value)

        viewModel.deleteRegistro(10L)
        val afterChildDelete = viewModel.uiState.value as FichaDetailUiState.Success
        assertEquals(listOf(11L), afterChildDelete.detail.registros.map { it.id })

        viewModel.deleteFicha()
        assertTrue(viewModel.isFichaDeleted.value)
        assertNull(repository.getRegistro(11L))
        assertFalse(viewModel.isReminderScheduled.value)
        assertTrue(1L in reminderScheduler.cancelledFichaIds)

        collectorJob.cancel()
        reminderCollector.cancel()
    }

    @Test
    fun exportPdf_handlesFichaRegistroAndErrors() = runTest {
        val repository = FakeLibretaRepository(
            initialFichas = listOf(Ficha(1L, "Depto 1A", "Centro", 1_000L, 2_000L)),
            initialRegistros = listOf(
                Registro(10L, 1L, "Alquiler", 10_000_00L, "", null, 1_000L, 1_000L),
            ),
        )
        val pdfExporter = FakePdfExporter()
        val viewModelWithFake = FichaDetailViewModel(
            repository,
            FakePhotoStorage(),
            pdfExporter,
            FakeReminderScheduler(),
            SavedStateHandle(mapOf(FichaDetailViewModel.ARG_FICHA_ID to 1L)),
        )
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModelWithFake.uiState.collect()
        }

        viewModelWithFake.onExportFichaPdfClick()
        assertEquals(1, pdfExporter.exportedFichaCount)
        assertEquals("ficha_1.pdf", viewModelWithFake.pdfExportState.value.exportedPdf?.fileName)
        viewModelWithFake.onDismissExportedPdf()
        assertNull(viewModelWithFake.pdfExportState.value.exportedPdf)

        viewModelWithFake.onExportRegistroPdfClick(10L)
        assertEquals(1, pdfExporter.exportedRegistroCount)
        assertEquals(
            "comprobante_registro_10.pdf",
            viewModelWithFake.pdfExportState.value.exportedPdf?.fileName,
        )
        viewModelWithFake.onDismissExportedPdf()

        pdfExporter.shouldThrow = true
        viewModelWithFake.onExportFichaPdfClick()
        assertNotNull(viewModelWithFake.pdfExportState.value.errorMessage)
        viewModelWithFake.onConsumeExportError()
        assertNull(viewModelWithFake.pdfExportState.value.errorMessage)

        collectorJob.cancel()
    }

    @Test
    fun reminder_schedulesAndCancelsWithFeedbackMessage() = runTest {
        val repository = FakeLibretaRepository(
            initialFichas = listOf(Ficha(4L, "Caja taller", "", 1_000L, 2_000L)),
        )
        val reminderScheduler = FakeReminderScheduler()
        val viewModel = FichaDetailViewModel(
            repository,
            FakePhotoStorage(),
            FakePdfExporter(),
            reminderScheduler,
            SavedStateHandle(mapOf(FichaDetailViewModel.ARG_FICHA_ID to 4L)),
        )
        val uiCollector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val reminderCollector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.isReminderScheduled.collect()
        }

        assertFalse(viewModel.isReminderScheduled.value)
        viewModel.scheduleReminder(ReminderDelayOption.FIFTEEN_MINUTES, "Chequear facturas")

        assertTrue(viewModel.isReminderScheduled.value)
        assertEquals(1, reminderScheduler.scheduledCalls.size)
        val call = reminderScheduler.scheduledCalls.first()
        assertEquals(4L, call.fichaId)
        assertEquals("Caja taller", call.fichaTitle)
        assertEquals(900L, call.delaySeconds)
        assertEquals("Chequear facturas", call.note)
        assertNotNull(viewModel.reminderMessage.value)

        viewModel.onConsumeReminderMessage()
        assertNull(viewModel.reminderMessage.value)

        viewModel.cancelReminder()
        assertFalse(viewModel.isReminderScheduled.value)
        assertEquals("Recordatorio cancelado.", viewModel.reminderMessage.value)

        uiCollector.cancel()
        reminderCollector.cancel()
    }

    @Test
    fun uiState_emitsNotFound_whenFichaMissing() = runTest {
        val viewModel = FichaDetailViewModel(
            FakeLibretaRepository(),
            FakePhotoStorage(),
            FakePdfExporter(),
            FakeReminderScheduler(),
            SavedStateHandle(mapOf(FichaDetailViewModel.ARG_FICHA_ID to 777L)),
        )
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        assertEquals(FichaDetailUiState.NotFound, viewModel.uiState.value)

        collectorJob.cancel()
    }
}
