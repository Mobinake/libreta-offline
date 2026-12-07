package com.tufdora.libretaoffline.data.local

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Prueba real de la migración Room `v1 -> v2` sobre SQLite nativo ([BundledSQLiteDriver])
 * validando preservación de datos, valor por defecto `'General'`, esquema `2.json` y `CASCADE`.
 */
class LibretaDatabaseMigrationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun migrate1To2_preservesExistingDataAppliesDefaultCategoryAndMatchesSchemaV2() = runTest {
        val schemaV1 = loadSchema(version = 1)
        val schemaV2 = loadSchema(version = 2)

        val connection = BundledSQLiteDriver().open(":memory:")
        try {
            connection.execSQL("PRAGMA foreign_keys = ON")

            schemaV1.database.entities.forEach { entity ->
                connection.execSQL(entity.createSql.replace("\${TABLE_NAME}", entity.tableName))
                entity.indices.forEach { index ->
                    connection.execSQL(index.createSql.replace("\${TABLE_NAME}", entity.tableName))
                }
            }
            schemaV1.database.setupQueries.forEach { query ->
                connection.execSQL(query)
            }

            // Insertar datos v1 antes de migrar
            connection.execSQL(
                """
                INSERT INTO fichas (id, title, subtitle, created_at_epoch_millis, updated_at_epoch_millis)
                VALUES
                    (1, 'Depto 2B', 'Inquilino Juan', 1000, 2000),
                    (2, 'Caja taller', 'Insumos', 1000, 1500)
                """.trimIndent(),
            )
            connection.execSQL(
                """
                INSERT INTO registros (
                    id, ficha_id, title, amount_cents, observation, photo_path,
                    occurred_at_epoch_millis, created_at_epoch_millis
                ) VALUES
                    (10, 1, 'Pago diciembre', 18000000, 'Transferencia', 'photos/p10.jpg', 2000, 2000),
                    (11, 2, 'Nota entrega', NULL, 'Sin importe', NULL, 1500, 1500)
                """.trimIndent(),
            )

            // Ejecutar migración 1 -> 2
            LibretaDatabaseMigrations.MIGRATION_1_2.migrate(connection)

            // Verificar que los registros previos siguen intactos con category = 'General'
            val migratedRows = mutableListOf<Triple<Long, String, String>>()
            connection.prepare(
                "SELECT id, title, category FROM registros ORDER BY id ASC",
            ).use { stmt ->
                while (stmt.step()) {
                    migratedRows.add(
                        Triple(
                            stmt.getLong(0),
                            stmt.getText(1),
                            stmt.getText(2),
                        ),
                    )
                }
            }
            assertEquals(
                listOf(
                    Triple(10L, "Pago diciembre", "General"),
                    Triple(11L, "Nota entrega", "General"),
                ),
                migratedRows,
            )

            // Verificar inserción v2 con categoría explícita
            connection.execSQL(
                """
                INSERT INTO registros (
                    id, ficha_id, title, amount_cents, observation, photo_path,
                    occurred_at_epoch_millis, created_at_epoch_millis, category
                ) VALUES (
                    12, 1, 'Expensas enero', 4500000, 'Pagado', NULL, 3000, 3000, 'Pago'
                )
                """.trimIndent(),
            )

            connection.prepare("SELECT category FROM registros WHERE id = 12").use { stmt ->
                assertTrue(stmt.step())
                assertEquals("Pago", stmt.getText(0))
            }

            // Verificar columnas, tipos, NOT NULL y defaultValue contra el esquema exportado 2.json
            val expectedColumns = schemaV2.database.entities
                .first { it.tableName == "registros" }
                .fields
                .associateBy { it.columnName }

            val actualColumns = mutableMapOf<String, TableColumnInfo>()
            connection.prepare("PRAGMA table_info(registros)").use { stmt ->
                while (stmt.step()) {
                    val name = stmt.getText(1)
                    val type = stmt.getText(2)
                    val notNull = stmt.getLong(3) == 1L
                    val defaultValue = if (stmt.isNull(4)) null else stmt.getText(4)
                    actualColumns[name] = TableColumnInfo(type, notNull, defaultValue)
                }
            }

            assertEquals(expectedColumns.keys, actualColumns.keys)
            expectedColumns.forEach { (colName, expectedField) ->
                val actual = actualColumns.getValue(colName)
                assertEquals("Tipo en $colName", expectedField.affinity, actual.type)
                assertEquals("NotNull en $colName", expectedField.notNull, actual.notNull)
                assertEquals("Default en $colName", expectedField.defaultValue, actual.defaultValue)
            }

            // Verificar que ON DELETE CASCADE sigue activo después de migrar
            connection.execSQL("DELETE FROM fichas WHERE id = 1")
            connection.prepare("SELECT COUNT(*) FROM registros WHERE ficha_id = 1").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(0L, stmt.getLong(0))
            }
            connection.prepare("SELECT COUNT(*) FROM registros WHERE ficha_id = 2").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(1L, stmt.getLong(0))
            }
        } finally {
            connection.close()
        }
    }

    private fun loadSchema(version: Int): RoomSchemaFile {
        val relative = "schemas/com.tufdora.libretaoffline.data.local.LibretaDatabase/$version.json"
        val file = listOf(File(relative), File("app/$relative")).firstOrNull { it.exists() }
            ?: error("No se encontró el archivo de esquema Room $relative")
        return json.decodeFromString<RoomSchemaFile>(file.readText())
    }

    private data class TableColumnInfo(
        val type: String,
        val notNull: Boolean,
        val defaultValue: String?,
    )

    @Serializable
    private data class RoomSchemaFile(
        val database: RoomDatabaseSchema,
    )

    @Serializable
    private data class RoomDatabaseSchema(
        val version: Int,
        val entities: List<RoomEntitySchema>,
        val setupQueries: List<String> = emptyList(),
    )

    @Serializable
    private data class RoomEntitySchema(
        val tableName: String,
        val createSql: String,
        val fields: List<RoomFieldSchema>,
        val indices: List<RoomIndexSchema> = emptyList(),
    )

    @Serializable
    private data class RoomFieldSchema(
        val columnName: String,
        val affinity: String,
        val notNull: Boolean = false,
        val defaultValue: String? = null,
    )

    @Serializable
    private data class RoomIndexSchema(
        val createSql: String,
    )
}
