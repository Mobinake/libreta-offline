package com.tufdora.libretaoffline.data

import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.model.FichaSummary
import com.tufdora.libretaoffline.model.Registro
import com.tufdora.libretaoffline.model.RegistroCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/**
 * Repositorio en memoria para tests unitarios JVM de los ViewModels.
 */
class FakeLibretaRepository(
    initialFichas: List<Ficha> = emptyList(),
    initialRegistros: List<Registro> = emptyList(),
) : LibretaRepository {

    private val fichasFlow = MutableStateFlow(initialFichas)
    private val registrosFlow = MutableStateFlow(initialRegistros)

    private var nextFichaId = (initialFichas.maxOfOrNull { it.id } ?: 0L) + 1L
    private var nextRegistroId = (initialRegistros.maxOfOrNull { it.id } ?: 0L) + 1L
    private var clockMillis = 1_765_200_000_000L

    var saveFichaCallCount: Int = 0
        private set

    override fun observeFichaSummaries(query: String): Flow<List<FichaSummary>> {
        val needle = query.trim()
        return combine(fichasFlow, registrosFlow) { fichas, registros ->
            fichas
                .filter { ficha ->
                    if (needle.isEmpty()) {
                        true
                    } else {
                        val children = registros.filter { it.fichaId == ficha.id }
                        ficha.title.contains(needle, ignoreCase = true) ||
                            ficha.subtitle.contains(needle, ignoreCase = true) ||
                            children.any { child ->
                                child.title.contains(needle, ignoreCase = true) ||
                                    child.observation.contains(needle, ignoreCase = true) ||
                                    child.category.contains(needle, ignoreCase = true)
                            }
                    }
                }
                .map { ficha ->
                    val children = registros.filter { it.fichaId == ficha.id }
                    FichaSummary(
                        id = ficha.id,
                        title = ficha.title,
                        subtitle = ficha.subtitle,
                        createdAtEpochMillis = ficha.createdAtEpochMillis,
                        updatedAtEpochMillis = ficha.updatedAtEpochMillis,
                        registroCount = children.size,
                        totalAmountCents = children.sumOf { it.amountCents ?: 0L },
                    )
                }
                .sortedWith(
                    compareByDescending<FichaSummary> { it.updatedAtEpochMillis }
                        .thenByDescending { it.id },
                )
        }
    }

    override fun observeFichaDetail(fichaId: Long): Flow<FichaDetail?> {
        return combine(fichasFlow, registrosFlow) { fichas, registros ->
            val ficha = fichas.firstOrNull { it.id == fichaId } ?: return@combine null
            val children = registros
                .filter { it.fichaId == fichaId }
                .sortedWith(
                    compareByDescending<Registro> { it.occurredAtEpochMillis }
                        .thenByDescending { it.id },
                )
            FichaDetail(ficha = ficha, registros = children)
        }
    }

    override suspend fun getFicha(fichaId: Long): Ficha? =
        fichasFlow.value.firstOrNull { it.id == fichaId }

    override suspend fun saveFicha(
        fichaId: Long?,
        title: String,
        subtitle: String,
    ): Long {
        saveFichaCallCount += 1
        val now = ++clockMillis
        val cleanTitle = title.trim()
        val cleanSubtitle = subtitle.trim()

        if (fichaId == null || fichaId <= 0L) {
            val newId = nextFichaId++
            fichasFlow.update { current ->
                current + Ficha(
                    id = newId,
                    title = cleanTitle,
                    subtitle = cleanSubtitle,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now,
                )
            }
            return newId
        }

        val existing = fichasFlow.value.firstOrNull { it.id == fichaId }
            ?: throw NoSuchElementException("Ficha no encontrada: $fichaId")
        fichasFlow.update { current ->
            current.map { item ->
                if (item.id == fichaId) {
                    existing.copy(
                        title = cleanTitle,
                        subtitle = cleanSubtitle,
                        updatedAtEpochMillis = now,
                    )
                } else {
                    item
                }
            }
        }
        return fichaId
    }

    override suspend fun deleteFicha(fichaId: Long) {
        fichasFlow.update { current -> current.filterNot { it.id == fichaId } }
        registrosFlow.update { current -> current.filterNot { it.fichaId == fichaId } }
    }

    override suspend fun getRegistro(registroId: Long): Registro? =
        registrosFlow.value.firstOrNull { it.id == registroId }

    override suspend fun saveRegistro(
        registroId: Long?,
        fichaId: Long,
        title: String,
        amountCents: Long?,
        observation: String,
        occurredAtEpochMillis: Long,
        photoPath: String?,
        category: String,
    ): Long {
        val now = ++clockMillis
        val cleanTitle = title.trim()
        val cleanObservation = observation.trim()
        val cleanCategory = category.trim().ifEmpty { RegistroCategory.DEFAULT_LABEL }
        if (fichasFlow.value.none { it.id == fichaId }) {
            throw NoSuchElementException("Ficha no encontrada: $fichaId")
        }

        val savedId = if (registroId == null || registroId <= 0L) {
            val newId = nextRegistroId++
            registrosFlow.update { current ->
                current + Registro(
                    id = newId,
                    fichaId = fichaId,
                    title = cleanTitle,
                    amountCents = amountCents,
                    observation = cleanObservation,
                    photoPath = photoPath,
                    occurredAtEpochMillis = occurredAtEpochMillis,
                    createdAtEpochMillis = now,
                    category = cleanCategory,
                )
            }
            newId
        } else {
            val existing = registrosFlow.value.firstOrNull { it.id == registroId }
                ?: throw NoSuchElementException("Registro no encontrado: $registroId")
            registrosFlow.update { current ->
                current.map { item ->
                    if (item.id == registroId) {
                        existing.copy(
                            title = cleanTitle,
                            amountCents = amountCents,
                            observation = cleanObservation,
                            photoPath = photoPath,
                            occurredAtEpochMillis = occurredAtEpochMillis,
                            category = cleanCategory,
                        )
                    } else {
                        item
                    }
                }
            }
            registroId
        }

        fichasFlow.update { current ->
            current.map { ficha ->
                if (ficha.id == fichaId) ficha.copy(updatedAtEpochMillis = now) else ficha
            }
        }
        return savedId
    }

    override suspend fun deleteRegistro(registroId: Long) {
        val existing = registrosFlow.value.firstOrNull { it.id == registroId } ?: return
        val now = ++clockMillis
        registrosFlow.update { current -> current.filterNot { it.id == registroId } }
        fichasFlow.update { current ->
            current.map { ficha ->
                if (ficha.id == existing.fichaId) ficha.copy(updatedAtEpochMillis = now) else ficha
            }
        }
    }
}
