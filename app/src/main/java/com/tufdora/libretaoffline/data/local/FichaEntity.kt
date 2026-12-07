package com.tufdora.libretaoffline.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tufdora.libretaoffline.model.Ficha

/**
 * Tabla `fichas` en Room (lado `1` de la relación 1:N).
 */
@Entity(tableName = "fichas")
data class FichaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val subtitle: String,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,
    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long,
)

fun FichaEntity.toModel(): Ficha = Ficha(
    id = id,
    title = title,
    subtitle = subtitle,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
)
