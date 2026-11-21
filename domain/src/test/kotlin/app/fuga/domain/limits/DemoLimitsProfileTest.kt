package app.fuga.domain.limits

import app.fuga.domain.invitation.EvaluationRequest
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.invitation.Plan
import app.fuga.domain.invitation.SessionKeys
import app.fuga.domain.model.DemoLimitsProfile
import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitProfiles
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.UserResponse
import app.fuga.domain.support.Fixtures
import app.fuga.domain.support.UTC
import app.fuga.domain.support.limitsState
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** The Demo limits profile (owner approval 21 Nov 2026): values, quiet window, cap and the separate Demo state. */
class DemoLimitsProfileTest {
    private val policy = LimitsPolicy()
    private val planner = InvitationPlanner(Fixtures.engine())
    private val profiles = LimitProfiles()
    private val intentions = listOf(IntentionRef(1, "Read ten pages", true), IntentionRef(2, "Take a walk", true))
    private fun ms(iso: String) = Instant.parse(iso).toEpochMilli()
    private val noon = ms("2026-06-01T12:00:00Z")

    private fun request(demo: Boolean, now: Long, zone: ZoneId = UTC, session: Int = 0) = EvaluationRequest(
        sessionKey = SessionKeys.of("pkg.app", 1_000L + session), appId = "pkg.app", appDisplayName = "Feed",
        durationSeconds = 900, thresholdSeconds = if (demo) 15 else 900, alreadyInvited = false, intentions = intentions,
        preferredIntentionId = null, limits = LimitsState(), settings = LimitsSettings(), nowMs = now, zone = zone,
        language = Language.EN, demo = demo,
    )

    /** Plans against [book] and stores an Invite's new state in the row of its mode only. */
    private fun step(book: LimitsBook, demo: Boolean, now: Long, zone: ZoneId = UTC, session: Int = 0): Pair<Plan, LimitsBook> {
        val plan = planner.plan(request(demo, now, zone, session), book, profiles)
        return plan to if (plan is Plan.Invite) book.with(demo, plan.limitsAfter) else book
    }

    private fun reason(plan: Plan) = (plan as Plan.Skip).reason

    // --- the profile ---

    @Test
    fun theProfileHasTheApprovedValuesAndTheNormalSettingsAreUnchanged() {
        val demo = profiles.settingsFor(true)
        assertEquals(6, demo.dailyCap)
        assertEquals(LocalTime.of(4, 0), demo.quietStart)
        assertEquals(LocalTime.of(5, 0), demo.quietEnd)
        assertEquals(LimitsSettings(), profiles.settingsFor(false))
        assertEquals(3, profiles.settingsFor(false).dailyCap)
        assertEquals(LocalTime.of(22, 0), profiles.settingsFor(false).quietStart)
        assertEquals(LocalTime.of(8, 0), profiles.settingsFor(false).quietEnd)
        assertEquals(DomainDefaults.DEMO_DAILY_CAP, demo.dailyCap)
    }

    @Test
    fun aProfileOutsideTheD18RangesIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { DemoLimitsProfile(dailyCap = 7) }
        assertThrows(IllegalArgumentException::class.java) { DemoLimitsProfile(dailyCap = 0) }
        assertThrows(IllegalArgumentException::class.java) { DemoLimitsProfile(quietStart = LocalTime.of(4, 0), quietEnd = LocalTime.of(4, 30)) }
        assertThrows(IllegalArgumentException::class.java) { DemoLimitsProfile(quietStart = LocalTime.of(4, 0), quietEnd = LocalTime.of(4, 0)) }
        assertThrows(IllegalArgumentException::class.java) { DemoLimitsProfile(quietStart = LocalTime.of(0, 0), quietEnd = LocalTime.of(13, 0)) }
    }

    // --- quiet hours of the Demo window (does not cross midnight) ---

    @Test
    fun theDemoWindowIncludesFourOClockAndExcludesFiveOClock() {
        val s = DomainDefaults.DEMO_QUIET_START
        val e = DomainDefaults.DEMO_QUIET_END
        assertFalse(QuietHours.contains(s, e, LocalTime.of(3, 59, 59)))
        assertTrue(QuietHours.contains(s, e, LocalTime.of(4, 0)))
        assertTrue(QuietHours.contains(s, e, LocalTime.of(4, 59, 59)))
        assertFalse(QuietHours.contains(s, e, LocalTime.of(5, 0)))
        assertFalse(QuietHours.contains(s, e, LocalTime.of(23, 0))) // the normal window's hours are free in the Demo window
        assertEquals(3_600L, QuietHours.lengthSeconds(s, e))
    }

    @Test
    fun quietHoursOfEachModeAtTheSameInstant() {
        val book = LimitsBook()
        // 22:30: normal is quiet (22:00 to 08:00, crossing midnight), Demo is not.
        assertEquals(SkipReason.QUIET_HOURS, reason(step(book, false, ms("2026-06-01T22:30:00Z")).first))
        assertTrue(step(book, true, ms("2026-06-01T22:30:00Z")).first is Plan.Invite)
        // 04:30: both are quiet. 06:00: normal is quiet, Demo is not. 12:00: neither.
        assertEquals(SkipReason.QUIET_HOURS, reason(step(book, true, ms("2026-06-02T04:30:00Z")).first))
        assertEquals(SkipReason.QUIET_HOURS, reason(step(book, false, ms("2026-06-02T04:30:00Z")).first))
        assertEquals(SkipReason.QUIET_HOURS, reason(step(book, false, ms("2026-06-02T06:00:00Z")).first))
        assertTrue(step(book, true, ms("2026-06-02T06:00:00Z")).first is Plan.Invite)
        assertTrue(step(book, true, noon).first is Plan.Invite)
        assertTrue(step(book, false, noon).first is Plan.Invite)
    }

    @Test
    fun theDemoWindowFollowsTheZoneInEffect() {
        val madrid = ZoneId.of("Europe/Madrid")
        val instant = ms("2026-06-01T02:30:00Z") // 04:30 in Madrid (UTC+2), 02:30 in UTC
        assertEquals(SkipReason.QUIET_HOURS, reason(step(LimitsBook(), true, instant, madrid).first))
        assertTrue(step(LimitsBook(), true, instant, UTC).first is Plan.Invite)
        // New York is UTC-4 in June: 08:30Z is 04:30 there.
        assertEquals(SkipReason.QUIET_HOURS, reason(step(LimitsBook(), true, ms("2026-06-01T08:30:00Z"), ZoneId.of("America/New_York")).first))
    }

    @Test
    fun theDemoWindowBoundariesHoldAcrossDaylightSavingChanges() {
        val madrid = ZoneId.of("Europe/Madrid")
        fun quiet(iso: String) = policy.isQuietHours(profiles.settingsFor(true), ms(iso), madrid)
        // 2026-03-29: clocks go from 02:00 to 03:00 (UTC+1 becomes UTC+2). 04:00 local = 02:00Z.
        assertFalse(quiet("2026-03-29T01:59:59Z")) // 03:59:59
        assertTrue(quiet("2026-03-29T02:00:00Z")) // 04:00:00
        assertTrue(quiet("2026-03-29T02:59:59Z"))
        assertFalse(quiet("2026-03-29T03:00:00Z")) // 05:00:00
        // 2026-10-25: clocks go from 03:00 back to 02:00 (UTC+2 becomes UTC+1). 04:00 local = 03:00Z.
        assertFalse(quiet("2026-10-25T02:59:59Z")) // 03:59:59
        assertTrue(quiet("2026-10-25T03:00:00Z")) // 04:00:00
        assertFalse(quiet("2026-10-25T04:00:00Z")) // 05:00:00
    }

    // --- the cap ---

    @Test
    fun theDemoCapIsSixTheSixthPassesAndTheSeventhIsBlocked() {
        var book = LimitsBook()
        repeat(6) { i ->
            val (plan, next) = step(book, true, noon + i * 1_000L, session = i)
            assertTrue(plan is Plan.Invite, "invitation ${i + 1}")
            book = next
        }
        assertEquals(6, book.demo.dailyCount)
        assertEquals(SkipReason.DAILY_CAP, reason(step(book, true, noon + 10_000L, session = 6).first))
        assertEquals(LimitsState(), book.normal)
    }

    @Test
    fun theNormalCapStaysThreeAndIsNotAffectedByTheDemoCounter() {
        var book = LimitsBook(demo = LimitsState(dailyCount = 5, dailyDateKey = "2026-06-01"))
        repeat(3) { i ->
            val (plan, next) = step(book, false, noon + i * 1_000L, session = i)
            assertTrue(plan is Plan.Invite)
            book = next
        }
        assertEquals(SkipReason.DAILY_CAP, reason(step(book, false, noon + 10_000L, session = 3).first))
        assertEquals(5, book.demo.dailyCount) // untouched
        assertTrue(step(book, true, noon + 10_000L, session = 4).first is Plan.Invite) // the Demo state still has room (5 of 6)
    }

    // --- Pause, Later and Rejection spacing stay in their mode ---

    @Test
    fun laterInDemoModeStoresTheSixtyMinutePauseInTheDemoStateOnly() {
        val (_, book) = step(LimitsBook(), true, noon)
        val after = book.with(true, policy.onResponse(book.demo, UserResponse.LATER, noon, UTC, profiles.settingsFor(true)))
        assertEquals(noon + 60 * 60_000L, after.demo.pausedUntilMs)
        assertEquals(0, after.demo.consecutiveRejections)
        assertEquals(LimitsState(), after.normal)
        assertEquals(SkipReason.PAUSE_ACTIVE, reason(step(after, true, noon + 59 * 60_000L, session = 2).first))
        assertTrue(step(after, false, noon + 59 * 60_000L, session = 3).first is Plan.Invite) // normal mode is not paused
        assertTrue(step(after, true, noon + 60 * 60_000L, session = 4).first is Plan.Invite) // the Pause ended
    }

    @Test
    fun threeRejectionsInDemoModeSpaceOnlyTheDemoInvitations() {
        var book = LimitsBook()
        repeat(3) { book = book.with(true, policy.onResponse(book.demo, UserResponse.NOT_NOW, noon, UTC, profiles.settingsFor(true))) }
        assertEquals(3, book.demo.consecutiveRejections)
        assertEquals(SkipReason.REJECTION_SPACING, reason(step(book, true, noon + 1_000L).first))
        assertTrue(step(book, false, noon + 1_000L).first is Plan.Invite)
        assertEquals(0, book.normal.consecutiveRejections)
        // The normal rule is the same: three Rejections in normal mode do not touch the Demo state.
        var normal = LimitsBook()
        repeat(3) { normal = normal.with(false, policy.onResponse(normal.normal, UserResponse.IGNORED, noon, UTC, profiles.settingsFor(false))) }
        assertEquals(SkipReason.REJECTION_SPACING, reason(step(normal, false, noon + 1_000L).first))
        assertTrue(step(normal, true, noon + 1_000L).first is Plan.Invite)
    }

    // --- toggling modes ---

    @Test
    fun switchingModesKeepsBothStatesAndTheOtherModeIsNeverRead() {
        var book = LimitsBook()
        book = step(book, false, noon, session = 1).second
        book = step(book, true, noon + 1_000L, session = 2).second
        book = step(book, true, noon + 2_000L, session = 3).second
        val normalBefore = book.normal
        val demoBefore = book.demo
        assertEquals(1, normalBefore.dailyCount)
        assertEquals(2, demoBefore.dailyCount)
        // Turning the mode on and off is not an operation on the book: reading either side changes nothing.
        repeat(5) { assertEquals(if (it % 2 == 0) demoBefore else normalBefore, book.of(it % 2 == 0)) }
        assertEquals(LimitsBook(normalBefore, demoBefore), book)
        assertNull(book.normal.pausedUntilMs)
    }

    @Test
    fun clearingTheDemoStateTouchesOnlyTheDemoState() {
        val busy = LimitsState(dailyCount = 3, dailyDateKey = "2026-06-01", consecutiveRejections = 2, rejectionsDateKey = "2026-06-01", pausedUntilMs = 99, lastOfferedIntentionId = 1)
        val cleared = LimitsBook(busy, busy).withDemoCleared()
        assertEquals(busy, cleared.normal)
        assertEquals(LimitsState(), cleared.demo)
    }

    // --- Property 22: effective Threshold and Demo mark ---

    @Test
    fun theDraftOfAnInvitationDecidedInDemoModeIsMarkedDemoAndOnlyNormalModeIsNot() {
        val demoPlan = step(LimitsBook(), true, noon).first as Plan.Invite
        assertTrue(demoPlan.draft.demo)
        assertEquals(1, demoPlan.limitsAfter.dailyCount)
        val normalPlan = step(LimitsBook(), false, noon).first as Plan.Invite
        assertFalse(normalPlan.draft.demo)
    }

    // --- property: the two modes never read or change each other's state ---

    // Feature: fuga-mvp, Demo limits profile: independence of the normal and the Demo state
    // **Validates: Requirements 8.10, 11.4, 11.7**
    @Test
    fun property_normalDecisionsNeverReadOrChangeTheDemoStateAndViceVersa() = propRandom(seed = 20_261_121L) { r ->
        var book = LimitsBook()
        var normalOnly = LimitsState()
        var demoOnly = LimitsState()
        var now = ms("2026-06-01T00:00:00Z") + r.nextLong(0, 86_400_000L)
        repeat(r.nextInt(5, 40)) { i ->
            now += r.nextLong(0, 3 * 3_600_000L)
            val demo = r.nextBoolean()
            val other = !demo
            val otherBefore = book.of(other)
            if (r.nextInt(3) == 0) {
                val response = UserResponse.entries.random(r)
                val updated = policy.onResponse(book.of(demo), response, now, UTC, profiles.settingsFor(demo))
                book = book.with(demo, updated)
                if (demo) demoOnly = policy.onResponse(demoOnly, response, now, UTC, profiles.settingsFor(true))
                else normalOnly = policy.onResponse(normalOnly, response, now, UTC, profiles.settingsFor(false))
            } else {
                val plan = planner.plan(request(demo, now, UTC, i), book, profiles)
                // The other state is replaced by an arbitrary one: the decision must not change.
                val scrambled = if (other) book.copy(demo = r.limitsState(now, UTC, listOf(1, 2))) else book.copy(normal = r.limitsState(now, UTC, listOf(1, 2)))
                assertEquals(plan, planner.plan(request(demo, now, UTC, i), scrambled, profiles))
                if (plan is Plan.Invite) {
                    book = book.with(demo, plan.limitsAfter)
                    if (demo) demoOnly = plan.limitsAfter else normalOnly = plan.limitsAfter
                }
            }
            assertEquals(otherBefore, book.of(other)) // a decision in one mode leaves the other state byte-identical
        }
        // Each state equals the one an isolated run of only its own operations would have produced.
        assertEquals(normalOnly, book.normal)
        assertEquals(demoOnly, book.demo)
    }
}
