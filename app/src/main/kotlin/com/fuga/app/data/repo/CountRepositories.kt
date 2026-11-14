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
    /** Number of selected apps (Home, 1.5). Null until the first read from storage completes or if it fails. */
    val count: StateFlow<Int?>

    /** Selected apps in package-name order. The Flow throws if storage cannot be read. */
    fun observeAll(): Flow<List<ObservedApp>>

    /** Selects an app with the default Threshold and no preferred Intention. Selecting a selected app changes nothing. */
    suspend fun select(packageName: String, displayName: String): ObservedAppWriteResult

    /** Removes the app from the selection with its Threshold and association. */
    suspend fun deselect(packageName: String): ObservedAppWriteResult

    suspend fun setThreshold(packageName: String, minutes: Int): ObservedAppWriteResult

    /** [intentionId] null removes the association. A non-null id must be an existing, active Intention (1.8, D22). */
    suspend fun setPreferredIntention(packageName: String, intentionId: Long?): ObservedAppWriteResult
}
