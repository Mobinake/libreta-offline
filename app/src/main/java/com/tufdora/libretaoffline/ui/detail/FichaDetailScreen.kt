package com.tufdora.libretaoffline.ui.detail

import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.tufdora.libretaoffline.data.pdf.PdfExportResult
import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.model.Registro
import com.tufdora.libretaoffline.ui.theme.LibretaOfflineTheme
import com.tufdora.libretaoffline.util.LibretaDateTime
import com.tufdora.libretaoffline.util.MoneyFormatter
import com.tufdora.libretaoffline.util.PdfShareIntents
import kotlinx.coroutines.launch
import java.io.File

/**
 * Conector stateful que enlaza [FichaDetailViewModel] y acciones PDF con [FichaDetailScreen].
 */
@Composable
fun FichaDetailRoute(
    onBackClick: () -> Unit,
    onEditFichaClick: (Long) -> Unit,
    onAddRegistroClick: (Long) -> Unit,
    onEditRegistroClick: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FichaDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isFichaDeleted by viewModel.isFichaDeleted.collectAsStateWithLifecycle()
    val pdfExportState by viewModel.pdfExportState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(isFichaDeleted) {
        if (isFichaDeleted) {
            onBackClick()
        }
    }

    LaunchedEffect(pdfExportState.errorMessage) {
        pdfExportState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onConsumeExportError()
        }
    }

    FichaDetailScreen(
        uiState = uiState,
        pdfExportState = pdfExportState,
        snackbarHostState = snackbarHostState,
        onBackClick = onBackClick,
        onEditFichaClick = { onEditFichaClick(viewModel.fichaId) },
        onDeleteFichaConfirm = viewModel::deleteFicha,
        onAddRegistroClick = { onAddRegistroClick(viewModel.fichaId) },
        onEditRegistroClick = { registroId ->
            onEditRegistroClick(viewModel.fichaId, registroId)
        },
        onDeleteRegistroConfirm = viewModel::deleteRegistro,
        onExportFichaPdfClick = viewModel::onExportFichaPdfClick,
        onExportRegistroPdfClick = viewModel::onExportRegistroPdfClick,
        onShareExportedPdf = { exported ->
            val launched = PdfShareIntents.launchIntentSafely(
                context = context,
                intent = PdfShareIntents.createSharePdfIntent(
                    contentResolver = context.contentResolver,
                    uri = Uri.parse(exported.contentUriString),
                    subject = exported.shareSubject,
                ),
            )
            viewModel.onDismissExportedPdf()
            if (!launched) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("No encontramos una aplicación para compartir el PDF.")
                }
            }
        },
        onViewExportedPdf = { exported ->
            val launched = PdfShareIntents.launchIntentSafely(
                context = context,
                intent = PdfShareIntents.createViewPdfIntent(Uri.parse(exported.contentUriString)),
            )
            viewModel.onDismissExportedPdf()
            if (!launched) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("No encontramos un visor de PDF instalado.")
                }
            }
        },
        onDismissExportedPdf = viewModel::onDismissExportedPdf,
        modifier = modifier,
    )
}

/**
 * Pantalla stateless de detalle de ficha con su historial cronológico, fotos y exportación PDF.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FichaDetailScreen(
    uiState: FichaDetailUiState,
    pdfExportState: PdfExportUiState,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onEditFichaClick: () -> Unit,
    onDeleteFichaConfirm: () -> Unit,
    onAddRegistroClick: () -> Unit,
    onEditRegistroClick: (Long) -> Unit,
    onDeleteRegistroConfirm: (Long) -> Unit,
    onExportFichaPdfClick: () -> Unit,
    onExportRegistroPdfClick: (Long) -> Unit,
    onShareExportedPdf: (PdfExportResult) -> Unit,
    onViewExportedPdf: (PdfExportResult) -> Unit,
    onDismissExportedPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteFichaDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteRegistroId by rememberSaveable { mutableStateOf<Long?>(null) }
    var previewPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }

    val successState = uiState as? FichaDetailUiState.Success
    val pendingDeleteRegistro = pendingDeleteRegistroId?.let { targetId ->
        successState?.detail?.registros?.firstOrNull { it.id == targetId }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(text = successState?.detail?.ficha?.title ?: "Detalle de ficha")
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                        )
                    }
                },
                actions = {
                    if (successState != null) {
                        IconButton(
                            onClick = onExportFichaPdfClick,
                            enabled = !pdfExportState.isExporting,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Exportar PDF de la ficha",
                            )
                        }
                        IconButton(onClick = onEditFichaClick) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar ficha",
                            )
                        }
                        IconButton(onClick = { showDeleteFichaDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar ficha",
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (successState != null) {
                ExtendedFloatingActionButton(
                    onClick = onAddRegistroClick,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                        )
                    },
                    text = { Text(text = "Nuevo registro") },
                )
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)

        when (uiState) {
            FichaDetailUiState.Loading -> {
                Box(
                    modifier = contentModifier,
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            FichaDetailUiState.NotFound -> {
                Box(
                    modifier = contentModifier.padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Esta ficha ya no está disponible.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onBackClick) {
                            Text(text = "Volver")
                        }
                    }
                }
            }

            is FichaDetailUiState.Success -> {
                val detail = uiState.detail
                Column(modifier = contentModifier) {
                    if (pdfExportState.isExporting) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "ficha_header") {
                            FichaHeaderCard(detail = detail)
                        }

                        item(key = "registros_section_title") {
                            Text(
                                text = "Historial de registros",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }

                        if (detail.registros.isEmpty()) {
                            item(key = "empty_registros") {
                                EmptyRegistrosCard(onAddRegistroClick = onAddRegistroClick)
                            }
                        } else {
                            items(
                                items = detail.registros,
                                key = { it.id },
                            ) { registro ->
                                val resolvedPhoto = uiState.photoFilePaths[registro.id]
                                RegistroItemCard(
                                    registro = registro,
                                    photoFilePath = resolvedPhoto,
                                    isExportingPdf = pdfExportState.isExporting,
                                    onPhotoClick = { path -> previewPhotoPath = path },
                                    onExportPdfClick = { onExportRegistroPdfClick(registro.id) },
                                    onEditClick = { onEditRegistroClick(registro.id) },
                                    onDeleteClick = { pendingDeleteRegistroId = registro.id },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteFichaDialog && successState != null) {
        AlertDialog(
            onDismissRequest = { showDeleteFichaDialog = false },
            title = { Text(text = "Eliminar ficha") },
            text = {
                Text(
                    text = "Se eliminará \"${successState.detail.ficha.title}\" junto con todos sus registros asociados. Esta acción no se puede deshacer.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteFichaDialog = false
                        onDeleteFichaConfirm()
                    },
                ) {
                    Text(
                        text = "Eliminar",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteFichaDialog = false }) {
                    Text(text = "Cancelar")
                }
            },
        )
    }

    pendingDeleteRegistro?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRegistroId = null },
            title = { Text(text = "Eliminar registro") },
            text = {
                Text(text = "¿Querés eliminar \"${target.title}\" de esta ficha?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteRegistroId = null
                        onDeleteRegistroConfirm(target.id)
                    },
                ) {
                    Text(
                        text = "Eliminar",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRegistroId = null }) {
                    Text(text = "Cancelar")
                }
            },
        )
    }

    pdfExportState.exportedPdf?.let { exported ->
        AlertDialog(
            onDismissRequest = onDismissExportedPdf,
            title = { Text(text = "Comprobante PDF listo") },
            text = {
                Text(
                    text = "Se generó \"${exported.fileName}\". Podés abrirlo en un visor o compartirlo.",
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onViewExportedPdf(exported) }) {
                        Text(text = "Abrir")
                    }
                    Button(onClick = { onShareExportedPdf(exported) }) {
                        Text(text = "Compartir")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissExportedPdf) {
                    Text(text = "Cerrar")
                }
            },
        )
    }

    previewPhotoPath?.let { path ->
        AlertDialog(
            onDismissRequest = { previewPhotoPath = null },
            title = { Text(text = "Foto adjunta") },
            text = {
                AsyncImage(
                    model = File(path),
                    contentDescription = "Foto ampliada del registro",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .clip(MaterialTheme.shapes.medium),
                    contentScale = ContentScale.Fit,
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoPath = null }) {
                    Text(text = "Cerrar")
                }
            },
        )
    }
}

@Composable
private fun FichaHeaderCard(
    detail: FichaDetail,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = detail.ficha.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            if (detail.ficha.subtitle.isNotBlank()) {
                Text(
                    text = detail.ficha.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val countText = if (detail.registros.size == 1) {
                    "1 registro"
                } else {
                    "${detail.registros.size} registros"
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Text(
                        text = countText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                if (detail.totalAmountCents > 0L) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = "Total ${MoneyFormatter.formatCents(detail.totalAmountCents)}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RegistroItemCard(
    registro: Registro,
    photoFilePath: String?,
    isExportingPdf: Boolean,
    onPhotoClick: (String) -> Unit,
    onExportPdfClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = registro.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = LibretaDateTime.formatDateTime(registro.occurredAtEpochMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row {
                    IconButton(
                        onClick = onExportPdfClick,
                        enabled = !isExportingPdf,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Exportar comprobante PDF",
                        )
                    }
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar registro",
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar registro",
                        )
                    }
                }
            }

            registro.amountCents?.let { cents ->
                Text(
                    text = MoneyFormatter.formatCents(cents),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (registro.observation.isNotBlank()) {
                Text(
                    text = registro.observation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (photoFilePath != null) {
                AsyncImage(
                    model = File(photoFilePath),
                    contentDescription = "Foto del registro",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onPhotoClick(photoFilePath) },
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

@Composable
private fun EmptyRegistrosCard(
    onAddRegistroClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Todavía no hay registros en esta ficha",
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Agregá el primer comprobante, pago o nota para llevar el historial.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(onClick = onAddRegistroClick) {
                Text(text = "Agregar registro")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FichaDetailSuccessPreview() {
    LibretaOfflineTheme {
        FichaDetailScreen(
            uiState = FichaDetailUiState.Success(
                detail = FichaDetail(
                    ficha = Ficha(
                        id = 1L,
                        title = "Depto 2B — Alquiler",
                        subtitle = "Inquilino: Juan Pérez",
                        createdAtEpochMillis = 1_765_100_000_000L,
                        updatedAtEpochMillis = 1_765_120_000_000L,
                    ),
                    registros = listOf(
                        Registro(
                            id = 10L,
                            fichaId = 1L,
                            title = "Pago alquiler diciembre",
                            amountCents = 180_000_00L,
                            observation = "Transferencia verificada.",
                            photoPath = null,
                            occurredAtEpochMillis = 1_765_120_000_000L,
                            createdAtEpochMillis = 1_765_120_000_000L,
                        ),
                    ),
                ),
            ),
            pdfExportState = PdfExportUiState(),
            snackbarHostState = SnackbarHostState(),
            onBackClick = {},
            onEditFichaClick = {},
            onDeleteFichaConfirm = {},
            onAddRegistroClick = {},
            onEditRegistroClick = {},
            onDeleteRegistroConfirm = {},
            onExportFichaPdfClick = {},
            onExportRegistroPdfClick = {},
            onShareExportedPdf = {},
            onViewExportedPdf = {},
            onDismissExportedPdf = {},
        )
    }
}
