package com.fuga.app.data.repo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Minimal read side of the Observed_App store that Home needs (1.5). Increment E replaces
 * [EmptyObservedAppRepository] with the persisted one. The Intention store moved to [IntentionRepository]
 * (Increment D, Room).
 */
interface ObservedAppRepository {
    val count: StateFlow<Int>
}

/** Truthful stand-in, not sample data: no app can be selected yet, so the count is always 0. */
class EmptyObservedAppRepository : ObservedAppRepository {
    override val count: StateFlow<Int> = MutableStateFlow(0)
}
