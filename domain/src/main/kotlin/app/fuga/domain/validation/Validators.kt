package app.fuga.domain.validation

import app.fuga.domain.model.TextRules
import app.fuga.domain.model.ThresholdConfig
import app.fuga.domain.text.Graphemes

enum class TextProblem { EMPTY, TOO_LONG }

sealed interface TextValidation {
    /** [text] is the trimmed text that is stored. */
    data class Valid(val text: String) : TextValidation
    data class Invalid(val problem: TextProblem) : TextValidation
}

/** Unit in which a text length is counted. */
enum class LengthUnit {
    /** Unicode code points (a surrogate pair counts as 1). */
    CODE_POINTS,

    /** Unicode extended grapheme clusters, the visible characters (D19-N1). Delegates to [Graphemes]. */
    GRAPHEMES,
}

/**
 * Length is counted after `String.trim()` (Kotlin: removes leading and trailing whitespace) in an explicit [LengthUnit].
 * The stored text is the trimmed text. Pure: a rejection leaves the caller's state and typed text untouched.
 */
object TextValidator {
    fun length(text: String, unit: LengthUnit): Int = when (unit) {
        LengthUnit.CODE_POINTS -> text.codePointCount(0, text.length)
        LengthUnit.GRAPHEMES -> Graphemes.count(text)
    }

    fun validate(raw: String, max: Int, unit: LengthUnit): TextValidation {
        val trimmed = raw.trim()
        val count = length(trimmed, unit)
        return when {
            count < 1 -> TextValidation.Invalid(TextProblem.EMPTY)
            count > max -> TextValidation.Invalid(TextProblem.TOO_LONG)
            else -> TextValidation.Valid(trimmed)
        }
    }
}

/**
 * Intention text: 1 to [TextRules.intentionMaxGraphemes] (D19: 80) visible characters after trimming, counted as
 * Unicode extended grapheme clusters (D19-N1). The on-screen counter calls [visibleLength], so the counter and the
 * validation cannot disagree.
 */
class IntentionValidator(private val rules: TextRules = TextRules()) {
    fun validate(raw: String): TextValidation = TextValidator.validate(raw, rules.intentionMaxGraphemes, LengthUnit.GRAPHEMES)

    /** Visible characters of [raw] after trimming: the number shown by the counter and compared with the maximum. */
    fun visibleLength(raw: String): Int = TextValidator.length(raw.trim(), LengthUnit.GRAPHEMES)

    /** Active Intention count limit (D19: 5). Creation or reactivation beyond it is rejected without a state change. */
    fun canActivate(currentActiveCount: Int): Boolean = currentActiveCount < rules.activeIntentionsMax
}

/**
 * Space name: 1 to [TextRules.spaceNameMaxGraphemes] (D19: 50) visible characters after trimming, counted as extended
 * grapheme clusters like Intentions (D19-N2). The future Spaces counter calls [visibleLength].
 */
class SpaceNameValidator(private val rules: TextRules = TextRules()) {
    fun validate(raw: String): TextValidation = TextValidator.validate(raw, rules.spaceNameMaxGraphemes, LengthUnit.GRAPHEMES)

    /** Visible characters of [raw] after trimming: the number shown by the counter and compared with the maximum. */
    fun visibleLength(raw: String): Int = TextValidator.length(raw.trim(), LengthUnit.GRAPHEMES)
}

/**
 * Threshold rules (D2 open: all values injected through [ThresholdConfig]). The Demo Threshold lies outside the normal
 * range on purpose and is never accepted as a normal Threshold (11.9).
 */
class ThresholdValidator(private val config: ThresholdConfig = ThresholdConfig()) {

    fun isValidNormalMinutes(minutes: Int): Boolean = minutes in config.minMinutes..config.maxMinutes

    /** Effective Threshold in seconds: the Demo value if and only if Demo_Mode is active, else the Person's value. */
    fun effectiveThresholdSeconds(personMinutes: Int, demoMode: Boolean): Long {
        require(isValidNormalMinutes(personMinutes)) { "the Person's Threshold is outside the normal range" }
        return if (demoMode) config.demoThresholdSeconds else personMinutes * 60L
    }
}
