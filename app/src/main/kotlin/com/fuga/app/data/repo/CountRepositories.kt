package com.fuga.app.data.repo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Minimal read side of the Intention store that Increment C needs: how many Intentions are active (3.7, D16).
 * The persisted implementation (Room) comes with Increment D, which replaces [EmptyIntentionRepository].
 */
interface IntentionRepository {
    val activeCount: StateFlow<Int>
}

/** Same for Observed_Apps (1.5); Increment E replaces [EmptyObservedAppRepository]. */
interface ObservedAppRepository {
    val count: StateFlow<Int>
}

/**
 * Truthful stand-in, not sample data: there is no storage yet, so there are no Intentions. It always reports 0
 * and never invents an item.
 */
class EmptyIntentionRepository : IntentionRepository {
    override val activeCount: StateFlow<Int> = MutableStateFlow(0)
}

/** Truthful stand-in: no app can be selected yet, so the count is always 0. */
class EmptyObservedAppRepository : ObservedAppRepository {
    override val count: StateFlow<Int> = MutableStateFlow(0)
}
