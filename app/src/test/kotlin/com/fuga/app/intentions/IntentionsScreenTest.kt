package com.fuga.app.intentions

import android.content.Context
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * UI tests of the Intentions screen on Robolectric (JVM, no device): create, archive, reactivate and delete, the
 * messages, the empty and error states, touch targets and the Spanish texts. The data comes from the test fake,
 * never from the app. Running them on the Motorola (androidTest) is still pending.
 */
@RunWith(AndroidJUnit4::class)
class IntentionsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun show(repo: FakeIntentionRepository): IntentionsController {
        val controller = IntentionsController(repo, scope)
        rule.setContent { FugaTheme(darkTheme = false) { IntentionsScreen(controller) } }
        return controller
    }

    private fun field(): SemanticsNodeInteraction = rule.onNodeWithTag(INTENTION_FIELD_TAG)
    private fun save() = rule.onNodeWithText(s(R.string.intentions_save)).performScrollTo().performClick()
    private fun byDescription(text: String) = rule.onNodeWithContentDescription(text).performScrollTo()

    /** Delete is destructive, so it is only reachable through the overflow menu of the row (task 19.3). */
    private fun deleteViaOverflow(name: String) {
        byDescription(s(R.string.more_actions_for_cd, name)).performClick()
        rule.onNodeWithContentDescription(s(R.string.intentions_delete_cd, name)).performClick()
    }

    @Test
    fun emptyStateThenCreateShowsTheIntentionAsActive() {
        val repo = FakeIntentionRepository()
        show(repo)
        rule.onNodeWithText(s(R.string.intentions_empty_title)).assertExists()
        field().performTextInput("  Read a chapter  ")
        save()
        rule.onNodeWithText("Read a chapter").assertExists()
        rule.onNodeWithText(s(R.string.intentions_active_heading, 1, 5)).assertExists()
        rule.onNodeWithText(s(R.string.intentions_created)).assertExists()
        rule.onNodeWithText(s(R.string.intentions_empty_title)).assertDoesNotExist()
        assertEquals("Read a chapter", repo.items.single().text)
    }

    @Test
    fun emptyTextShowsTheRequiredMessage() {
        val repo = FakeIntentionRepository()
        show(repo)
        field().performTextInput("   ")
        save()
        rule.onNodeWithText(s(R.string.intentions_error_required)).assertExists()
        assertTrue(repo.items.isEmpty())
    }

    @Test
    fun tooLongTextShowsTheMaximumAndKeepsTheTypedText() {
        val repo = FakeIntentionRepository()
        show(repo)
        val typed = "b".repeat(81)
        field().performTextInput(typed)
        save()
        rule.onNodeWithText(s(R.string.intentions_error_too_long, 80)).assertExists()
        rule.onNodeWithText(typed).assertExists()
        assertTrue(repo.items.isEmpty())
    }

    // F-TB-1: TalkBack must read the reason, not the generic "invalid input".
    @Test
    fun emptyTextSetsTheFieldSemanticsErrorToTheRequiredMessage() {
        show(FakeIntentionRepository())
        field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        field().performTextInput("   ")
        save()
        val message = s(R.string.intentions_error_required)
        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, message))
        rule.onNode(
            hasText(message) and SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        ).assertExists()
    }

    @Test
    fun tooLongTextSetsTheFieldSemanticsErrorToTheTooLongMessage() {
        show(FakeIntentionRepository())
        field().performTextInput("c".repeat(81))
        save()
        val message = s(R.string.intentions_error_too_long, 80)
        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, message))
        rule.onNode(
            hasText(message) and SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        ).assertExists()
    }

    @Test
    fun theCounterIsNotALiveRegionAndTheFieldHasNoErrorWhileTyping() {
        show(FakeIntentionRepository())
        field().performTextInput("Walk")
        field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        rule.onNode(
            hasText(s(R.string.intentions_counter, 4, 80)) and SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
        ).assertDoesNotExist()
    }

    // F-TB-7: the counter is its own node (reachable by swiping), not part of the field and not a live region.
    @Test
    fun theCounterIsASeparateNodeFromTheFieldAndNeverALiveRegion() {
        show(FakeIntentionRepository())
        field().performTextInput("Walk")
        val counter = s(R.string.intentions_counter, 4, 80)
        rule.onNode(hasText(counter)).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
        rule.onNode(hasText(counter) and SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)).assertDoesNotExist()
        field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
    }

    @Test
    fun theCounterUpdatesWithTheTextWithoutAnyAnnouncementProperty() {
        show(FakeIntentionRepository())
        field().performTextInput("Walk")
        rule.onNodeWithText(s(R.string.intentions_counter, 4, 80)).assertExists()
        field().performTextInput("s")
        rule.onNodeWithText(s(R.string.intentions_counter, 5, 80)).assertExists()
        rule.onNode(
            hasText(s(R.string.intentions_counter, 5, 80)) and SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription),
        ).assertDoesNotExist()
    }

    @Test
    fun theMessageReplacesTheCounterOnARefusalAndTheCounterReturnsWhenTyping() {
        show(FakeIntentionRepository())
        field().performTextInput("   ")
        save()
        rule.onNodeWithText(s(R.string.intentions_counter, 0, 80)).assertDoesNotExist()
        field().performTextInput("Walk")
        rule.onNodeWithText(s(R.string.intentions_counter, 4, 80)).assertExists()
    }

    @Test
    fun theCounterShowsTrimmedCharacters() {
        show(FakeIntentionRepository())
        field().performTextInput("  Walk  ")
        rule.onNodeWithText(s(R.string.intentions_counter, 4, 80)).assertExists()
    }

    // D19-N1: the counter uses the domain grapheme count. Robolectric runs on the JVM BreakIterator, not the device ICU.
    @Test
    fun theCounterCountsEmojiFlagFamilyAndCombiningAccentAsOneEach() {
        show(FakeIntentionRepository())
        field().performTextInput("\uD83D\uDC4D\uD83C\uDDEA\uD83C\uDDF8\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67e\u0301")
        rule.onNodeWithText(s(R.string.intentions_counter, 4, 80)).assertExists()
    }
    @Test
    fun sixthIntentionShowsTheLimitMessage() {
        val repo = FakeIntentionRepository(listOf("1", "2", "3", "4", "5"))
        show(repo)
        field().performTextInput("Six")
        save()
        rule.onNodeWithText(s(R.string.intentions_error_limit_create, 5)).assertExists()
        assertEquals(5, repo.items.size)
    }

    @Test
    fun archiveThenReactivate() {
        val repo = FakeIntentionRepository(listOf("Walk"))
        show(repo)
        byDescription(s(R.string.intentions_archive_cd, "Walk")).performClick()
        rule.onNodeWithText(s(R.string.intentions_archived_heading, 1)).assertExists()
        rule.onNodeWithText(s(R.string.intentions_archived)).assertExists()
        rule.onNodeWithText(s(R.string.intentions_empty_title)).assertExists()
        assertTrue(!repo.items.single().isActive)

        byDescription(s(R.string.intentions_reactivate_cd, "Walk")).performClick()
        rule.onNodeWithText(s(R.string.intentions_active_heading, 1, 5)).assertExists()
        rule.onNodeWithText(s(R.string.intentions_reactivated)).assertExists()
        assertTrue(repo.items.single().isActive)
    }

    @Test
    fun deleteAsksForConfirmationAndCancelKeepsTheIntention() {
        val repo = FakeIntentionRepository(listOf("Walk"))
        show(repo)
        deleteViaOverflow("Walk")
        rule.onNodeWithText(s(R.string.intentions_delete_title)).assertIsDisplayed()
        rule.onNode(hasText(s(R.string.intentions_delete_cancel)) and hasAnyAncestor(isDialog())).performClick()
        rule.onNodeWithText(s(R.string.intentions_delete_title)).assertDoesNotExist()
        assertEquals(1, repo.items.size)

        deleteViaOverflow("Walk")
        rule.onNode(hasText(s(R.string.intentions_delete_confirm)) and hasAnyAncestor(isDialog())).performClick()
        rule.onNodeWithText(s(R.string.intentions_deleted)).assertExists()
        rule.onNodeWithText("Walk").assertDoesNotExist()
        assertTrue(repo.items.isEmpty())
    }

    @Test
    fun aFailedWriteShowsNotCompleted() {
        val repo = FakeIntentionRepository(listOf("Walk")).apply { failWrites = true }
        show(repo)
        byDescription(s(R.string.intentions_archive_cd, "Walk")).performClick()
        rule.onNodeWithText(s(R.string.intentions_error_not_completed)).assertExists()
        assertTrue(repo.items.single().isActive)
    }

    @Test
    fun aReadErrorShowsRetry() {
        val repo = FakeIntentionRepository(listOf("Walk")).apply { failReads = true }
        show(repo)
        rule.onNodeWithText(s(R.string.intentions_load_failed_title)).assertExists()
        repo.failReads = false
        rule.onNodeWithText(s(R.string.intentions_retry)).performScrollTo().performClick()
        rule.onNodeWithText("Walk").assertExists()
    }

    @Test
    fun actionsHaveAtLeast48dpTouchTargets() {
        show(FakeIntentionRepository(listOf("Walk")))
        byDescription(s(R.string.intentions_archive_cd, "Walk")).assertHeightIsAtLeast(48.dp)
        byDescription(s(R.string.more_actions_for_cd, "Walk")).assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        rule.onNodeWithText(s(R.string.intentions_save)).performScrollTo().assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishTextsAreShown() {
        show(FakeIntentionRepository())
        rule.onNodeWithText("Nueva Intención").assertExists()
        rule.onNodeWithText("Guardar Intención").assertExists()
        rule.onNodeWithText("Todavía no hay ninguna Intención activa").assertExists()
    }
}
