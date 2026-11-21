package com.fuga.app.settings

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.model.LimitsState
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.data.db.DemoLimitStateEntity
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.LimitStateEntity
import com.fuga.app.data.repo.LimitStateRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The state holder of "Reset demo limits" over a real in-memory Room database, and its Settings block on Robolectric. */
@RunWith(AndroidJUnit4::class)
class DemoLimitsResetTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var limits: RoomLimitStateRepository
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private var demoOn = true
    private val normalRow = LimitStateEntity(1, 3, "2026-11-20", 2, "2026-11-20", 777, 1)
    private val demoRow = DemoLimitStateEntity(1, 4, "2026-11-21", 1, "2026-11-21", 888, 2)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).allowMainThreadQueries().build()
        limits = RoomLimitStateRepository(db)
        runBlocking {
            db.limitState().upsert(normalRow)
            db.demoLimitState().upsert(demoRow)
        }
    }

    @After
    fun tearDown() = db.close()

    private fun controller(repo: LimitStateRepository = limits) = DemoLimitsController(repo, { demoOn }, scope)

    // --- the state holder ---

    @Test
    fun nothingChangesWithoutTheExplicitRequestAndTheConfirmation() = runBlocking {
        val c = controller()
        assertNull(c.confirm()) // no request yet
        assertEquals(DemoLimitsResetState.IDLE, c.state.value)
        assertEquals(demoRow, db.demoLimitState().load())
        c.request()
        assertEquals(DemoLimitsResetState.CONFIRMING, c.state.value)
        assertEquals(demoRow, db.demoLimitState().load()) // asking is not doing
        c.cancel()
        assertEquals(DemoLimitsResetState.IDLE, c.state.value)
        assertNull(c.confirm())
        assertEquals(demoRow, db.demoLimitState().load())
    }

    @Test
    fun confirmingClearsOnlyTheDemoStateAndShowsTheNeutralDone() = runBlocking {
        val c = controller()
        c.request()
        c.confirm()!!.join()
        assertEquals(DemoLimitsResetState.DONE, c.state.value)
        assertNull(db.demoLimitState().load())
        assertEquals(normalRow, db.limitState().load())
    }

    @Test
    fun itIsUnavailableWhileDemoModeIsOff() = runBlocking {
        demoOn = false
        val c = controller()
        c.request()
        assertEquals(DemoLimitsResetState.IDLE, c.state.value)
        assertNull(c.confirm())
        // Demo_Mode turned off between the request and the confirmation: nothing is cleared.
        demoOn = true
        c.request()
        demoOn = false
        assertNull(c.confirm())
        assertEquals(DemoLimitsResetState.IDLE, c.state.value)
        assertEquals(demoRow, db.demoLimitState().load())
        assertEquals(normalRow, db.limitState().load())
    }

    @Test
    fun aFailedResetInformsAndKeepsTheDemoStateAndTheNormalState() = runBlocking {
        val failing = object : LimitStateRepository {
            override suspend fun load(demo: Boolean): LimitsState = limits.load(demo)
            override suspend fun clearDemo() = error("disk full")
        }
        val c = controller(failing)
        c.request()
        c.confirm()!!.join()
        assertEquals(DemoLimitsResetState.FAILED, c.state.value)
        assertEquals(demoRow, db.demoLimitState().load())
        assertEquals(normalRow, db.limitState().load())
    }

    // --- the Settings block ---

    private val state = mutableStateOf(DemoLimitsResetState.IDLE)
    private val enabled = mutableStateOf(true)
    private val events = ArrayList<String>()

    private fun show(fontScale: Float = 1f) {
        rule.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, fontScale),
            ) {
                FugaTheme(darkTheme = false) {
                    DemoLimitsSection(
                        demoEnabled = enabled.value, dailyCap = 6, quietStart = "04:00", quietEnd = "05:00", state = state.value,
                        onRequest = { events += "request"; state.value = DemoLimitsResetState.CONFIRMING },
                        onCancel = { events += "cancel"; state.value = DemoLimitsResetState.IDLE },
                        onConfirm = { events += "confirm"; state.value = DemoLimitsResetState.DONE },
                    )
                }
            }
        }
    }

    private fun text(id: Int) = context.getString(id)

    @Test
    fun theExplanationSaysTheDemoProfileHasItsOwnLimitsWhateverTheMode() {
        enabled.value = false
        show()
        rule.onNodeWithText(context.getString(R.string.settings_demo_limits_explanation, 6, "04:00", "05:00")).assertExists()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset)).assertDoesNotExist() // only while Demo_Mode is on
    }

    @Test
    fun theActionShowsAConfirmationWithTwoOptionsAndCancelChangesNothing() {
        show()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset)).assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset_title)).assertExists()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset_confirm)).assertExists()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset_cancel)).performClick()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset_title)).assertDoesNotExist()
        assertEquals(listOf("request", "cancel"), events)
    }

    @Test
    fun confirmingShowsTheNeutralMessage() {
        show()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset)).performClick()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset_confirm)).performClick()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset_done)).assertExists()
        assertEquals(listOf("request", "confirm"), events)
    }

    @Test
    fun aFailureMessageIsShown() {
        state.value = DemoLimitsResetState.FAILED
        show()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset_failed)).assertExists()
    }

    @Test
    fun theBlockSurvives200PercentFontScale() {
        show(fontScale = 2f)
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset)).assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText(text(R.string.settings_demo_limits_reset_body)).assertExists()
    }
}
