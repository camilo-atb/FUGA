package com.fuga.app.invitations

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.invitation.InvitationNotificationIds
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.InvitationAction
import app.fuga.domain.model.InvitationContent
import app.fuga.domain.model.Language
import app.fuga.domain.model.SelectionSource
import app.fuga.domain.model.VerifiableFacts
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import app.fuga.domain.text.Graphemes
import com.fuga.app.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import kotlin.random.Random

/** Test double of the platform slice. [userImportance] simulates the Person changing the channel in Android settings. */
class FakeNotificationSystem : NotificationSystem {
    var enabled = true
    var permission = true
    var userImportance: Int? = null
    val channels = LinkedHashMap<String, NotificationChannel>()
    val notified = ArrayList<Pair<Int, Notification>>()
    val cancelled = ArrayList<Int>()
    var active: Set<Int> = emptySet()
    var failNotify = false

    override fun areNotificationsEnabled() = enabled
    override fun postPermissionGranted() = permission
    override fun channelImportance(channelId: String): Int? =
        if (channelId == AndroidInvitationPublisher.CHANNEL_ID && userImportance != null) userImportance else channels[channelId]?.importance
    override fun channelSettings(channelId: String): ChannelSettings? =
        channels[channelId]?.let { ChannelSettings(it.importance, it.sound, it.shouldVibrate()) }

    /** Like Android: an existing channel keeps importance, sound and vibration; only name and description are refreshed. */
    override fun createChannel(channel: NotificationChannel) {
        val existing = channels[channel.id]
        if (existing == null) {
            channels[channel.id] = channel
        } else {
            existing.name = channel.name
            existing.description = channel.description
        }
        createdCount++
    }
    var createdCount = 0

    override fun notify(id: Int, notification: Notification) {
        if (failNotify) error("notify failed")
        notified += id to notification
    }

    override fun cancel(id: Int) {
        cancelled += id
    }

    override fun activeIds(): Set<Int> = active
}

@RunWith(AndroidJUnit4::class)
class InvitationPublisherTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val system = FakeNotificationSystem()
    private lateinit var publisher: AndroidInvitationPublisher
    private val expiry = 30L * 60_000L

    @Before
    fun setUp() {
        publisher = AndroidInvitationPublisher(context, system, expiry)
    }

    private fun content(body: String = "Short neutral body") = InvitationContent(
        templateId = "go_back_rotation", body = body, offeredIntentionId = 3, selectionSource = SelectionSource.ROTATION,
        actions = listOf(InvitationAction.VIEW_OPTIONS, InvitationAction.LATER, InvitationAction.NOT_NOW),
    )

    private fun publish(id: Long = 7, body: String = "Short neutral body") = runBlocking { publisher.publish(id, content(body)) }

    // --- deliverability (7.12, 8.13) ---

    @Test
    fun aDeliverableInvitationIsPostedOnceWithTheStableIdOfItsRecord() {
        val result = publish(7)
        val id = InvitationNotificationIds.of(7)
        assertEquals(PublishResult.Published(id), result)
        assertEquals(listOf(id), system.notified.map { it.first })
        assertTrue(id >= 1_000) // never 0 (group summary) and never 1 (the service)
    }

    @Test
    fun notificationsOffForTheAppPostNothing() {
        system.enabled = false
        assertEquals(PublishResult.NotDeliverable, publish())
        assertTrue(system.notified.isEmpty())
    }

    @Test
    fun aChannelTheSystemSettingsTurnedOffPostsNothing() {
        system.userImportance = NotificationManager.IMPORTANCE_NONE
        assertEquals(PublishResult.NotDeliverable, publish())
        assertTrue(system.notified.isEmpty())
    }

    @Test
    fun aDeniedPostNotificationsPermissionPostsNothing() {
        system.permission = false
        assertEquals(PublishResult.NotDeliverable, publish())
        assertTrue(system.notified.isEmpty())
        assertEquals(Deliverability.PERMISSION_DENIED, publisher.deliverability())
    }

    @Test
    fun aChannelTheSystemDoesNotListIsAFailureNotAFalseNotDelivered() {
        val silent = object : NotificationSystem by system {
            override fun channelImportance(channelId: String): Int? = null
        }
        val p = AndroidInvitationPublisher(context, silent, expiry)
        assertEquals(PublishResult.Failed, runBlocking { p.publish(1, content()) })
        assertTrue(system.notified.isEmpty())
    }

    @Test
    fun aLowerImportanceThePersonChoseStillDelivers() {
        // Low importance (or any level above none) is the Person's choice: FUGA posts and does not force the channel (7.2).
        system.userImportance = NotificationManager.IMPORTANCE_LOW
        assertTrue(publish() is PublishResult.Published)
    }

    @Test
    fun aFailingNotifyIsAFailureAndNothingIsRetried() {
        system.failNotify = true
        assertEquals(PublishResult.Failed, publish())
        assertTrue(system.notified.isEmpty())
    }

    // --- channel (7.2, 8.12) ---

    @Test
    fun theChannelIsHighImportanceSilentWithoutVibrationLightsOrBadge() {
        publish()
        val channel = system.channels.getValue(AndroidInvitationPublisher.CHANNEL_ID)
        assertEquals("invitations_v2", channel.id)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertNull(channel.sound)
        assertFalse(channel.shouldVibrate())
        assertFalse(channel.shouldShowLights())
        assertFalse(channel.canShowBadge())
        assertEquals(Notification.VISIBILITY_PRIVATE, channel.lockscreenVisibility)
        assertEquals(context.getString(com.fuga.app.R.string.invitation_channel_name), channel.name.toString())
    }

    @Test
    fun theInvitationsChannelIsNotTheDetectionChannel() {
        publish()
        assertEquals("invitations_v2", AndroidInvitationPublisher.CHANNEL_ID)
        assertFalse(AndroidInvitationPublisher.CHANNEL_ID == com.fuga.app.monitor.MonitorService.CHANNEL_ID)
        assertTrue(system.channels.keys.none { it == com.fuga.app.monitor.MonitorService.CHANNEL_ID })
    }

    // --- channel migration (D17 option B, 29 Nov 2026) ---

    private fun legacy(importance: Int, sound: android.net.Uri? = null, vibrate: Boolean = false) {
        val c = NotificationChannel(AndroidInvitationPublisher.LEGACY_CHANNEL_ID, "Invitations", importance)
        c.setSound(sound, null)
        c.enableVibration(vibrate)
        system.channels[c.id] = c
    }

    @Test
    fun withoutAnOldChannelOrWithAnUntouchedOneTheNewChannelIsHigh() {
        publisher.ensureChannel()
        assertEquals(NotificationManager.IMPORTANCE_HIGH, system.channels.getValue("invitations_v2").importance)
        assertNull(system.channels["invitations"]) // nothing is created for the old id

        val other = FakeNotificationSystem()
        other.channels["invitations"] = NotificationChannel("invitations", "Invitations", NotificationManager.IMPORTANCE_DEFAULT).apply {
            setSound(null, null); enableVibration(false)
        }
        AndroidInvitationPublisher(context, other, expiry).ensureChannel()
        val migrated = other.channels.getValue("invitations_v2")
        assertEquals(NotificationManager.IMPORTANCE_HIGH, migrated.importance)
        assertNull(migrated.sound)
        assertFalse(migrated.shouldVibrate())
    }

    @Test
    fun aBlockedOldChannelMakesTheNewOneBlockedAndNothingIsPosted() {
        legacy(NotificationManager.IMPORTANCE_NONE)
        assertEquals(PublishResult.NotDeliverable, publish())
        assertEquals(NotificationManager.IMPORTANCE_NONE, system.channels.getValue("invitations_v2").importance)
        assertTrue(system.notified.isEmpty())
    }

    @Test
    fun anImportanceTheOldChannelHadChangedByHandIsCopied() {
        legacy(NotificationManager.IMPORTANCE_LOW)
        publisher.ensureChannel()
        assertEquals(NotificationManager.IMPORTANCE_LOW, system.channels.getValue("invitations_v2").importance)
    }

    @Test
    fun aSoundOrVibrationTheOldChannelHadChangedByHandIsCopied() {
        val tone = android.net.Uri.parse("content://settings/system/notification_sound")
        legacy(NotificationManager.IMPORTANCE_DEFAULT, sound = tone, vibrate = true)
        publisher.ensureChannel()
        val c = system.channels.getValue("invitations_v2")
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, c.importance)
        assertEquals(tone, c.sound)
        assertTrue(c.shouldVibrate())
    }

    @Test
    fun theMigrationRunsOnceAndALaterChangeOfTheNewChannelIsKept() {
        legacy(NotificationManager.IMPORTANCE_DEFAULT)
        publisher.ensureChannel()
        // The Person lowers the new channel in Android settings; later calls must not touch it.
        system.channels.getValue("invitations_v2").let { assertEquals(NotificationManager.IMPORTANCE_HIGH, it.importance) }
        system.channels["invitations_v2"] = NotificationChannel("invitations_v2", "x", NotificationManager.IMPORTANCE_LOW)
        publisher.ensureChannel()
        publisher.ensureChannel()
        assertEquals(NotificationManager.IMPORTANCE_LOW, system.channels.getValue("invitations_v2").importance)
    }

    @Test
    fun theOldChannelIsNeverDeletedOnlyRelabeledAndKeepsItsSettings() {
        legacy(NotificationManager.IMPORTANCE_LOW)
        publisher.ensureChannel()
        val old = system.channels.getValue("invitations")
        assertEquals(NotificationManager.IMPORTANCE_LOW, old.importance)
        assertEquals(context.getString(com.fuga.app.R.string.invitation_channel_legacy_name), old.name.toString())
    }

    // --- the notification (7.1, 7.3, 7.11, 7.14) ---

    private fun posted(id: Long = 7, body: String = "Short neutral body"): Notification {
        publish(id, body)
        return system.notified.single().second
    }

    @Test
    fun theBodyIsBigTextAndTheTextIsTheTemplateBodyUnchanged() {
        val body = "You have been in Feed for 15 minutes. Would you like to go back to \"Read\"?"
        val n = posted(body = body)
        assertEquals(body, n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertEquals(body, n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString())
        assertEquals("android.app.Notification\$BigTextStyle", n.extras.getString(Notification.EXTRA_TEMPLATE))
        assertEquals(context.getString(com.fuga.app.R.string.invitation_notification_title), n.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
    }

    @Test
    fun theNotificationHasTheThreeActionsInOrderAutoCancelOnlyAlertOnceAndNoLoudSignals() {
        val n = posted()
        assertEquals(
            listOf(
                context.getString(com.fuga.app.R.string.invitation_action_view),
                context.getString(com.fuga.app.R.string.invitation_action_later),
                context.getString(com.fuga.app.R.string.invitation_action_not_now),
            ),
            n.actions.map { it.title.toString() },
        )
        assertTrue(n.flags and Notification.FLAG_AUTO_CANCEL != 0)
        assertTrue(n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
        assertEquals(0, n.flags and Notification.FLAG_ONGOING_EVENT)
        assertNull(n.fullScreenIntent) // D3, 7.14
        assertNull(n.sound)
        assertEquals(0, n.defaults)
        assertEquals(Notification.CATEGORY_RECOMMENDATION, n.category) // never CATEGORY_REMINDER (it can pass Do Not Disturb)
        @Suppress("DEPRECATION") assertNull(n.vibrate)
        assertEquals(Notification.PRIORITY_HIGH, @Suppress("DEPRECATION") n.priority)
        assertEquals("invitations_v2", n.channelId)
    }

    @Test
    fun theTimeoutIsTheInjectedExpiryAndADeleteIntentExists() {
        val n = posted()
        assertEquals(expiry, n.timeoutAfter)
        assertNotNull(n.deleteIntent)
        assertTrue(shadowOf(n.deleteIntent).isBroadcastIntent)
        assertEquals(InvitationIntents.ACTION_IGNORED, shadowOf(n.deleteIntent).savedIntent.action)
    }

    @Test
    fun theLockScreenShowsOnlyAGenericPublicVersion() {
        val n = posted(body = "Your intention for this moment is \"Private words\". Would you like to pick it up again?")
        assertEquals(Notification.VISIBILITY_PRIVATE, n.visibility)
        val public = n.publicVersion
        assertNotNull(public)
        assertEquals(context.getString(com.fuga.app.R.string.invitation_notification_title), public.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertNull(public.extras.getCharSequence(Notification.EXTRA_TEXT))
    }

    @Test
    fun everyPendingIntentCarriesOnlyTheRecordIdAndIsExplicitImmutableAndUnique() {
        val n = posted(id = 7)
        val intents = listOf(n.contentIntent, n.deleteIntent) + n.actions.map { it.actionIntent }
        assertEquals(5, intents.size)
        val shadows = intents.map { shadowOf(it) }
        for (s in shadows) {
            assertEquals(setOf(InvitationIntents.EXTRA_INVITATION_ID), s.savedIntent.extras!!.keySet())
            assertEquals(7L, s.savedIntent.getLongExtra(InvitationIntents.EXTRA_INVITATION_ID, -1))
            assertNotNull(s.savedIntent.component) // explicit
            assertTrue(s.flags and android.app.PendingIntent.FLAG_IMMUTABLE != 0)
            assertNull(s.savedIntent.data)
            assertNull(s.savedIntent.clipData)
        }
        assertEquals(5, shadows.map { it.requestCode }.toSet().size)
        // Content tap and "View options" open the same screen of the app; "Later", "Not now" and the delete intent go to the receiver.
        assertTrue(shadows[0].isActivityIntent && shadows[2].isActivityIntent)
        assertEquals(MainActivity::class.java.name, shadows[0].savedIntent.component!!.className)
        assertEquals(ActionReceiver::class.java.name, shadows[1].savedIntent.component!!.className)
        assertEquals(
            listOf(InvitationIntents.ACTION_IGNORED, InvitationIntents.ACTION_LATER, InvitationIntents.ACTION_NOT_NOW),
            listOf(shadows[1], shadows[3], shadows[4]).map { it.savedIntent.action },
        )
    }

    @Test
    fun requestCodesDifferBetweenRecords() {
        val a = InvitationIntents.requestCode(InvitationNotificationIds.of(1), InvitationIntents.Slot.LATER)
        val b = InvitationIntents.requestCode(InvitationNotificationIds.of(2), InvitationIntents.Slot.LATER)
        assertTrue(a != b)
    }

    // --- cancel and active ids (7.5, 7.17, 7.18) ---

    @Test
    fun cancelRemovesTheNotificationOfThatRecordOnly() {
        publisher.cancel(7)
        assertEquals(listOf(InvitationNotificationIds.of(7)), system.cancelled)
        publisher.cancel(0)
        assertEquals(1, system.cancelled.size)
    }

    @Test
    fun theActiveIdsExcludeTheGroupSummaryAndTheServiceNotification() {
        system.active = setOf(0, 1, InvitationNotificationIds.of(5))
        assertEquals(setOf(InvitationNotificationIds.of(5)), publisher.activeNotificationIds())
    }

    // --- the body (7.3) ---

    private val renderer = TemplateRenderer(TemplateCatalog(ClasspathTemplateSource()))
    private val provider = RuleBasedInsightProvider(renderer)

    private fun facts(app: String) = VerifiableFacts("pkg", app, 900, 15, 15, true)

    /** 80 graphemes made of emoji, ZWJ sequences, flags and combining marks. */
    private fun heavyIntention(r: Random): String {
        val parts = listOf("\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67", "\uD83C\uDDE8\uD83C\uDDF4", "e\u0301", "\uD83D\uDC4D\uD83C\uDFFD", "a", "\u00F1", "x")
        return (1..80).joinToString("") { parts[r.nextInt(parts.size)] }
    }

    @Test
    fun theBodyOfAnEightyGraphemeIntentionWithEmojiAndALongAppNameIsAtMost160CodePoints() {
        val longApp = "A very long application name that goes on and on for far too many characters indeed"
        for (seed in 1..120) {
            val text = Graphemes.take(heavyIntention(Random(seed)), 80)
            assertTrue(Graphemes.count(text) <= 80)
            for (lang in Language.entries) for (source in SelectionSource.entries) {
                val content = provider.compose(facts(longApp), IntentionRef(1, text, true), source, lang)
                assertTrue(content.body.codePointCount(0, content.body.length) <= 160)
                // The notification shows exactly that body: the platform never truncates and FUGA does not cut again.
                val n = posted(body = content.body)
                assertEquals(content.body, n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString())
                system.notified.clear()
            }
        }
    }

    @Test
    fun theIntentionComesFirstInBothTemplatesAndShowsInTheFirst40CharactersInBothLanguages() {
        // B2 decision (21 Nov 2026), closes the finding that the rotation Template placed the Intention after about 65 characters.
        for (lang in Language.entries) for (source in SelectionSource.entries) {
            val body = provider.compose(facts("Feed"), IntentionRef(1, "Read the book", true), source, lang).body
            assertTrue(body.indexOf("Read the book") in 0..12)
            assertTrue(body.indexOf("Read the book") + "Read the book".length <= 40)
        }
    }
}
