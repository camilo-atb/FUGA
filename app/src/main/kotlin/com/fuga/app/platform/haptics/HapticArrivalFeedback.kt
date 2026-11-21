package com.fuga.app.platform.haptics

import android.annotation.SuppressLint
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import com.fuga.app.spaces.ArrivalFeedback
import java.lang.ref.WeakReference

/**
 * One short standard haptic confirmation per recorded Arrival, as a one-shot signal.
 *
 * [arrivalRecorded] stores a pending signal. It is consumed (cleared) the moment it is delivered, so it cannot be
 * replayed by a rotation, a recomposition or a new Activity instance attaching later. When no screen is attached yet
 * (FUGA was launched from a closed app by the tag), the signal waits and is delivered once by the first [attach] within
 * [validMs] (the time the card is shown); after that it is dropped.
 *
 * Uses only [View.performHapticFeedback] with the platform constant and no flags, so the user's touch-feedback setting
 * is respected. No Vibrator, no custom effect, no VIBRATE permission. Both entry points run on the main thread (the
 * controller scope is Dispatchers.Main.immediate and the screen attaches from a composition effect).
 */
class HapticArrivalFeedback(
    private val nowMs: () -> Long,
    private val validMs: Long,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
    private val perform: (View, Int) -> Unit = { view, constant -> view.performHapticFeedback(constant) },
) : ArrivalFeedback {
    private var screen: WeakReference<View>? = null
    private var pendingAtMs: Long = NONE

    @Synchronized
    override fun arrivalRecorded() {
        pendingAtMs = nowMs()
        deliver()
    }

    /** The Spaces screen is on screen with this [view]. A fresh pending signal is delivered now, once. */
    @Synchronized
    fun attach(view: View) {
        screen = WeakReference(view)
        deliver()
    }

    @Synchronized
    fun detach(view: View) {
        if (screen?.get() === view) screen = null
    }

    private fun deliver() {
        val view = screen?.get() ?: return
        val at = pendingAtMs
        if (at == NONE) return
        pendingAtMs = NONE
        if (nowMs() - at > validMs) return
        val constant = confirmationConstant(sdkInt)
        perform(view, constant)
    }

    private companion object {
        const val NONE = Long.MIN_VALUE
    }
}

/** The platform confirmation haptic: CONFIRM from API 30, a standard subtle fallback on API 29. */
@SuppressLint("InlinedApi") // CONFIRM is a compile-time int; it is only used from API 30 (guarded by sdkInt).
internal fun confirmationConstant(sdkInt: Int): Int =
    if (sdkInt >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
