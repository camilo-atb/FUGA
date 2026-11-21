package com.fuga.app.data.repo

import androidx.room.withTransaction
import app.fuga.domain.observedapps.ObservedApp
import app.fuga.domain.observedapps.ObservedAppRejection
import app.fuga.domain.observedapps.ObservedAppRules
import app.fuga.domain.observedapps.ObservedAppWriteResult
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.ObservedAppEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Room implementation of [ObservedAppRepository]. The Threshold range and default come from [rules] (D2, injected). */
class RoomObservedAppRepository(
    private val db: FugaDatabase,
    scope: CoroutineScope,
    private val rules: ObservedAppRules = ObservedAppRules(),
) : ObservedAppRepository {
    private val dao = db.observedApps()

    override val count: StateFlow<Int?> = flow { emitAll(dao.observeCount()) }
        .map<Int, Int?> { it }
        // Unknown stays unknown: Home does not claim "no apps" when storage could not be read.
        .catch { emit(null) }
        .stateIn(scope, SharingStarted.Eagerly, null)

    override fun observeAll(): Flow<List<ObservedApp>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun select(packageName: String, displayName: String): ObservedAppWriteResult = write {
        val stored = dao.anyByPackage(packageName)
        when {
            stored == null ->
                dao.insertIfAbsent(ObservedAppEntity(packageName, displayName, rules.defaultThresholdMinutes, null))
            // B2-H2: a deselected app is observed again with the Threshold, Intention and name it kept.
            !stored.observed -> dao.setObserved(packageName, true)
        }
        ObservedAppWriteResult.Saved
    }

    /** B2-H2: stops observing the app and keeps its row and configuration. Nothing is deleted. */
    override suspend fun deselect(packageName: String): ObservedAppWriteResult = write {
        dao.setObserved(packageName, false)
        ObservedAppWriteResult.Saved
    }

    override suspend fun setThreshold(packageName: String, minutes: Int): ObservedAppWriteResult = write {
        if (dao.byPackage(packageName) == null) return@write rejected(ObservedAppRejection.AppNotSelected)
        val refusal = rules.checkThreshold(minutes)
        if (refusal != null) {
            rejected(refusal)
        } else {
            dao.setThreshold(packageName, minutes)
            ObservedAppWriteResult.Saved
        }
    }

    override suspend fun setPreferredIntention(packageName: String, intentionId: Long?): ObservedAppWriteResult = write {
        val app = dao.byPackage(packageName)?.toDomain()
        if (intentionId == null) {
            if (app == null) return@write rejected(ObservedAppRejection.AppNotSelected)
            dao.setPreferred(packageName, null)
            return@write ObservedAppWriteResult.Saved
        }
        // Reads the Intention inside the same transaction as the write, so it cannot be archived in between.
        val refusal = rules.checkPreferred(app, db.intentions().byId(intentionId)?.toDomain())
        if (refusal != null) {
            rejected(refusal)
        } else {
            dao.setPreferred(packageName, intentionId)
            ObservedAppWriteResult.Saved
        }
    }

    private fun rejected(reason: ObservedAppRejection) = ObservedAppWriteResult.Rejected(reason)

    /** One write transaction. Any storage error rolls it back and is reported as [ObservedAppWriteResult.Failed]. */
    private suspend fun write(block: suspend () -> ObservedAppWriteResult): ObservedAppWriteResult =
        try {
            db.withTransaction { block() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ObservedAppWriteResult.Failed
        }
}

/**
 * The Observed_App cleaner (1.10): archiving or deleting an Intention removes it as preferred Intention of every app and
 * keeps the Thresholds. It runs inside the Intention write transaction. Reactivation never calls it.
 */
fun observedAppAssociationCleaner(db: FugaDatabase): IntentionAssociationCleaner =
    IntentionAssociationCleaner { intentionId -> db.observedApps().clearPreferredFor(intentionId) }
