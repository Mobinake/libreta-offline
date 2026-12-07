package com.tufdora.libretaoffline.ui.fichas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tufdora.libretaoffline.model.FichaSummary
import com.tufdora.libretaoffline.ui.theme.LibretaOfflineTheme
import com.tufdora.libretaoffline.util.LibretaDateTime
import com.tufdora.libretaoffline.util.MoneyFormatter

/**
 * Conector stateful que enlaza [FichasListViewModel] con [FichasListScreen].
 */
@Composable
fun FichasListRoute(
    onFichaClick: (Long) -> Unit,
    onAddFichaClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FichasListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FichasListScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onClearQuery = viewModel::onClearQuery,
        onFichaClick = onFichaClick,
        onAddFichaClick = onAddFichaClick,
        modifier = modifier,
    )
}

/**
 * Pantalla stateless del listado maestro de fichas con buscador en vivo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FichasListScreen(
    uiState: FichasListUiState,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onFichaClick: (Long) -> Unit,
    onAddFichaClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = "Libreta Offline") },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddFichaClick) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Nueva ficha",
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(text = "Buscar ficha, concepto o nota...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = if (uiState.query.isNotEmpty()) {
                    {
                        IconButton(onClick = onClearQuery) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Limpiar búsqueda",
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.summaries.isEmpty() -> {
                    EmptyFichasState(
                        hasActiveQuery = uiState.query.isNotBlank(),
                        query = uiState.query,
                        onClearQuery = onClearQuery,
                        onAddFichaClick = onAddFichaClick,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = uiState.summaries,
                            key = { it.id },
                        ) { summary ->
                            FichaSummaryCard(
                                summary = summary,
                                onClick = { onFichaClick(summary.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FichaSummaryCard(
    summary: FichaSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (summary.subtitle.isNotBlank()) {
                    Text(
                        text = summary.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val countLabel = if (summary.registroCount == 1) {
                        "1 registro"
                    } else {
                        "${summary.registroCount} registros"
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = countLabel,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }

                    if (summary.totalAmountCents > 0L) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = MoneyFormatter.formatCents(summary.totalAmountCents),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                Text(
                    text = "Actualizada ${LibretaDateTime.formatDateTime(summary.updatedAtEpochMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Ver ficha",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyFichasState(
    hasActiveQuery: Boolean,
    query: String,
    onClearQuery: () -> Unit,
    onAddFichaClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (hasActiveQuery) {
                    "No encontramos coincidencias para \"${query.trim()}\""
                } else {
                    "Todavía no tenés fichas"
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (hasActiveQuery) {
                    "Probá con otra palabra o limpiá el buscador para ver toda tu libreta."
                } else {
                    "Creá una ficha para empezar a registrar comprobantes, montos y notas offline."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = if (hasActiveQuery) onClearQuery else onAddFichaClick,
            ) {
                Text(text = if (hasActiveQuery) "Limpiar búsqueda" else "Crear primera ficha")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FichasListScreenPreview() {
    LibretaOfflineTheme {
        FichasListScreen(
            uiState = FichasListUiState(
                isLoading = false,
                summaries = listOf(
                    FichaSummary(
                        id = 1L,
                        title = "Depto 2B — Alquiler y expensas",
                        subtitle = "Inquilino: Juan Pérez",
                        createdAtEpochMillis = 1_765_100_000_000L,
                        updatedAtEpochMillis = 1_765_120_000_000L,
                        registroCount = 3,
                        totalAmountCents = 245_000_50L,
                    ),
                    FichaSummary(
                        id = 2L,
                        title = "Caja chica taller",
                        subtitle = "Insumos y repuestos",
                        createdAtEpochMillis = 1_765_000_000_000L,
                        updatedAtEpochMillis = 1_765_050_000_000L,
                        registroCount = 0,
                        totalAmountCents = 0L,
                    ),
                ),
            ),
            onQueryChange = {},
            onClearQuery = {},
            onFichaClick = {},
            onAddFichaClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FichasListEmptyPreview() {
    LibretaOfflineTheme {
        FichasListScreen(
            uiState = FichasListUiState(isLoading = false),
            onQueryChange = {},
            onClearQuery = {},
            onFichaClick = {},
            onAddFichaClick = {},
        )
    }
}
