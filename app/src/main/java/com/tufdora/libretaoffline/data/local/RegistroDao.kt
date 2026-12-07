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

    @Insert
    suspend fun insert(entity: RegistroEntity): Long

    @Update
    suspend fun update(entity: RegistroEntity)

    @Query("DELETE FROM registros WHERE id = :registroId")
    suspend fun deleteById(registroId: Long)
}
