package app.fuga.domain.text

import java.text.BreakIterator
import java.util.Locale

/**
 * Visible characters of a text, defined as Unicode extended grapheme clusters (owner decision D19-N1).
 * A thumbs-up emoji, a flag (two regional indicators), a ZWJ family sequence and a letter followed by a combining
 * accent each count as 1. Pure and deterministic: it uses [BreakIterator.getCharacterInstance] with [Locale.ROOT]
 * (no default Locale). This is the ONLY place that counts or cuts Intention text; the validator, the on-screen
 * counter and the notification truncation all call it.
 *
 * Caveat (design.md, "Grapheme counting"): on the JVM used for tests, `BreakIterator` follows extended grapheme
 * clusters (JDK 20 and later, confirmed by GraphemesTest on JBR 21). On Android the segmentation depends on the
 * platform's Unicode data (ICU); the official docs only state that `android.icu.text.BreakIterator` is ICU's
 * replacement for `java.text.BreakIterator`, so the exact device behaviour is NOT verified here. Very new emoji
 * sequences can be segmented differently by different Unicode versions, so a JVM result and a device result may
 * differ for them. The device check belongs to the owner's manual review.
 */
object Graphemes {
    /** Number of grapheme clusters in [text]. The empty text has 0. */
    fun count(text: String): Int = boundaries(text).size - 1

    /**
     * Boundary offsets (UTF-16 indices) in increasing order, always starting with 0 and ending with `text.length`.
     * For the empty text: `[0]`.
     */
    fun boundaries(text: String): List<Int> {
        val out = ArrayList<Int>()
        val it = BreakIterator.getCharacterInstance(Locale.ROOT)
        it.setText(text)
        var b = it.first()
        while (b != BreakIterator.DONE) {
            out += b
            b = it.next()
        }
        return out
    }

    /** The first [n] grapheme clusters of [text] (all of it when it has fewer). [n] below 0 counts as 0. */
    fun take(text: String, n: Int): String {
        val b = boundaries(text)
        val k = n.coerceIn(0, b.size - 1)
        return text.substring(0, b[k])
    }
}
