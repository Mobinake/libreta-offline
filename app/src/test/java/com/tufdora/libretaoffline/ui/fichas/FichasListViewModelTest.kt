package com.tufdora.libretaoffline.ui.fichas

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
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FichasListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val sampleFichas = listOf(
        Ficha(1L, "Depto 2B", "Alquiler", 1_000L, 2_000L),
        Ficha(2L, "Caja Taller", "Insumos varios", 1_000L, 1_500L),
    )

    private val sampleRegistros = listOf(
        Registro(10L, 1L, "Expensas diciembre", 45_000_00L, "Pagado", null, 2_000L, 2_000L, "Pago"),
        Registro(11L, 2L, "Tornillos", 3_500_00L, "Ferretería central", null, 1_500L, 1_500L, "Mantenimiento"),
    )

    @Test
    fun uiState_filtersByFichaOrChildRegistroTextAndClearsQuery() = runTest {
        val repository = FakeLibretaRepository(sampleFichas, sampleRegistros)
        val viewModel = FichasListViewModel(repository, SavedStateHandle())
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(2, viewModel.uiState.value.summaries.size)
        assertEquals(45_000_00L, viewModel.uiState.value.summaries.first().totalAmountCents)

        viewModel.onQueryChange("ferretería")
        assertEquals(listOf(2L), viewModel.uiState.value.summaries.map { it.id })

        viewModel.onQueryChange("Mantenimiento")
        assertEquals(listOf(2L), viewModel.uiState.value.summaries.map { it.id })

        viewModel.onClearQuery()
        assertEquals("", viewModel.uiState.value.query)
        assertEquals(2, viewModel.uiState.value.summaries.size)

        collectorJob.cancel()
    }

    @Test
    fun uiState_restoresSavedSearchQueryAfterProcessDeath() = runTest {
        val repository = FakeLibretaRepository(sampleFichas, sampleRegistros)
        val savedStateHandle = SavedStateHandle(
            mapOf(FichasListViewModel.KEY_SEARCH_QUERY to "Expensas"),
        )
        val viewModel = FichasListViewModel(repository, savedStateHandle)
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        assertEquals("Expensas", viewModel.uiState.value.query)
        assertEquals(listOf(1L), viewModel.uiState.value.summaries.map { it.id })

        collectorJob.cancel()
    }
}
