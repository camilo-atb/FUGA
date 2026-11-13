package app.fuga.domain.validation

import app.fuga.domain.model.ThresholdConfig
import app.fuga.domain.support.GRAPHEME_PIECES
import app.fuga.domain.support.graphemePieces
import app.fuga.domain.support.propRandom
import app.fuga.domain.support.visibleCountOfTrimmed
import app.fuga.domain.support.unicodeText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ValidatorsTest {
    private val intentions = IntentionValidator()
    private val spaces = SpaceNameValidator()

    @Test
    fun intentionAcceptsOneToEightyCodePointsAfterTrimming() {
        assertEquals(TextValidation.Valid("Read"), intentions.validate("  Read \n"))
        assertEquals(TextValidation.Invalid(TextProblem.EMPTY), intentions.validate("   "))
        assertEquals(TextValidation.Invalid(TextProblem.EMPTY), intentions.validate(""))
        assertTrue(intentions.validate("a".repeat(80)) is TextValidation.Valid)
        assertEquals(TextValidation.Invalid(TextProblem.TOO_LONG), intentions.validate("a".repeat(81)))
        assertTrue(intentions.validate("  " + "a".repeat(80) + "  ") is TextValidation.Valid) // spaces do not count
    }

    @Test
    fun surrogatePairsCountAsOneCharacter() {
        assertTrue(intentions.validate("😀".repeat(80)) is TextValidation.Valid)
        assertEquals(TextValidation.Invalid(TextProblem.TOO_LONG), intentions.validate("😀".repeat(81)))
        assertTrue(spaces.validate("😀".repeat(50)) is TextValidation.Valid)
        assertEquals(TextValidation.Invalid(TextProblem.TOO_LONG), spaces.validate("😀".repeat(51)))
    }

    private val thumbs = "\uD83D\uDC4D"
    private val flag = "\uD83C\uDDEA\uD83C\uDDF8"
    private val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
    private val eAcute = "e\u0301"

    private fun assertVisible(expected: Int, text: String, accepted: Boolean) {
        assertEquals(expected, intentions.visibleLength(text), "visible length")
        val r = intentions.validate(text)
        if (accepted) assertEquals(TextValidation.Valid(text.trim()), r)
        else assertEquals(TextValidation.Invalid(TextProblem.TOO_LONG), r)
    }

    // D19-N1 exact owner cases: count and accept/reject at 80.
    @Test
    fun d19n1_79LettersPlusThumbsUpIs80Accepted() = assertVisible(80, "a".repeat(79) + thumbs, true)

    @Test
    fun d19n1_80LettersPlusThumbsUpIs81Rejected() = assertVisible(81, "a".repeat(80) + thumbs, false)

    @Test
    fun d19n1_79LettersPlusFlagIs80Accepted() = assertVisible(80, "a".repeat(79) + flag, true)

    @Test
    fun d19n1_79LettersPlusFamilyZwjIs80Accepted() = assertVisible(80, "a".repeat(79) + family, true)

    @Test
    fun d19n1_79LettersPlusLetterWithCombiningAccentIs80Accepted() = assertVisible(80, "a".repeat(79) + eAcute, true)

    @Test
    fun d19n1_emptyAndOnlySpacesAreRejectedAsEmpty() {
        assertEquals(TextValidation.Invalid(TextProblem.EMPTY), intentions.validate(""))
        assertEquals(TextValidation.Invalid(TextProblem.EMPTY), intentions.validate("     "))
        assertEquals(0, intentions.visibleLength("   "))
    }

    @Test
    fun d19n1_leadingAndTrailingSpacesAreCountedAfterTrim() {
        assertVisible(80, "   " + "a".repeat(79) + thumbs + "  ", true)
        assertVisible(81, "  " + "a".repeat(81) + "   ", false)
    }

    @Test
    fun d19n1_exactly80VisibleAccepted_81Rejected() {
        assertVisible(80, "b".repeat(80), true)
        assertVisible(81, "b".repeat(81), false)
        assertVisible(80, thumbs.repeat(80), true) // 160 UTF-16 units, 80 visible characters
        assertVisible(81, flag.repeat(81), false)
    }

    @Test
    fun d19n1_spaceNameKeepsCodePointsUntilD19N2IsDecided() {
        assertTrue(spaces.validate("a".repeat(48) + flag) is TextValidation.Valid) // 48 + 2 code points = 50
        assertEquals(TextValidation.Invalid(TextProblem.TOO_LONG), spaces.validate("a".repeat(49) + flag)) // 51 code points (50 graphemes)
    }

    // Feature: fuga-mvp, Property 19: Intention text validation
    // **Validates: Requirements 5.1, 5.2, 5.3, 5.5, 9.15** (D19-N1: visible characters = extended grapheme clusters)
    @Test
    fun property19_validationMatchesGraphemeCountOfTrimmedText() = propRandom { r ->
        val pieces = (if (r.nextInt(4) == 0) List(r.nextInt(70, 92)) { GRAPHEME_PIECES.random(r) } else r.graphemePieces(0, 100))
        val lead = " ".repeat(r.nextInt(0, 3))
        val trail = "\n".repeat(r.nextInt(0, 3)) + " ".repeat(r.nextInt(0, 3))
        val raw = lead + pieces.joinToString("") + trail
        val n = visibleCountOfTrimmed(pieces) // independent oracle: one per piece, edge spaces dropped
        assertEquals(n, intentions.visibleLength(raw))
        val result = intentions.validate(raw)
        if (n in 1..80) assertEquals(TextValidation.Valid(raw.trim()), result)
        else assertEquals(TextValidation.Invalid(if (n < 1) TextProblem.EMPTY else TextProblem.TOO_LONG), result)
    }

    // Space name stays in code points (D19-N1 does not cover it; D19-N2 open).
    @Test
    fun spaceNameValidationMatchesCodePointCountOfTrimmedText() = propRandom { r ->
        val s = r.unicodeText(0, 120)
        val trimmed = s.trim()
        val n = trimmed.codePoints().count().toInt()
        val space = spaces.validate(s)
        if (n in 1..50) assertEquals(TextValidation.Valid(trimmed), space) else assertFalse(space is TextValidation.Valid)
    }
    @Test
    fun maximumOfFiveActiveIntentions() {
        assertTrue(intentions.canActivate(4))
        assertFalse(intentions.canActivate(5))
    }

    @Test
    fun demoThresholdIsOutsideTheNormalRangeAndNeverNormal() {
        val v = ThresholdValidator()
        assertTrue(v.isValidNormalMinutes(5) && v.isValidNormalMinutes(120) && v.isValidNormalMinutes(15))
        assertFalse(v.isValidNormalMinutes(4) || v.isValidNormalMinutes(121) || v.isValidNormalMinutes(0))
        assertEquals(900, v.effectiveThresholdSeconds(15, demoMode = false))
        assertEquals(15, v.effectiveThresholdSeconds(15, demoMode = true))
        assertEquals(900, v.effectiveThresholdSeconds(15, demoMode = false)) // turning Demo off restores the Person's value
        assertThrows(IllegalArgumentException::class.java) { ThresholdConfig(demoThresholdSeconds = 600) } // inside the range
    }
}
