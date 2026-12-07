package com.tufdora.libretaoffline.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

/**
 * Operaciones de acceso a datos para la tabla hija `registros`.
 */
@Dao
interface RegistroDao {

    @Query("SELECT * FROM registros WHERE id = :registroId")
    suspend fun getById(registroId: Long): RegistroEntity?

    @Query("SELECT photo_path FROM registros WHERE ficha_id = :fichaId AND photo_path IS NOT NULL")
    suspend fun getPhotoPathsByFichaId(fichaId: Long): List<String>

    @Insert
    suspend fun insert(entity: RegistroEntity): Long

    @Update
    suspend fun update(entity: RegistroEntity)

    @Query("DELETE FROM registros WHERE id = :registroId")
    suspend fun deleteById(registroId: Long)
}
