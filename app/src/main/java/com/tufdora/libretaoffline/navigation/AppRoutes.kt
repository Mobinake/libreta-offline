package com.tufdora.libretaoffline.navigation

import kotlinx.serialization.Serializable

/**
 * Centinela para argumentos de ruta opcionales (Navigation Compose `LongType` no admite `null`).
 */
const val NO_ID: Long = -1L

/**
 * Destino principal: listado maestro de fichas con búsqueda reactiva.
 */
@Serializable
data object FichasListDestination

/**
 * Destino de detalle de una ficha y su historial de registros (relación 1:N).
 */
@Serializable
data class FichaDetailDestination(
    val fichaId: Long,
)

/**
 * Destino reutilizable de alta o edición de ficha (`fichaId == NO_ID` para alta).
 */
@Serializable
data class FichaFormDestination(
    val fichaId: Long = NO_ID,
)

/**
 * Destino reutilizable de alta o edición de registro hijo (`registroId == NO_ID` para alta).
 */
@Serializable
data class RegistroFormDestination(
    val fichaId: Long,
    val registroId: Long = NO_ID,
)
