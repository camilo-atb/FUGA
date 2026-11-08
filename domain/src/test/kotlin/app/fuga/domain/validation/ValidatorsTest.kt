package app.fuga.domain.validation

import app.fuga.domain.model.ThresholdConfig
import app.fuga.domain.support.propRandom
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

    // Feature: fuga-mvp, Property 19: Intention text validation
    // **Validates: Requirements 5.1, 5.2, 5.3, 5.5, 9.15**
    @Test
    fun property19_validationMatchesCodePointCountOfTrimmedText() = propRandom { r ->
        val s = r.unicodeText(0, 120)
        val trimmed = s.trim()
        val n = trimmed.codePoints().count().toInt()
        val result = intentions.validate(s)
        if (n in 1..80) assertEquals(TextValidation.Valid(trimmed), result) else assertFalse(result is TextValidation.Valid)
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
