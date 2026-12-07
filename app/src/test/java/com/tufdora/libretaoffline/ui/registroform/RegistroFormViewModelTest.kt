package com.tufdora.libretaoffline.ui.registroform

import androidx.lifecycle.SavedStateHandle
import com.tufdora.libretaoffline.MainDispatcherRule
import com.tufdora.libretaoffline.data.FakeLibretaRepository
import com.tufdora.libretaoffline.data.FakePhotoStorage
import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.Registro
import com.tufdora.libretaoffline.model.RegistroCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RegistroFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun createMode_validatesAmountAndSavesRegistro() = runTest {
        val repository = FakeLibretaRepository(
            initialFichas = listOf(Ficha(1L, "Depto 2B", "", 1_000L, 1_000L)),
        )
        val photoStorage = FakePhotoStorage()
        val viewModel = RegistroFormViewModel(
            repository,
            photoStorage,
            SavedStateHandle(mapOf(RegistroFormViewModel.ARG_FICHA_ID to 1L)),
        )

        viewModel.onTitleChange("Pago luz")
        viewModel.onAmountChange("120.999")
        assertFalse(viewModel.uiState.value.isFormValid)
        assertNotNull(viewModel.uiState.value.amountError)

        viewModel.onAmountChange("1200,50")
        viewModel.onCategoryChange(RegistroCategory.PAGO.label)
        viewModel.onObservationChange("Pagado en efectivo")
        assertTrue(viewModel.uiState.value.isFormValid)
        assertNull(viewModel.uiState.value.amountError)
        assertEquals("Pago", viewModel.uiState.value.category)

        viewModel.onSaveClick()

        assertTrue(viewModel.uiState.value.isSaved)
        val saved = repository.getRegistro(1L)
        assertEquals("Pago luz", saved?.title)
        assertEquals(120_050L, saved?.amountCents)
        assertEquals("Pago", saved?.category)
        assertEquals("Pagado en efectivo", saved?.observation)
    }

    @Test
    fun editMode_preservesExistingPhotoPathAndAllowsRemovingOnSave() = runTest {
        val repository = FakeLibretaRepository(
            initialFichas = listOf(Ficha(1L, "Depto 2B", "", 1_000L, 1_000L)),
            initialRegistros = listOf(
                Registro(
                    id = 9L,
                    fichaId = 1L,
                    title = "Recibo viejo",
                    amountCents = 500_00L,
                    observation = "",
                    photoPath = "photos/comprobante_9.jpg",
                    occurredAtEpochMillis = 1_765_100_000_000L,
                    createdAtEpochMillis = 1_765_100_000_000L,
                ),
            ),
        )
        val photoStorage = FakePhotoStorage(initialFiles = setOf("photos/comprobante_9.jpg"))
        val viewModel = RegistroFormViewModel(
            repository,
            photoStorage,
            SavedStateHandle(
                mapOf(
                    RegistroFormViewModel.ARG_FICHA_ID to 1L,
                    RegistroFormViewModel.ARG_REGISTRO_ID to 9L,
                ),
            ),
        )

        assertEquals("500", viewModel.uiState.value.amountInput)
        assertEquals("photos/comprobante_9.jpg", viewModel.uiState.value.photoPath)
        assertNotNull(viewModel.uiState.value.photoFilePath)

        viewModel.onRemovePhotoClick()
        assertNull(viewModel.uiState.value.photoPath)
        assertTrue("photos/comprobante_9.jpg" in photoStorage.existingPaths)

        viewModel.onTitleChange("Recibo sin foto")
        viewModel.onAmountChange("")
        viewModel.onSaveClick()

        val updated = repository.getRegistro(9L)
        assertEquals("Recibo sin foto", updated?.title)
        assertNull(updated?.amountCents)
        assertNull(updated?.photoPath)
    }

    @Test
    fun galleryAndCamera_attachReplaceAndCleanupDraftPhotos() = runTest {
        val repository = FakeLibretaRepository(
            initialFichas = listOf(Ficha(1L, "Depto 2B", "", 1_000L, 1_000L)),
        )
        val photoStorage = FakePhotoStorage()
        val savedStateHandle = SavedStateHandle(mapOf(RegistroFormViewModel.ARG_FICHA_ID to 1L))
        val viewModel = RegistroFormViewModel(repository, photoStorage, savedStateHandle)

        viewModel.onGalleryPhotoPicked("content://media/picker/1")
        assertEquals("photos/imported_1.jpg", viewModel.uiState.value.photoPath)

        val cameraUri = viewModel.prepareCameraCapture()
        assertNotNull(cameraUri)
        assertEquals(
            "photos/cam_2.jpg",
            savedStateHandle.get<String>(RegistroFormViewModel.KEY_PENDING_CAMERA_PATH),
        )

        viewModel.onCameraCaptureResult(success = true)
        assertEquals("photos/cam_2.jpg", viewModel.uiState.value.photoPath)
        assertTrue("photos/imported_1.jpg" in photoStorage.deletedPaths)

        val cancelledUri = viewModel.prepareCameraCapture()
        assertNotNull(cancelledUri)
        viewModel.onCameraCaptureResult(success = false)
        assertTrue("photos/cam_3.jpg" in photoStorage.deletedPaths)
        assertEquals("photos/cam_2.jpg", viewModel.uiState.value.photoPath)
    }
}
