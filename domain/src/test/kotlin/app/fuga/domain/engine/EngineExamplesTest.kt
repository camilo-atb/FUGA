package app.fuga.domain.engine

import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.limits.PauseKind
import app.fuga.domain.model.Decision
import app.fuga.domain.model.DecisionInput
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.InvitationAction
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SelectionSource
import app.fuga.domain.model.SessionFacts
import app.fuga.domain.model.SettingsProblem
import app.fuga.domain.model.SettingsValidation
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.UserResponse
import app.fuga.domain.support.Fixtures
import app.fuga.domain.support.UTC
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class EngineExamplesTest {
    private val policy = LimitsPolicy()
    private val settings = LimitsSettings() // 3 per day, 22:00-08:00, Pause 60
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val read = IntentionRef(1, "Read ten pages", true)
    private val walk = IntentionRef(2, "Take a walk", true)

    private fun input(
        duration: Long = 1_000, threshold: Long = 900, now: Long = noon, zone: ZoneId = UTC, state: LimitsState = LimitsState(),
        intentions: List<IntentionRef> = listOf(read, walk), preferred: Long? = null, invited: Boolean = false,
        language: Language = Language.EN, settings: LimitsSettings = this.settings,
    ) = DecisionInput(
        SessionFacts("k", "pkg.app", "Feed", duration, invited), threshold, intentions, preferred, state, settings, now, zone, language, false,
    )

    private fun skipReason(i: DecisionInput) = (Fixtures.engine().decide(i) as Decision.Skip).reason

    @Test
    fun durationEqualToTheThresholdIsProlonged() {
        assertTrue(Fixtures.engine().decide(input(duration = 900, threshold = 900)) is Decision.Invite)
        assertEquals(SkipReason.NOT_PROLONGED, skipReason(input(duration = 899, threshold = 900)))
    }

    @Test
    fun demoThresholdOf15SecondsGivesZeroMinutesAndTheZeroTemplate() {
        val d = Fixtures.engine().decide(input(duration = 15, threshold = 15)) as Decision.Invite
        assertEquals(0, d.facts.thresholdMinutes)
        assertEquals("Back to: Read ten pages - Would you like to pick it up? You have been in Feed for less than a minute.", d.content.body)
    }

    @Test
    fun oneTestPerSkipReason() {
        val key = policy.dateKey(noon, UTC)
        assertEquals(SkipReason.NOT_PROLONGED, skipReason(input(duration = 1)))
        assertEquals(SkipReason.PAUSE_ACTIVE, skipReason(input(state = LimitsState(pausedUntilMs = noon + 1))))
        assertEquals(SkipReason.QUIET_HOURS, skipReason(input(now = Instant.parse("2026-06-01T23:00:00Z").toEpochMilli())))
        assertEquals(SkipReason.DAILY_CAP, skipReason(input(state = LimitsState(dailyCount = 3, dailyDateKey = key))))
        assertEquals(SkipReason.REJECTION_SPACING, skipReason(input(state = LimitsState(consecutiveRejections = 3, rejectionsDateKey = key))))
        assertEquals(SkipReason.ALREADY_INVITED_IN_SESSION, skipReason(input(invited = true)))
        assertEquals(SkipReason.NO_ACTIVE_INTENTION, skipReason(input(intentions = listOf(read.copy(active = false)))))
    }

    @Test
    fun limitsComeBeforeTheNoIntentionPrecondition() {
        val blocked = input(intentions = emptyList(), state = LimitsState(pausedUntilMs = noon + 1))
        assertEquals(SkipReason.PAUSE_ACTIVE, skipReason(blocked))
    }

    @Test
    fun noProviderCallWhenALimitBlocks() {
        val spy = Fixtures.spy()
        Fixtures.engine(spy).decide(input(invited = true))
        Fixtures.engine(spy).decide(input(duration = 1))
        assertEquals(0, spy.calls)
        Fixtures.engine(spy).decide(input())
        assertEquals(1, spy.calls)
    }

    @Test
    fun linkedIntentionUsesItsTemplateAndRotationTheOther() {
        val linked = Fixtures.engine().decide(input(preferred = 2)) as Decision.Invite
        assertEquals("linked_intention", linked.content.templateId)
        assertEquals(SelectionSource.PREFERRED, linked.content.selectionSource)
        assertEquals("Back to: Take a walk - Would you like to pick it up again? It is your intention for this moment.", linked.content.body)
        val rotation = Fixtures.engine().decide(input(state = LimitsState(lastOfferedIntentionId = 1))) as Decision.Invite
        assertEquals("go_back_rotation", rotation.content.templateId)
        assertEquals(2, rotation.content.offeredIntentionId)
        assertEquals(listOf(InvitationAction.VIEW_OPTIONS, InvitationAction.LATER, InvitationAction.NOT_NOW), rotation.content.actions)
    }

    @Test
    fun spanishTemplatesAreUsedForTheSelectedLanguage() {
        val d = Fixtures.engine().decide(input(language = Language.ES, duration = 1_000)) as Decision.Invite
        assertEquals("Volver a: Read ten pages - ¿Quieres retomarlo? Llevas 16 minutos en Feed.", d.content.body)
    }

    @Test
    fun preferredEqualToLastOfferedIsDroppedWhenAnotherIsActive() {
        val d = Fixtures.engine().decide(input(preferred = 1, state = LimitsState(lastOfferedIntentionId = 1))) as Decision.Invite
        assertEquals(2, d.content.offeredIntentionId)
        assertEquals(SelectionSource.ROTATION, d.content.selectionSource)
        val single = Fixtures.engine().decide(input(intentions = listOf(read), preferred = 1, state = LimitsState(lastOfferedIntentionId = 1))) as Decision.Invite
        assertEquals(1, single.content.offeredIntentionId)
    }

    @Test
    fun optionsAreAtMostThreeAndStartWithTheOffered() {
        val ints = (1L..6L).map { IntentionRef(it, "i$it", it != 2L) }
        assertEquals(listOf(4L, 1L, 3L), InvitationOptions.select(ints, 4, 3).map { it.id })
        assertEquals(listOf(1L, 3L, 4L), InvitationOptions.select(ints, null, 3).map { it.id })
    }

    // --- Limits examples ---

    @Test
    fun quietHoursAcrossMidnight() {
        val start = LocalTime.of(22, 0)
        val end = LocalTime.of(8, 0)
        val inside = listOf(LocalTime.of(22, 0), LocalTime.of(23, 59, 59), LocalTime.MIDNIGHT, LocalTime.of(7, 59, 59))
        val outside = listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(21, 59, 59))
        inside.forEach { assertTrue(app.fuga.domain.limits.QuietHours.contains(start, end, it), "$it") }
        outside.forEach { assertTrue(!app.fuga.domain.limits.QuietHours.contains(start, end, it), "$it") }
        // Non-crossing interval
        assertTrue(app.fuga.domain.limits.QuietHours.contains(LocalTime.of(13, 0), LocalTime.of(15, 0), LocalTime.of(13, 0)))
        assertTrue(!app.fuga.domain.limits.QuietHours.contains(LocalTime.of(13, 0), LocalTime.of(15, 0), LocalTime.of(15, 0)))
    }

    @Test
    fun zoneChangeUsesTheZoneInEffectButKeepsStoredKeys() {
        val now = Instant.parse("2026-06-01T23:30:00Z").toEpochMilli()
        val madrid = ZoneId.of("Europe/Madrid") // already 2 June, 01:30
        val state = policy.onDecision(LimitsState(), 1, now, UTC)
        assertEquals("2026-06-01", state.dailyDateKey)
        assertEquals(1, policy.effective(state, now, UTC).dailyCount)
        assertEquals(0, policy.effective(state, now, madrid).dailyCount) // a new local day there
        assertEquals("2026-06-01", state.dailyDateKey) // stored key unchanged
        assertTrue(policy.isQuietHours(settings, now, UTC)) // 23:30 UTC
        assertTrue(policy.isQuietHours(settings, now, madrid)) // 01:30 Madrid
        assertTrue(!policy.isQuietHours(settings, Instant.parse("2026-06-01T07:00:00Z").toEpochMilli(), ZoneId.of("Asia/Kolkata"))) // 12:30
    }

    @Test
    fun threeRejectionsBlockUntilTheNextLocalDay() {
        var s = LimitsState()
        val t = Instant.parse("2026-06-01T20:00:00Z").toEpochMilli()
        repeat(3) { s = policy.onResponse(s, UserResponse.NOT_NOW, t + it, UTC, settings) }
        assertEquals(SkipReason.REJECTION_SPACING, policy.firstBlock(s, settings, t + 10, UTC, false))
        assertEquals(SkipReason.REJECTION_SPACING, policy.firstBlock(s, settings.copy(quietStart = LocalTime.of(3, 0), quietEnd = LocalTime.of(4, 0)), Instant.parse("2026-06-01T23:59:59Z").toEpochMilli(), UTC, false))
        val nextDay = Instant.parse("2026-06-02T09:00:00Z").toEpochMilli()
        assertNull(policy.firstBlock(s, settings, nextDay, UTC, false))
    }

    @Test
    fun laterAndNotDeliveredAreNotRejections_andAcceptedResets() {
        var s = LimitsState()
        s = policy.onResponse(s, UserResponse.NOT_NOW, noon, UTC, settings)
        s = policy.onResponse(s, UserResponse.LATER, noon, UTC, settings)
        s = policy.onResponse(s, UserResponse.NOT_DELIVERED, noon, UTC, settings)
        s = policy.onResponse(s, UserResponse.CLOSED_NO_INTENTION, noon, UTC, settings)
        assertEquals(1, s.consecutiveRejections)
        assertEquals(noon + 3_600_000, s.pausedUntilMs)
        s = policy.onResponse(s, UserResponse.ACCEPTED, noon, UTC, settings)
        assertEquals(0, s.consecutiveRejections)
    }

    @Test
    fun endOfDayPauseAcrossDstIsTheNextLocalMidnight() {
        val madrid = ZoneId.of("Europe/Madrid")
        val now = Instant.parse("2026-03-28T12:00:00Z").toEpochMilli() // the next day is the 23-hour DST day
        val s = policy.pause(LimitsState(), PauseKind.END_OF_DAY, now, madrid, settings)
        assertEquals(Instant.parse("2026-03-28T23:00:00Z").toEpochMilli(), s.pausedUntilMs) // 00:00 on the 29th, CET (+1)
        val now2 = Instant.parse("2026-03-29T12:00:00Z").toEpochMilli()
        val s2 = policy.pause(LimitsState(), PauseKind.END_OF_DAY, now2, madrid, settings)
        assertEquals(Instant.parse("2026-03-29T22:00:00Z").toEpochMilli(), s2.pausedUntilMs) // 00:00 on the 30th, CEST (+2)
    }

    @Test
    fun validationRejectsOutOfRangeValuesWithoutClamping() {
        fun problems(s: LimitsSettings) = (LimitsSettings.validate(s) as? SettingsValidation.Rejected)?.problems
        assertTrue(LimitsSettings.validate(settings) is SettingsValidation.Accepted)
        assertEquals(listOf(SettingsProblem.CAP_OUT_OF_RANGE), problems(settings.copy(dailyCap = 0)))
        assertEquals(listOf(SettingsProblem.CAP_OUT_OF_RANGE), problems(settings.copy(dailyCap = 7)))
        assertEquals(listOf(SettingsProblem.QUIET_START_EQUALS_END), problems(settings.copy(quietEnd = settings.quietStart)))
        assertEquals(listOf(SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE), problems(settings.copy(quietStart = LocalTime.of(8, 0), quietEnd = LocalTime.of(8, 30))))
        assertEquals(listOf(SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE), problems(settings.copy(quietStart = LocalTime.of(8, 0), quietEnd = LocalTime.of(21, 0))))
        assertEquals(listOf(SettingsProblem.PAUSE_OUT_OF_RANGE), problems(settings.copy(pauseMinutes = 14)))
        assertEquals(listOf(SettingsProblem.PAUSE_OUT_OF_RANGE), problems(settings.copy(pauseMinutes = 241)))
        // Range edges are accepted.
        assertTrue(LimitsSettings.validate(LimitsSettings(1, LocalTime.of(8, 0), LocalTime.of(9, 0), 15)) is SettingsValidation.Accepted)
        assertTrue(LimitsSettings.validate(LimitsSettings(6, LocalTime.of(8, 0), LocalTime.of(20, 0), 240)) is SettingsValidation.Accepted)
    }

    @Test
    fun invalidSettingsFailClosed() {
        val key = policy.dateKey(noon, UTC)
        assertEquals(SkipReason.DAILY_CAP, policy.firstBlock(LimitsState(), settings.copy(dailyCap = 0, quietStart = LocalTime.of(1, 0), quietEnd = LocalTime.of(2, 0)), noon, UTC, false))
        assertEquals(SkipReason.QUIET_HOURS, policy.firstBlock(LimitsState(dailyCount = 0, dailyDateKey = key), settings.copy(quietEnd = settings.quietStart), noon, UTC, false))
    }
}
