package app.fuga.domain.model

import java.time.LocalTime

/**
 * Starting values for injected parameters. This is the ONLY place where such numbers are written.
 * Domain logic never reads this object; callers pass the values in through the config classes.
 *
 * Status of each group:
 * - D2 values (tolerance, Threshold, Demo Threshold, polling): PROVISIONAL, D2 open. Source: PoC-1 and PoC-2,
 *   single device. Not measured facts about other devices.
 * - D18 values (limits): approved by the owner (D18 closed).
 * - D19 values (text lengths, active maximum, options): approved (D19 closed).
 * - Values with no number yet (minimum wait between ticks, slow polling interval) are [PENDING: PoC-3, PoC-4]
 *   and have no default here on purpose.
 */
object DomainDefaults {
    // --- D2 (open, PROVISIONAL: PoC-1/PoC-2) ---
    const val PROVISIONAL_TOLERANCE_MS: Long = 30_000
    const val PROVISIONAL_THRESHOLD_MINUTES: Int = 15
    const val PROVISIONAL_THRESHOLD_MIN_MINUTES: Int = 5
    const val PROVISIONAL_THRESHOLD_MAX_MINUTES: Int = 120
    const val PROVISIONAL_DEMO_THRESHOLD_SECONDS: Long = 15
    const val PROVISIONAL_POLLING_NORMAL_MS: Long = 10_000
    const val PROVISIONAL_POLLING_DEMO_MS: Long = 1_000

    // --- D18 (closed) ---
    const val DAILY_CAP: Int = 3
    const val PAUSE_MINUTES: Int = 60
    const val LATER_PAUSE_MINUTES: Int = 60
    const val REJECTIONS_BEFORE_SPACING: Int = 3
    val QUIET_START: LocalTime = LocalTime.of(22, 0)
    val QUIET_END: LocalTime = LocalTime.of(8, 0)

    // --- Demo limits profile (owner approved 21 Nov 2026, within the D18 ranges; affects only the demonstration) ---
    const val DEMO_DAILY_CAP: Int = 6
    val DEMO_QUIET_START: LocalTime = LocalTime.of(4, 0)
    val DEMO_QUIET_END: LocalTime = LocalTime.of(5, 0)

    // --- D19 (closed) ---
    // Intention maximum: visible characters = Unicode extended grapheme clusters (D19-N1, closed 10 Nov 2026).
    const val INTENTION_MAX_GRAPHEMES: Int = 80
    const val ACTIVE_INTENTIONS_MAX: Int = 5
    const val OPTIONS_MAX: Int = 3
    const val SPACE_NAME_MAX_GRAPHEMES: Int = 50

    /** Maximum number of Spaces (owner decision 15 Nov 2026, closes PoC-8). */
    const val SPACES_MAX: Int = 5

    /**
     * Wait for a tag during Space registration (design "Registration state machine"). 30 s.
     * PROVISIONAL: owner 14 Nov 2026, not measured. Injected from AppContainer; never read inside the state machine.
     */
    const val REGISTRATION_TIMEOUT_MS: Long = 30_000

    // --- Design values (design.md, Template catalog / DD3) ---
    const val BODY_MAX_CODE_POINTS: Int = 160
    const val APP_NAME_MAX_CODE_POINTS: Int = 40
    const val ARRIVAL_LINK_WINDOW_MINUTES: Int = 60

    /**
     * How long the neutral "visit noted" message stays (9.4; PoC-8 probe median 75 ms). Changed from 2 s to 3 s on
     * 28 Nov 2026 by the owner after the P0 device review (F10): 2 s was too short to read. Injected from AppContainer.
     */
    const val ARRIVAL_MESSAGE_MS: Long = 3_000

    /**
     * Two reads of the same Space closer than this are one touch (a repeated delivery of the same intent, onCreate plus
     * onNewIntent, a tag held in the field). PROVISIONAL: chosen by the agent, not measured, not owner-approved yet.
     * Injected from AppContainer; never read inside the domain classes.
     */
    const val ARRIVAL_DEBOUNCE_MS: Long = 5_000

    /** History retention (10.8, closed by the requirement): records older than 90 days are removed. Injected from AppContainer. */
    const val HISTORY_RETENTION_DAYS: Int = 90

    /**
     * The most entries the History list shows (newest first). PROVISIONAL: chosen by the agent, not owner-approved. At the
     * daily cap (3) and 90 days of retention the Invitation records alone stay under 300, so the cap is a safety bound for
     * Arrivals; older entries are not hidden by it for long because retention removes them. Injected from AppContainer.
     */
    const val HISTORY_LIST_CAP: Int = 1_000
}

/**
 * Interruption tolerance (D2 open). Injected. The screen-off rule is not a parameter: screen off
 * always ends the Session with no tolerance.
 */
data class SessionPolicy(
    /** PROVISIONAL D2 open: 30 000 ms (PoC-1/PoC-2, single device). */
    val toleranceMs: Long = DomainDefaults.PROVISIONAL_TOLERANCE_MS,
) {
    init {
        require(toleranceMs >= 0) { "toleranceMs must not be negative" }
    }
}

/**
 * Threshold configuration (D2 open, PROVISIONAL). The normal range and the Demo Threshold are kept apart on
 * purpose: the Demo value is outside the normal range and valid only in Demo_Mode (11.9).
 */
data class ThresholdConfig(
    val defaultMinutes: Int = DomainDefaults.PROVISIONAL_THRESHOLD_MINUTES,
    val minMinutes: Int = DomainDefaults.PROVISIONAL_THRESHOLD_MIN_MINUTES,
    val maxMinutes: Int = DomainDefaults.PROVISIONAL_THRESHOLD_MAX_MINUTES,
    val demoThresholdSeconds: Long = DomainDefaults.PROVISIONAL_DEMO_THRESHOLD_SECONDS,
) {
    init {
        require(minMinutes in 1..maxMinutes) { "invalid normal Threshold range" }
        require(defaultMinutes in minMinutes..maxMinutes) { "default Threshold outside the range" }
        require(demoThresholdSeconds > 0) { "demo Threshold must be positive" }
        require(demoThresholdSeconds < minMinutes * 60L || demoThresholdSeconds > maxMinutes * 60L) {
            "the Demo Threshold must lie outside the normal range"
        }
    }
}

/**
 * Polling configuration (D2 open, DD6). Data only: the loop in :app reads it.
 *
 * @property intervalMs polling interval with an Observed_App in the foreground (PROVISIONAL: 10 s normal, 1 s Demo).
 * @property slowIntervalMs interval with the screen on and no Observed_App in the foreground; null means
 *   "same as [intervalMs]" until PoC-3/PoC-4 give a value [PENDING: PoC-3, PoC-4].
 * @property minWaitMs lower bound for the next wait [PENDING: PoC-3, PoC-4]; 0 means no lower bound.
 */
data class PollingConfig(
    val intervalMs: Long,
    val slowIntervalMs: Long? = null,
    val minWaitMs: Long = 0,
) {
    init {
        require(intervalMs > 0) { "intervalMs must be positive" }
        require(slowIntervalMs == null || slowIntervalMs > 0) { "slowIntervalMs must be positive" }
        require(minWaitMs >= 0) { "minWaitMs must not be negative" }
    }

    companion object {
        /** PROVISIONAL (D2 open): 10 s. */
        fun provisionalNormal() = PollingConfig(DomainDefaults.PROVISIONAL_POLLING_NORMAL_MS)

        /** PROVISIONAL (D2 open): 1 s. */
        fun provisionalDemo() = PollingConfig(DomainDefaults.PROVISIONAL_POLLING_DEMO_MS)
    }
}

/** Approved ranges for configurable limits (D18, design "Limit ranges"). The 3-Rejection rule and the Later pause are fixed in [LimitRules]. */
data class LimitRanges(
    val capMin: Int = 1,
    val capMax: Int = 6,
    val quietMinMinutes: Int = 60,
    val quietMaxMinutes: Int = 720,
    val pauseMinMinutes: Int = 15,
    val pauseMaxMinutes: Int = 240,
) {
    init {
        require(capMin >= 1 && capMax >= capMin) { "invalid cap range" }
        require(quietMinMinutes >= 1 && quietMaxMinutes >= quietMinMinutes && quietMaxMinutes < 1440) { "invalid quiet range" }
        require(pauseMinMinutes >= 1 && pauseMaxMinutes >= pauseMinMinutes) { "invalid pause range" }
    }
}

/**
 * The limits profile used ONLY while Demo_Mode is active (owner approval, 21 Nov 2026; 11.7). It has its own daily cap, quiet
 * window and Pause length, and its own counters (a separate Demo LimitState). The "Later" Pause (60 minutes) and the
 * 3-Rejection rule are the normal [LimitRules]: they are not part of the profile. It never disables a limit: the constructor
 * runs the same validation as 8.10 and 8.11 and refuses a value outside [ranges].
 */
class DemoLimitsProfile(
    val dailyCap: Int = DomainDefaults.DEMO_DAILY_CAP,
    val quietStart: LocalTime = DomainDefaults.DEMO_QUIET_START,
    val quietEnd: LocalTime = DomainDefaults.DEMO_QUIET_END,
    val pauseMinutes: Int = DomainDefaults.PAUSE_MINUTES,
    ranges: LimitRanges = LimitRanges(),
) {
    /** The settings the planner uses in Demo_Mode. */
    val settings: LimitsSettings = LimitsSettings(dailyCap, quietStart, quietEnd, pauseMinutes)

    init {
        val result = LimitsSettings.validate(settings, ranges)
        require(result is SettingsValidation.Accepted) { "the Demo limits profile is outside the D18 ranges" }
    }
}

/**
 * Which [LimitsSettings] apply to a decision: the Person's [normal] settings, or the [demo] profile while Demo_Mode is on.
 * Both are injected (AppContainer); nothing here is a literal.
 */
class LimitProfiles(private val normalSource: () -> LimitsSettings, val demo: DemoLimitsProfile = DemoLimitsProfile()) {
    constructor(normal: LimitsSettings = LimitsSettings(), demo: DemoLimitsProfile = DemoLimitsProfile()) : this({ normal }, demo)

    /** The Person's stored settings, read once per call (a snapshot per decision). The Demo profile never reads them. */
    val normal: LimitsSettings get() = normalSource()

    fun settingsFor(demoMode: Boolean): LimitsSettings = if (demoMode) demo.settings else normal
}

/**
 * Limit rules that are not configurable by the Person (D18) but are still injected, never literals in logic.
 */
data class LimitRules(
    val laterPauseMinutes: Int = DomainDefaults.LATER_PAUSE_MINUTES,
    val rejectionsBeforeSpacing: Int = DomainDefaults.REJECTIONS_BEFORE_SPACING,
) {
    init {
        require(laterPauseMinutes > 0) { "laterPauseMinutes must be positive" }
        require(rejectionsBeforeSpacing >= 1) { "rejectionsBeforeSpacing must be at least 1" }
    }
}

/** Text and count rules (D19, design). */
data class TextRules(
    val intentionMaxGraphemes: Int = DomainDefaults.INTENTION_MAX_GRAPHEMES,
    val spaceNameMaxGraphemes: Int = DomainDefaults.SPACE_NAME_MAX_GRAPHEMES,
    val activeIntentionsMax: Int = DomainDefaults.ACTIVE_INTENTIONS_MAX,
    val optionsMax: Int = DomainDefaults.OPTIONS_MAX,
    val bodyMaxCodePoints: Int = DomainDefaults.BODY_MAX_CODE_POINTS,
    val appNameMaxCodePoints: Int = DomainDefaults.APP_NAME_MAX_CODE_POINTS,
)
