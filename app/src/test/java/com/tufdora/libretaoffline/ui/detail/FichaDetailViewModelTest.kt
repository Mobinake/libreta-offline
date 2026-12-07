package com.tufdora.libretaoffline.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.tufdora.libretaoffline.MainDispatcherRule
import com.tufdora.libretaoffline.data.FakeLibretaRepository
import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.Registro
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FichaDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun uiState_emitsOrderedRegistrosAndCascadesDelete() = runTest {
        val repository = FakeLibretaRepository(
            initialFichas = listOf(Ficha(1L, "Depto 1A", "Centro", 1_000L, 2_000L)),
            initialRegistros = listOf(
                Registro(10L, 1L, "Antiguo", 10_000_00L, "", null, 1_000L, 1_000L),
                Registro(11L, 1L, "Reciente", 25_000_00L, "", null, 3_000L, 3_000L),
            ),
        )
        val viewModel = FichaDetailViewModel(
            repository,
            SavedStateHandle(mapOf(FichaDetailViewModel.ARG_FICHA_ID to 1L)),
        )
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val success = viewModel.uiState.value as FichaDetailUiState.Success
        assertEquals(listOf(11L, 10L), success.detail.registros.map { it.id })
        assertEquals(35_000_00L, success.detail.totalAmountCents)

        viewModel.deleteRegistro(10L)
        val afterChildDelete = viewModel.uiState.value as FichaDetailUiState.Success
        assertEquals(listOf(11L), afterChildDelete.detail.registros.map { it.id })

        viewModel.deleteFicha()
        assertTrue(viewModel.isFichaDeleted.value)
        assertNull(repository.getRegistro(11L))

        collectorJob.cancel()
    }

    @Test
    fun uiState_emitsNotFound_whenFichaMissing() = runTest {
        val repository = FakeLibretaRepository()
        val viewModel = FichaDetailViewModel(
            repository,
            SavedStateHandle(mapOf(FichaDetailViewModel.ARG_FICHA_ID to 777L)),
        )
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        assertEquals(FichaDetailUiState.NotFound, viewModel.uiState.value)

        collectorJob.cancel()
    }
}
