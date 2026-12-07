package com.tufdora.libretaoffline.data

import androidx.room.withTransaction
import com.tufdora.libretaoffline.data.local.FichaDao
import com.tufdora.libretaoffline.data.local.FichaEntity
import com.tufdora.libretaoffline.data.local.LibretaDatabase
import com.tufdora.libretaoffline.data.local.RegistroDao
import com.tufdora.libretaoffline.data.local.RegistroEntity
import com.tufdora.libretaoffline.data.local.toModel
import com.tufdora.libretaoffline.data.media.PhotoStorage
import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.model.FichaSummary
import com.tufdora.libretaoffline.model.Registro
import com.tufdora.libretaoffline.model.RegistroCategory
import com.tufdora.libretaoffline.util.SqlLikeEscaper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementación de [LibretaRepository] respaldada por Room, transacciones locales y limpieza de fotos.
 */
@Singleton
class RoomLibretaRepository @Inject constructor(
    private val database: LibretaDatabase,
    private val fichaDao: FichaDao,
    private val registroDao: RegistroDao,
    private val photoStorage: PhotoStorage,
) : LibretaRepository {

    override fun observeFichaSummaries(query: String): Flow<List<FichaSummary>> {
        val escapedQuery = SqlLikeEscaper.escapeLike(query)
        return fichaDao.observeSummaries(escapedQuery).map { rows ->
            rows.map { it.toModel() }
        }
    }

    override fun observeFichaDetail(fichaId: Long): Flow<FichaDetail?> {
        return fichaDao.observeWithRegistros(fichaId).map { relation ->
            relation?.let { item ->
                FichaDetail(
                    ficha = item.ficha.toModel(),
                    registros = item.registros
                        .map { it.toModel() }
                        .sortedWith(
                            compareByDescending<Registro> { it.occurredAtEpochMillis }
                                .thenByDescending { it.id },
                        ),
                )
            }
        }
    }

    override suspend fun getFicha(fichaId: Long): Ficha? =
        fichaDao.getById(fichaId)?.toModel()

    override suspend fun saveFicha(
        fichaId: Long?,
        title: String,
        subtitle: String,
    ): Long {
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim()
        val cleanSubtitle = subtitle.trim()

        if (fichaId == null || fichaId <= 0L) {
            return fichaDao.insert(
                FichaEntity(
                    title = cleanTitle,
                    subtitle = cleanSubtitle,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now,
                ),
            )
        }

        val existing = fichaDao.getById(fichaId)
            ?: throw NoSuchElementException("Ficha no encontrada: $fichaId")
        fichaDao.update(
            existing.copy(
                title = cleanTitle,
                subtitle = cleanSubtitle,
                updatedAtEpochMillis = now,
            ),
        )
        return existing.id
    }

    override suspend fun deleteFicha(fichaId: Long) {
        val orphanPhotos = database.withTransaction {
            val photoPaths = registroDao.getPhotoPathsByFichaId(fichaId)
            fichaDao.deleteById(fichaId)
            photoPaths
        }
        orphanPhotos.forEach { photoStorage.deletePhoto(it) }
    }

    override suspend fun getRegistro(registroId: Long): Registro? =
        registroDao.getById(registroId)?.toModel()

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
        var replacedPhotoPath: String? = null
        val savedId = database.withTransaction {
            val now = System.currentTimeMillis()
            val cleanTitle = title.trim()
            val cleanObservation = observation.trim()
            val cleanCategory = category.trim().ifEmpty { RegistroCategory.DEFAULT_LABEL }

            if (fichaDao.getById(fichaId) == null) {
                throw NoSuchElementException("Ficha no encontrada: $fichaId")
            }

            if (registroId == null || registroId <= 0L) {
                val insertedId = registroDao.insert(
                    RegistroEntity(
                        fichaId = fichaId,
                        title = cleanTitle,
                        amountCents = amountCents,
                        observation = cleanObservation,
                        photoPath = photoPath,
                        occurredAtEpochMillis = occurredAtEpochMillis,
                        createdAtEpochMillis = now,
                        category = cleanCategory,
                    ),
                )
                fichaDao.touchUpdatedAt(fichaId, now)
                return@withTransaction insertedId
            }

            val existing = registroDao.getById(registroId)
                ?: throw NoSuchElementException("Registro no encontrado: $registroId")
            if (existing.photoPath != null && existing.photoPath != photoPath) {
                replacedPhotoPath = existing.photoPath
            }
            registroDao.update(
                existing.copy(
                    title = cleanTitle,
                    amountCents = amountCents,
                    observation = cleanObservation,
                    photoPath = photoPath,
                    occurredAtEpochMillis = occurredAtEpochMillis,
                    category = cleanCategory,
                ),
            )
            fichaDao.touchUpdatedAt(existing.fichaId, now)
            existing.id
        }

        replacedPhotoPath?.let { photoStorage.deletePhoto(it) }
        return savedId
    }

    override suspend fun deleteRegistro(registroId: Long) {
        val deletedPhotoPath = database.withTransaction {
            val existing = registroDao.getById(registroId) ?: return@withTransaction null
            registroDao.deleteById(registroId)
            fichaDao.touchUpdatedAt(existing.fichaId, System.currentTimeMillis())
            existing.photoPath
        }
        deletedPhotoPath?.let { photoStorage.deletePhoto(it) }
    }
}
