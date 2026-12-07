package com.tufdora.libretaoffline.model

/**
 * Ficha principal de la libreta (entidad padre en la relación 1:N).
 */
data class Ficha(
    val id: Long,
    val title: String,
    val subtitle: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)

/**
 * Proyección resumida de una ficha para el listado principal con totales agregados.
 */
data class FichaSummary(
    val id: Long,
    val title: String,
    val subtitle: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val registroCount: Int,
    val totalAmountCents: Long,
)

/**
 * Registro o comprobante asociado a una [Ficha].
 */
data class Registro(
    val id: Long,
    val fichaId: Long,
    val title: String,
    val amountCents: Long?,
    val observation: String,
    val photoPath: String?,
    val occurredAtEpochMillis: Long,
    val createdAtEpochMillis: Long,
)

/**
 * Vista detallada de una [Ficha] junto con su historial cronológico de [Registro]s.
 */
data class FichaDetail(
    val ficha: Ficha,
    val registros: List<Registro>,
) {
    val totalAmountCents: Long
        get() = registros.sumOf { it.amountCents ?: 0L }
}
