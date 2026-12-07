package com.tufdora.libretaoffline.data.local

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Relación 1:N entre una [FichaEntity] y su lista de [RegistroEntity].
 */
data class FichaWithRegistros(
    @Embedded
    val ficha: FichaEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "ficha_id",
    )
    val registros: List<RegistroEntity>,
)
