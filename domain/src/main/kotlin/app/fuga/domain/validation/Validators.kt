package app.fuga.domain.validation

import app.fuga.domain.model.TextRules
import app.fuga.domain.model.ThresholdConfig

enum class TextProblem { EMPTY, TOO_LONG }

sealed interface TextValidation {
    /** [text] is the trimmed text that is stored. */
    data class Valid(val text: String) : TextValidation
    data class Invalid(val problem: TextProblem) : TextValidation
}

/**
 * Length is counted in Unicode code points after `String.trim()` (Kotlin: removes leading and trailing whitespace).
 * One emoji outside the BMP (a surrogate pair) counts as 1. The stored text is the trimmed text. Pure: a rejection
 * leaves the caller's state and typed text untouched.
 */
object TextValidator {
    fun validate(raw: String, maxCodePoints: Int): TextValidation {
        val trimmed = raw.trim()
        val count = trimmed.codePointCount(0, trimmed.length)
        return when {
            count < 1 -> TextValidation.Invalid(TextProblem.EMPTY)
            count > maxCodePoints -> TextValidation.Invalid(TextProblem.TOO_LONG)
            else -> TextValidation.Valid(trimmed)
        }
    }
}

/** Intention text: 1 to [TextRules.intentionMaxCodePoints] (D19: 80) after trimming. */
class IntentionValidator(private val rules: TextRules = TextRules()) {
    fun validate(raw: String): TextValidation = TextValidator.validate(raw, rules.intentionMaxCodePoints)

    /** Active Intention count limit (D19: 5). Creation or reactivation beyond it is rejected without a state change. */
    fun canActivate(currentActiveCount: Int): Boolean = currentActiveCount < rules.activeIntentionsMax
}

/** Space name: 1 to [TextRules.spaceNameMaxCodePoints] (D19: 50) after trimming. */
class SpaceNameValidator(private val rules: TextRules = TextRules()) {
    fun validate(raw: String): TextValidation = TextValidator.validate(raw, rules.spaceNameMaxCodePoints)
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
