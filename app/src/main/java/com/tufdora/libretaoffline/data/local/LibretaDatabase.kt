package com.tufdora.libretaoffline.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Base de datos local Room v2 de Libreta Offline.
 */
@Database(
    entities = [
        FichaEntity::class,
        RegistroEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class LibretaDatabase : RoomDatabase() {
    abstract fun fichaDao(): FichaDao
    abstract fun registroDao(): RegistroDao
}
