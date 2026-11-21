package com.fuga.app.data.repo

import app.fuga.domain.observedapps.ObservedApp
import app.fuga.domain.observedapps.ObservedAppWriteResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Observed_App store (R1, task 3.4). Every write runs the domain `ObservedAppRules` inside one write transaction; a
 * refused or failed write keeps the previous state (1.3, 1.7, 1.8).
 */
interface ObservedAppRepository {
    /** Number of OBSERVED apps (Home, 1.5); deselected apps that keep their configuration do not count. Null until the first read completes or if it fails. */
    val count: StateFlow<Int?>

    /** OBSERVED apps in package-name order (deselected ones are not returned). The Flow throws if storage cannot be read. */
    fun observeAll(): Flow<List<ObservedApp>>

    /**
     * Selects an app. A new app gets the default Threshold and no preferred Intention; an app that was deselected is
     * observed again with the Threshold, Intention and name it kept (B2-H2). Selecting an observed app changes nothing.
     */
    suspend fun select(packageName: String, displayName: String): ObservedAppWriteResult

    /** Stops observing the app. Its Threshold, preferred Intention and name are kept for a later selection (B2-H2). */
    suspend fun deselect(packageName: String): ObservedAppWriteResult

    suspend fun setThreshold(packageName: String, minutes: Int): ObservedAppWriteResult

    /** [intentionId] null removes the association. A non-null id must be an existing, active Intention (1.8, D22). */
    suspend fun setPreferredIntention(packageName: String, intentionId: Long?): ObservedAppWriteResult
}
