package com.tufdora.libretaoffline.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tufdora.libretaoffline.model.Registro
import com.tufdora.libretaoffline.model.RegistroCategory

/**
 * Tabla `registros` en Room (lado `N` de la relación 1:N con borrado en cascada).
 */
@Entity(
    tableName = "registros",
    foreignKeys = [
        ForeignKey(
            entity = FichaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ficha_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["ficha_id"]),
    ],
)
data class RegistroEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "ficha_id")
    val fichaId: Long,
    val title: String,
    @ColumnInfo(name = "amount_cents")
    val amountCents: Long?,
    val observation: String,
    @ColumnInfo(name = "photo_path")
    val photoPath: String?,
    @ColumnInfo(name = "occurred_at_epoch_millis")
    val occurredAtEpochMillis: Long,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,
    @ColumnInfo(name = "category", defaultValue = "'General'")
    val category: String = RegistroCategory.DEFAULT_LABEL,
)

fun RegistroEntity.toModel(): Registro = Registro(
    id = id,
    fichaId = fichaId,
    title = title,
    amountCents = amountCents,
    observation = observation,
    photoPath = photoPath,
    occurredAtEpochMillis = occurredAtEpochMillis,
    createdAtEpochMillis = createdAtEpochMillis,
    category = category,
)
