package com.fuga.app.history

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.fuga.app.core.theme.FrauncesFamily
import com.fuga.app.core.theme.FugaColors
import com.fuga.app.core.theme.fugaColors
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.history.HistoryApp
import app.fuga.domain.history.HistoryEntry
import app.fuga.domain.history.HistoryIntention
import app.fuga.domain.history.HistorySpace
import app.fuga.domain.model.UserResponse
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The History screen on Robolectric (JVM, no device): empty state, order, the Demo label, the sentence a screen reader gets,
 * "Intention deleted", "Space removed", the delete-all confirmation (two options, cancel keeps everything, a failure informs
 * and keeps everything), and the Spanish texts. Running it on the Motorola, with TalkBack, is still pending.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class HistoryScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun inv(
        id: Long, at: Long, response: UserResponse = UserResponse.ACCEPTED, demo: Boolean = false,
        app: HistoryApp = HistoryApp.Unknown, intention: HistoryIntention = HistoryIntention.None,
    ) = HistoryEntry.Invitation(id, at, demo, response, app, intention)

    private fun arr(id: Long, at: Long, space: HistorySpace = HistorySpace.Named("Desk"), linked: Boolean = false, demo: Boolean = false) =
        HistoryEntry.Arrival(id, at, demo, space, linked)

    private lateinit var colors: FugaColors

    private fun show(repo: FakeHistoryRepository, formats: HistoryFormats = TestHistoryFormats()): HistoryController {
        val controller = HistoryController(repo, scope)
        rule.setContent {
            FugaTheme(darkTheme = false) {
                colors = MaterialTheme.fugaColors
                HistoryScreen(controller, formats)
            }
        }
        rule.waitForIdle()
        return controller
    }

    /** Deleting the whole History is destructive, so it is only reachable through the overflow menu (task 19.3). */
    private fun openOverflow() = rule.onNodeWithContentDescription(s(R.string.more_actions_cd)).performClick()

    private fun requestDeleteViaOverflow() {
        openOverflow()
        rule.onNodeWithText(s(R.string.history_delete_action)).performClick()
    }

    private fun top(description: String) = rule.onNode(hasContentDescription(description)).getUnclippedBoundsInRoot().top

    @Test
    fun emptyStateSaysThereAreNoRecordsAndOffersNoDeletion() {
        show(FakeHistoryRepository())
        rule.onNodeWithText(s(R.string.history_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_empty_body)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_delete_action)).assertDoesNotExist()
    }

    @Test
    fun theListIsNewestFirstAndEachRowIsOneSentence() {
        show(
            FakeHistoryRepository(
                listOf(
                    arr(2, 4_000, linked = true),
                    inv(2, 3_000, UserResponse.NOT_NOW),
                    inv(1, 1_000, UserResponse.ACCEPTED, app = HistoryApp.Known("Reader app"), intention = HistoryIntention.Present("Read")),
                ),
            ),
        )
        val arrivalRow = "T4000. ${s(R.string.history_kind_arrival)}. ${s(R.string.history_arrival_line, "Desk")}. ${s(R.string.history_after_invitation)}"
        val notNow = "T3000. ${s(R.string.history_kind_invitation)}. ${s(R.string.history_invitation_line, s(R.string.history_response_not_now))}. " +
            s(R.string.history_app_line, s(R.string.history_app_unknown))
        val accepted = "T1000. ${s(R.string.history_kind_invitation)}. ${s(R.string.history_invitation_line, s(R.string.history_response_accepted))}. " +
            "${s(R.string.history_app_line, "Reader app")}. ${s(R.string.history_intention_line, "Read")}"
        // The exact sentences exist as single nodes: time, kind, response, app and Intention or Space in one reading.
        listOf(arrivalRow, notNow, accepted).forEach { rule.onNode(hasContentDescription(it)).assertIsDisplayed() }
        assertTrue(top(arrivalRow) < top(notNow))
        assertTrue(top(notNow) < top(accepted))
    }

    @Test
    fun anInvitationWithADeletedIntentionAndAnArrivalOfARemovedSpaceUseTheFixedLabels() {
        show(
            FakeHistoryRepository(
                listOf(
                    arr(1, 3_000, HistorySpace.Removed),
                    inv(1, 2_000, intention = HistoryIntention.Deleted),
                ),
            ),
        )
        rule.onNodeWithText(s(R.string.history_space_removed)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_intention_deleted)).assertIsDisplayed()
        rule.onNode(hasContentDescription("T3000. ${s(R.string.history_kind_arrival)}. ${s(R.string.history_space_removed)}")).assertIsDisplayed()
    }

    @Test
    fun theDemoLabelIsOnDemoRecordsOnlyAndNeverReplacesTheRest() {
        show(FakeHistoryRepository(listOf(inv(2, 2_000, demo = true), inv(1, 1_000), arr(1, 500, demo = false))))
        rule.onAllNodesWithText(s(R.string.history_demo)).assertCountEquals(1)
        rule.onNode(hasContentDescription("${s(R.string.history_demo)}. T2000", substring = true)).assertIsDisplayed()
        rule.onNode(hasContentDescription("T1000", substring = true)).assertIsDisplayed()
    }

    @Test
    fun noRowUsesAWordOfSuccessOrFailureOrACounter() {
        show(FakeHistoryRepository(UserResponse.entries.mapIndexed { n, r -> inv(n + 1L, 1_000L + n, r) }))
        // Statistics, scores and totals are not on the screen (10.13): only the rows, the heading and the delete action.
        listOf("%", "streak", "score", "total").forEach { rule.onAllNodes(hasText(it, substring = true, ignoreCase = true)).assertCountEquals(0) }
    }

    @Test
    fun aReadFailureShowsAMessageWithRetry() {
        val repo = FakeHistoryRepository().also { it.failRead = true }
        show(repo)
        rule.onNodeWithText(s(R.string.history_load_failed_title)).assertIsDisplayed()
        repo.failRead = false
        rule.onNodeWithText(s(R.string.history_retry)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(s(R.string.history_empty_title)).assertIsDisplayed()
    }

    // ---- F11: day headings, rows, header kebab

    private fun at(iso: String) = java.time.Instant.parse(iso).toEpochMilli()

    private fun layoutOf(text: String): TextLayoutResult {
        val results = ArrayList<TextLayoutResult>()
        rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.first()
    }

    private val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun dayHeadingsAreHeadingsInOrderAndTheRowsShowOnlyTheTime() {
        val newest = arr(3, at("2026-11-28T10:00:00Z"))
        show(
            FakeHistoryRepository(
                listOf(newest, inv(2, at("2026-11-27T10:00:00Z")), arr(1, at("2026-11-20T10:00:00Z"))),
            ),
        )
        val titles = listOf("Today", "Yesterday", "D2026-11-20")
        titles.forEach { rule.onNode(hasText(it) and isHeading).assertIsDisplayed() }
        val tops = titles.map { rule.onNode(hasText(it) and isHeading).getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        // The row shows the time only; the spoken sentence still carries the full date and time.
        rule.onNodeWithText("t${newest.atMs}").assertIsDisplayed()
        rule.onAllNodesWithText("T${newest.atMs}").assertCountEquals(0)
        rule.onNode(hasContentDescription("T${newest.atMs}. ${s(R.string.history_kind_arrival)}", substring = true)).assertIsDisplayed()
    }

    @Test
    fun theOrderOfTheEntriesIsKeptUnderTheirHeadings() {
        show(
            FakeHistoryRepository(
                listOf(
                    arr(3, at("2026-11-28T11:00:00Z")),
                    inv(2, at("2026-11-28T09:00:00Z")),
                    arr(1, at("2026-11-27T22:00:00Z")),
                ),
            ),
        )
        val tops = listOf(at("2026-11-28T11:00:00Z"), at("2026-11-28T09:00:00Z"), at("2026-11-27T22:00:00Z"))
            .map { rule.onNode(hasContentDescription("T$it. ", substring = true)).getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        // One "Today" heading for both entries of that day.
        rule.onAllNodesWithText("Today").assertCountEquals(1)
    }

    @Test
    fun arrivalsAndInvitationsHaveDistinctGlyphsAndDividersSeparateTheRows() {
        show(FakeHistoryRepository(listOf(arr(2, 3_000), inv(2, 2_000), arr(1, 1_000))))
        rule.onAllNodesWithTag(HISTORY_ARRIVAL_GLYPH_TAG, useUnmergedTree = true).assertCountEquals(2)
        rule.onAllNodesWithTag(HISTORY_INVITATION_GLYPH_TAG, useUnmergedTree = true).assertCountEquals(1)
        // Three rows under one heading: two dividers. The type is also written.
        rule.onAllNodesWithTag(HISTORY_DIVIDER_TAG).assertCountEquals(2)
        rule.onAllNodesWithText(s(R.string.history_kind_arrival)).assertCountEquals(2)
        rule.onAllNodesWithText(s(R.string.history_kind_invitation)).assertCountEquals(1)
        rule.onNode(hasContentDescription("T3000", substring = true)).assertHeightIsAtLeast(64.dp)
    }

    @Test
    fun theChosenIntentionIsVioletInFrauncesAndTheFixedLabelsAreQuietNeverViolet() {
        show(
            FakeHistoryRepository(
                listOf(
                    inv(3, 3_000, intention = HistoryIntention.Present("Read")),
                    inv(2, 2_000, intention = HistoryIntention.Deleted),
                    arr(1, 1_000, HistorySpace.Removed),
                ),
            ),
        )
        val intention = layoutOf("Read").layoutInput.style
        assertEquals(FrauncesFamily, intention.fontFamily)
        assertEquals(colors.intencion, intention.color)
        listOf(s(R.string.history_intention_deleted), s(R.string.history_space_removed)).forEach {
            val style = layoutOf(it).layoutInput.style
            assertEquals(colors.textoSuave, style.color)
            assertTrue(style.color != colors.intencion)
        }
        // A named Space is in Fraunces but not violet.
    }

    @Test
    fun aNamedSpaceIsInFrauncesAndTextoAndTheTimeIsInTextoSuave() {
        show(FakeHistoryRepository(listOf(arr(1, 1_000, HistorySpace.Named("Desk")))))
        val name = layoutOf("Desk").layoutInput.style
        assertEquals(FrauncesFamily, name.fontFamily)
        assertEquals(colors.texto, name.color)
        assertEquals(colors.textoSuave, layoutOf("t1000").layoutInput.style.color)
    }

    @Test
    fun theDemoLabelComesFirstInTheRowAndInTheSentence() {
        show(FakeHistoryRepository(listOf(arr(1, 1_000, demo = true))))
        val demo = s(R.string.history_demo)
        val kind = s(R.string.history_kind_arrival)
        val sentence = rule.onNode(hasContentDescription("T1000", substring = true)).fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].first()
        assertTrue(sentence, sentence.startsWith("$demo. T1000. $kind"))
        val demoLeft = rule.onNodeWithText(demo, useUnmergedTree = true).getUnclippedBoundsInRoot().left
        val kindLeft = rule.onNodeWithText(kind, useUnmergedTree = true).getUnclippedBoundsInRoot().left
        assertTrue(demoLeft < kindLeft)
    }

    @Test
    fun noRowCollapsesRepeatedEntriesIntoACount() {
        show(FakeHistoryRepository(listOf(arr(3, 3_000), arr(2, 2_000), arr(1, 1_000))))
        rule.onAllNodesWithText("Desk").assertCountEquals(3)
        rule.onAllNodes(hasText("×", substring = true)).assertCountEquals(0)
        rule.onAllNodes(hasText("x3", substring = true, ignoreCase = true)).assertCountEquals(0)
    }

    @Test
    fun theKebabIsOnTheRowOfTheScreenTitleAndOpensTheConfirmation() {
        show(FakeHistoryRepository(listOf(inv(1, 1_000))))
        val title = rule.onNode(hasText(s(R.string.title_history)) and isHeading).getUnclippedBoundsInRoot()
        val kebab = rule.onNodeWithContentDescription(s(R.string.more_actions_cd)).getUnclippedBoundsInRoot()
        // Same row: the vertical ranges overlap and the kebab is at the end, not under the title.
        assertTrue(kebab.top < title.bottom && kebab.bottom > title.top)
        assertTrue(kebab.left >= title.right - 1.dp)
        assertEquals(48f, (kebab.bottom - kebab.top).value, 0.5f)
        requestDeleteViaOverflow()
        rule.onNode(isDialog()).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_delete_confirm)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_delete_cancel)).assertIsDisplayed()
    }

    @Test
    fun withNothingToDeleteThereIsNoKebab() {
        show(FakeHistoryRepository())
        rule.onNodeWithContentDescription(s(R.string.more_actions_cd)).assertDoesNotExist()
    }

    @Test
    fun theHeadingStillOffersTheDeleteAsACustomAction() {
        show(FakeHistoryRepository(listOf(inv(1, 1_000))))
        val actions = rule.onNode(hasText(s(R.string.title_history)) and isHeading).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf(s(R.string.history_delete_action)), actions.map { it.label })
    }
    // ---- delete all

    @Test
    fun theConfirmationHasExactlyTwoOptionsAndCancelKeepsEverything() {
        val repo = FakeHistoryRepository(listOf(inv(1, 1_000), arr(1, 2_000)))
        show(repo)
        requestDeleteViaOverflow()
        rule.onNode(isDialog()).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_delete_title)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_delete_body)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_delete_confirm)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_delete_cancel)).assertIsDisplayed()

        rule.onNodeWithText(s(R.string.history_delete_cancel)).performClick()
        rule.waitForIdle()
        rule.onNode(isDialog()).assertDoesNotExist()
        assertEquals(0, repo.deleteCalls)
        assertEquals(2, repo.entries.value.size)
        rule.onNodeWithText(s(R.string.history_empty_title)).assertDoesNotExist()
        rule.onNodeWithText(s(R.string.history_deleted)).assertDoesNotExist()
    }

    @Test
    fun theConfirmationNamesWhatIsAndIsNotDeleted() {
        val body = s(R.string.history_delete_body)
        // Deleted: Invitation records and arrivals. Kept: Intentions, Spaces, observed apps and settings, tags, limits.
        listOf("Invitation records", "arrivals", "Intentions", "Spaces", "observed apps", "tags", "daily limit", "Pause").forEach {
            assertTrue(it, body.contains(it))
        }
    }

    @Test
    fun confirmingDeletesEverythingShowsTheEmptyStateAndAnnouncesIt() {
        val repo = FakeHistoryRepository(listOf(inv(1, 1_000), arr(1, 2_000)))
        show(repo)
        requestDeleteViaOverflow()
        rule.onNodeWithText(s(R.string.history_delete_confirm)).performClick()
        rule.waitForIdle()
        assertEquals(1, repo.deleteCalls)
        rule.onNodeWithText(s(R.string.history_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.history_deleted))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun aFailedDeletionInformsAndKeepsEveryRecord() {
        val repo = FakeHistoryRepository(listOf(inv(1, 1_000), arr(1, 2_000))).also { it.failDelete = true }
        show(repo)
        requestDeleteViaOverflow()
        rule.onNodeWithText(s(R.string.history_delete_confirm)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(s(R.string.history_delete_failed)).assertIsDisplayed()
        assertEquals(2, repo.entries.value.size)
        rule.onNodeWithText(s(R.string.history_empty_title)).assertDoesNotExist()
        // The Person can try again: the overflow menu is still there and still offers the action.
        openOverflow()
        rule.onNodeWithText(s(R.string.history_delete_action)).assertIsDisplayed()
    }

    // ---- layout and language

    @Test
    fun at200PercentFontEveryRowStillReadsInFull() {
        RuntimeEnvironment.setFontScale(2.0f)
        show(FakeHistoryRepository(listOf(inv(1, 1_000, app = HistoryApp.Known("Reader app"), intention = HistoryIntention.Present("Read a few pages of a book")))))
        rule.onNodeWithTag(HISTORY_LIST_TAG).performScrollToNode(hasText("Read a few pages of a book"))
        rule.onNodeWithText("Read a few pages of a book").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun spanishTextsAreUsed() {
        show(FakeHistoryRepository(listOf(arr(1, 1_000, HistorySpace.Removed), inv(1, 500, UserResponse.IGNORED))))
        rule.onNodeWithText("Espacio eliminado").assertIsDisplayed()
        rule.onNodeWithText("Respuesta: Sin respuesta").assertIsDisplayed()
        rule.onNodeWithContentDescription("Más acciones").performClick()
        rule.onNodeWithText("Eliminar el Historial").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun spanishHeadingsAreHoyAndAyer() {
        show(FakeHistoryRepository(listOf(arr(2, at("2026-11-28T10:00:00Z")), arr(1, at("2026-11-27T10:00:00Z")))))
        rule.onNode(hasText("Hoy") and isHeading).assertIsDisplayed()
        rule.onNode(hasText("Ayer") and isHeading).assertIsDisplayed()
    }
}