package com.fuga.app.spaces

/**
 * Physical confirmation of a recorded Arrival (owner decision of 22 Nov 2026, 9.4). The controller calls
 * [arrivalRecorded] exactly once per Arrival that was saved ([ArrivalResult.Recorded]), after the card state is set,
 * and never for any other outcome. What the device does with it (silent mode, Do Not Disturb, touch vibration off) is
 * decided by the system.
 */
fun interface ArrivalFeedback {
    fun arrivalRecorded()

    companion object {
        /** No feedback. */
        val None: ArrivalFeedback = ArrivalFeedback { }
    }
}
