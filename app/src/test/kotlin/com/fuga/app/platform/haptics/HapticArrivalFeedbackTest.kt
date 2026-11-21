package com.fuga.app.platform.haptics

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The one-shot delivery of the Arrival haptic: once, to the attached screen, never replayed, dropped when stale. */
@RunWith(AndroidJUnit4::class)
class HapticArrivalFeedbackTest {
    private var now = 1_000L
    private val performed = mutableListOf<Int>()
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val first = View(context)
    private val second = View(context)

    private fun feedback(sdk: Int = 36) =
        HapticArrivalFeedback(nowMs = { now }, validMs = 2_000, sdkInt = sdk, perform = { _, c -> performed += c })

    @Test
    fun aRecordedArrivalWithAScreenAttachedPerformsTheConfirmationOnce() {
        val f = feedback()
        f.attach(first)
        f.arrivalRecorded()
        assertEquals(listOf(HapticFeedbackConstants.CONFIRM), performed)
    }

    @Test
    fun attachingAgainAfterwardsDoesNotReplayIt() {
        val f = feedback()
        f.attach(first)
        f.arrivalRecorded()
        f.detach(first) // rotation: the old screen goes, a new one comes
        f.attach(second)
        f.attach(second) // recomposition-like repeated attach
        assertEquals(1, performed.size)
    }

    @Test
    fun anArrivalFromAClosedAppWaitsForTheFirstScreenAndFiresOnce() {
        val f = feedback()
        f.arrivalRecorded() // no screen yet
        assertEquals(0, performed.size)
        now += 1_500
        f.attach(first)
        f.attach(second)
        assertEquals(1, performed.size)
    }

    @Test
    fun aPendingSignalIsDroppedOnceTheCardTimeHasPassed() {
        val f = feedback()
        f.arrivalRecorded()
        now += 2_001
        f.attach(first)
        assertEquals(0, performed.size)
    }

    @Test
    fun twoRecordedArrivalsFireTwice() {
        val f = feedback()
        f.attach(first)
        f.arrivalRecorded()
        f.arrivalRecorded()
        assertEquals(2, performed.size)
    }

    @Test
    fun aDetachedScreenReceivesNothing() {
        val f = feedback()
        f.attach(first)
        f.detach(first)
        f.arrivalRecorded()
        assertEquals(0, performed.size)
    }

    @Test
    fun theConstantIsConfirmFromApi30AndAStandardFallbackOnApi29() {
        assertEquals(HapticFeedbackConstants.CONFIRM, confirmationConstant(Build.VERSION_CODES.R))
        assertEquals(HapticFeedbackConstants.CONFIRM, confirmationConstant(36))
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, confirmationConstant(Build.VERSION_CODES.Q))
    }

    @Test
    fun theDefaultPerformerUsesThePlatformCallWithoutFlagsOnARealView() {
        var calls = 0
        val view = object : View(context) {
            override fun performHapticFeedback(feedbackConstant: Int): Boolean {
                calls++
                return true
            }

            override fun performHapticFeedback(feedbackConstant: Int, flags: Int): Boolean =
                error("flags must not be passed")
        }
        val f = HapticArrivalFeedback(nowMs = { now }, validMs = 2_000)
        f.attach(view)
        f.arrivalRecorded()
        assertEquals(1, calls)
    }
}
