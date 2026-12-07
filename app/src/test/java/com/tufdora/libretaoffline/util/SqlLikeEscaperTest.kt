package com.tufdora.libretaoffline.util

import org.junit.Assert.assertEquals
import org.junit.Test

class SqlLikeEscaperTest {

    @Test
    fun escapeLike_trimsAndEscapesWildcards() {
        assertEquals("", SqlLikeEscaper.escapeLike("   "))
        assertEquals("100\\%\\_ok\\\\test", SqlLikeEscaper.escapeLike("  100%_ok\\test  "))
    }
}
