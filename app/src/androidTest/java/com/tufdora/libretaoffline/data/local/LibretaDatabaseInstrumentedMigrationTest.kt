package com.tufdora.libretaoffline.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Test instrumentado con [MigrationTestHelper] para validar la migración `v1 -> v2` en Android.
 */
@RunWith(AndroidJUnit4::class)
class LibretaDatabaseInstrumentedMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        LibretaDatabase::class.java,
    )

    @Test
    fun migrate1To2_preservesDataAndAppliesDefaultCategory() {
        helper.createDatabase(TEST_DB_NAME, 1).apply {
            execSQL(
                """
                INSERT INTO fichas (id, title, subtitle, created_at_epoch_millis, updated_at_epoch_millis)
                VALUES (1, 'Depto 2B', 'Inquilino Juan', 1000, 2000)
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO registros (
                    id, ficha_id, title, amount_cents, observation, photo_path,
                    occurred_at_epoch_millis, created_at_epoch_millis
                ) VALUES (
                    10, 1, 'Pago alquiler', 15000000, 'Efectivo', NULL, 2000, 2000
                )
                """.trimIndent(),
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            2,
            true,
            LibretaDatabaseMigrations.MIGRATION_1_2,
        )

        migratedDb.query("SELECT title, category FROM registros WHERE id = 10").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Pago alquiler", cursor.getString(0))
            assertEquals("General", cursor.getString(1))
        }
        migratedDb.close()
    }

    companion object {
        private const val TEST_DB_NAME = "libreta_migration_test.db"
    }
}
