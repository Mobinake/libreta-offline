package com.tufdora.libretaoffline.data.local

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.execSQL

/**
 * Migraciones versionadas explícitas de [LibretaDatabase].
 */
object LibretaDatabaseMigrations {

    const val MIGRATION_1_2_SQL: String =
        "ALTER TABLE registros ADD COLUMN category TEXT NOT NULL DEFAULT 'General'"

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(MIGRATION_1_2_SQL)
        }

        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(MIGRATION_1_2_SQL)
        }
    }
}
