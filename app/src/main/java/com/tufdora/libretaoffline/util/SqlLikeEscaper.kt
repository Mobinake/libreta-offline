package com.tufdora.libretaoffline.util

/**
 * Escapa comodines SQLite `LIKE` (`\`, `%`, `_`) usando `\` como carácter de escape.
 */
object SqlLikeEscaper {

    fun escapeLike(raw: String): String =
        raw.trim()
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
}
