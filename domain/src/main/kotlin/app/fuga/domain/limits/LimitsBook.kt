package app.fuga.domain.limits

import app.fuga.domain.model.LimitsState

/**
 * The two independent LimitState values (owner approval 21 Nov 2026): [normal] is used by decisions made while Demo_Mode is
 * off, [demo] by decisions made while it is on. Reading or changing one never touches the other, and turning Demo_Mode on or
 * off never copies, resets or merges them. Pure data: the app stores the two in separate rows.
 */
data class LimitsBook(val normal: LimitsState = LimitsState(), val demo: LimitsState = LimitsState()) {
    fun of(demoMode: Boolean): LimitsState = if (demoMode) demo else normal

    fun with(demoMode: Boolean, state: LimitsState): LimitsBook = if (demoMode) copy(demo = state) else copy(normal = state)

    /** "Reset demo limits": clears ONLY the Demo state. */
    fun withDemoCleared(): LimitsBook = copy(demo = LimitsState())
}
