package com.tufdora.libretaoffline.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Operaciones de acceso a datos para la tabla `fichas` y su relación con `registros`.
 */
@Dao
interface FichaDao {

    @Query(
        """
        SELECT
            f.id,
            f.title,
            f.subtitle,
            f.created_at_epoch_millis,
            f.updated_at_epoch_millis,
            COUNT(r.id) AS registro_count,
            COALESCE(SUM(r.amount_cents), 0) AS total_amount_cents
        FROM fichas f
        LEFT JOIN registros r ON r.ficha_id = f.id
        WHERE (
            :escapedQuery = ''
            OR f.title LIKE '%' || :escapedQuery || '%' ESCAPE '\'
            OR f.subtitle LIKE '%' || :escapedQuery || '%' ESCAPE '\'
            OR EXISTS (
                SELECT 1
                FROM registros rc
                WHERE rc.ficha_id = f.id
                  AND (
                      rc.title LIKE '%' || :escapedQuery || '%' ESCAPE '\'
                      OR rc.observation LIKE '%' || :escapedQuery || '%' ESCAPE '\'
                      OR rc.category LIKE '%' || :escapedQuery || '%' ESCAPE '\'
                  )
            )
        )
        GROUP BY f.id
        ORDER BY f.updated_at_epoch_millis DESC, f.id DESC
        """,
    )
    fun observeSummaries(escapedQuery: String): Flow<List<FichaSummaryTuple>>

    @Transaction
    @Query("SELECT * FROM fichas WHERE id = :fichaId")
    fun observeWithRegistros(fichaId: Long): Flow<FichaWithRegistros?>

    @Query("SELECT * FROM fichas WHERE id = :fichaId")
    suspend fun getById(fichaId: Long): FichaEntity?

    @Insert
    suspend fun insert(entity: FichaEntity): Long

    @Update
    suspend fun update(entity: FichaEntity)

    @Query("UPDATE fichas SET updated_at_epoch_millis = :updatedAtEpochMillis WHERE id = :fichaId")
    suspend fun touchUpdatedAt(fichaId: Long, updatedAtEpochMillis: Long)

    @Query("DELETE FROM fichas WHERE id = :fichaId")
    suspend fun deleteById(fichaId: Long)
}
