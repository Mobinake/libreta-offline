package com.tufdora.libretaoffline.data.local

import androidx.room.ColumnInfo
import com.tufdora.libretaoffline.model.FichaSummary

/**
 * Tupla de proyección agregada para consultas del listado principal de fichas.
 */
data class FichaSummaryTuple(
    val id: Long,
    val title: String,
    val subtitle: String,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,
    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long,
    @ColumnInfo(name = "registro_count")
    val registroCount: Int,
    @ColumnInfo(name = "total_amount_cents")
    val totalAmountCents: Long,
)

fun FichaSummaryTuple.toModel(): FichaSummary = FichaSummary(
    id = id,
    title = title,
    subtitle = subtitle,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    registroCount = registroCount,
    totalAmountCents = totalAmountCents,
)
