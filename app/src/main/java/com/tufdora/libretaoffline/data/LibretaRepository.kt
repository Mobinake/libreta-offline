package com.tufdora.libretaoffline.data

import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.model.FichaSummary
import com.tufdora.libretaoffline.model.Registro
import com.tufdora.libretaoffline.model.RegistroCategory
import kotlinx.coroutines.flow.Flow

/**
 * Contrato único de acceso a datos para fichas y sus registros asociados.
 */
interface LibretaRepository {

    fun observeFichaSummaries(query: String): Flow<List<FichaSummary>>

    fun observeFichaDetail(fichaId: Long): Flow<FichaDetail?>

    suspend fun getFicha(fichaId: Long): Ficha?

    suspend fun saveFicha(
        fichaId: Long?,
        title: String,
        subtitle: String,
    ): Long

    suspend fun deleteFicha(fichaId: Long)

    suspend fun getRegistro(registroId: Long): Registro?

    suspend fun saveRegistro(
        registroId: Long?,
        fichaId: Long,
        title: String,
        amountCents: Long?,
        observation: String,
        occurredAtEpochMillis: Long,
        photoPath: String? = null,
        category: String = RegistroCategory.DEFAULT_LABEL,
    ): Long

    suspend fun deleteRegistro(registroId: Long)
}
