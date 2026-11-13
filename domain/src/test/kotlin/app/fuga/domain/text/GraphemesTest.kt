package app.fuga.domain.text

import app.fuga.domain.support.GRAPHEME_PIECES
import app.fuga.domain.support.graphemePieces
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GraphemesTest {
    private val thumbs = "\uD83D\uDC4D"
    private val flag = "\uD83C\uDDEA\uD83C\uDDF8"
    private val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
    private val eAcute = "e\u0301"

    @Test
    fun specialCasesCountAsOne() {
        assertEquals(0, Graphemes.count(""))
        assertEquals(1, Graphemes.count(thumbs))
        assertEquals(1, Graphemes.count(flag))
        assertEquals(1, Graphemes.count(family))
        assertEquals(1, Graphemes.count(eAcute))
        assertEquals(1, Graphemes.count("\uD83D\uDC4D\uD83C\uDFFD")) // skin-tone modifier
        assertEquals(2, Graphemes.count(flag + flag))
        assertEquals(3, Graphemes.count("a$thumbs$flag"))
    }

    @Test
    fun boundariesStartAtZeroAndEndAtLength() {
        assertEquals(listOf(0), Graphemes.boundaries(""))
        assertEquals(listOf(0, 1, 3, 7), Graphemes.boundaries("a$eAcute$flag"))
    }

    @Test
    fun takeNeverSplitsACluster() {
        val s = "x$family$flag$eAcute"
        assertEquals("", Graphemes.take(s, 0))
        assertEquals("", Graphemes.take(s, -3))
        assertEquals("x$family", Graphemes.take(s, 2))
        assertEquals("x$family$flag", Graphemes.take(s, 3))
        assertEquals(s, Graphemes.take(s, 99))
    }

    // Supports Property 19: the counter and the validator share this function.
    @Test
    fun propertyCountEqualsNumberOfConcatenatedPieces() = propRandom { r ->
        val pieces = r.graphemePieces(0, 100)
        val text = pieces.joinToString("")
        assertEquals(pieces.size, Graphemes.count(text))
        val n = r.nextInt(0, pieces.size + 2)
        assertEquals(pieces.take(n).joinToString(""), Graphemes.take(text, n))
        assertTrue(GRAPHEME_PIECES.all { Graphemes.count(it) == 1 })
    }
}
