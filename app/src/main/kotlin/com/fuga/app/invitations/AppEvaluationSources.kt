package com.fuga.app.invitations

import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.observedapps.ObservedApp
import com.fuga.app.data.repo.IntentionRepository
import com.fuga.app.data.repo.ObservedAppRepository
import kotlinx.coroutines.flow.first

/**
 * The coordinator's view of the Person's configuration, read from the repositories at evaluation time (a small query each;
 * the coordinator calls it only for Sessions it has not evaluated yet). Nothing here logs.
 *
 * @param limits the limits in effect: the D18 defaults, injected by the container (no limits UI yet, task 8.7).
 *   Demo_Mode uses the SAME limits (11.7: the limits are never disabled; no separate profile is built).
 */
class AppEvaluationSources(
    private val observedApps: ObservedAppRepository,
    private val intentions: IntentionRepository,
    private val limits: LimitsSettings,
    private val demo: () -> Boolean,
    private val language: () -> Language,
) : EvaluationSources {

    override suspend fun observedApp(appId: String): ObservedApp? =
        observedApps.observeAll().first().firstOrNull { it.packageName == appId }

    override suspend fun intentions(): List<IntentionRef> =
        intentions.observeAll().first().map { IntentionRef(it.id, it.text, it.isActive) }

    override fun limitsSettings(): LimitsSettings = limits

    override fun demoMode(): Boolean = demo()

    override fun language(): Language = language.invoke()
}
