package com.tufdora.libretaoffline.ui.fichaform

import androidx.lifecycle.SavedStateHandle
import com.tufdora.libretaoffline.MainDispatcherRule
import com.tufdora.libretaoffline.data.FakeLibretaRepository
import com.tufdora.libretaoffline.model.Ficha
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FichaFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun createMode_validatesAndSavesNewFichaOnlyOnce() = runTest {
        val repository = FakeLibretaRepository()
        val viewModel = FichaFormViewModel(repository, SavedStateHandle())

        viewModel.onTitleChange("A")
        assertFalse(viewModel.uiState.value.isFormValid)
        assertNotNull(viewModel.uiState.value.titleError)

        viewModel.onTitleChange("Depto 4A")
        viewModel.onSubtitleChange("Contrato 2026")
        assertTrue(viewModel.uiState.value.isFormValid)

        viewModel.onSaveClick()
        viewModel.onSaveClick()

        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(1, repository.saveFichaCallCount)
        assertEquals("Depto 4A", repository.getFicha(1L)?.title)
    }

    @Test
    fun editMode_preservesUnsavedDraftOnProcessDeath() = runTest {
        val repository = FakeLibretaRepository(
            initialFichas = listOf(Ficha(5L, "Original", "Sub original", 1_000L, 1_000L)),
        )
        val savedStateHandle = SavedStateHandle(
            mapOf(
                FichaFormViewModel.ARG_FICHA_ID to 5L,
                FichaFormViewModel.KEY_DRAFT_INITIALIZED to true,
                FichaFormViewModel.KEY_DRAFT_TITLE to "Editado sin guardar",
                FichaFormViewModel.KEY_DRAFT_SUBTITLE to "Borrador",
            ),
        )

        val viewModel = FichaFormViewModel(repository, savedStateHandle)

        assertTrue(viewModel.uiState.value.isEditing)
        assertEquals("Editado sin guardar", viewModel.uiState.value.title)
        assertEquals("Borrador", viewModel.uiState.value.subtitle)
    }

    @Test
    fun editMode_setsTargetMissing_whenFichaDoesNotExist() = runTest {
        val repository = FakeLibretaRepository()
        val viewModel = FichaFormViewModel(
            repository,
            SavedStateHandle(mapOf(FichaFormViewModel.ARG_FICHA_ID to 99L)),
        )

        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.isTargetMissing)
    }
}
