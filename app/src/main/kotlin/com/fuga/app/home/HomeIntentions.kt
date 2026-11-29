package com.fuga.app.home

import app.fuga.domain.intentions.Intention
import app.fuga.domain.spaces.Space

/**
 * What Home shows about the Person's Intentions (steering 8.1, design "The Claro (Home) and motion"): the protagonist and
 * the other active ones. Texts are the Person's own words, so this class never prints them (redacted toString).
 *
 * @property protagonist the most recently created active Intention.
 * @property spaceName name of the Space linked to the protagonist, or null.
 * @property others the remaining active Intentions, newest first.
 */
class HomeIntentions(
    val protagonist: String,
    val spaceName: String?,
    val others: List<String>,
    /** Every active Intention, newest first, with its id: what "Start a stay" offers when there are several (D32). */
    val choices: List<RatoChoice> = emptyList(),
) {
    override fun toString(): String = "HomeIntentions(others=${others.size})"
}

/** One Intention of the sheet that starts a Rato. The text is the Person's own words, so it is never printed. */
class RatoChoice(val id: Long, val text: String) {
    override fun toString(): String = "RatoChoice(id=$id)"
}

/**
 * Picks the protagonist: the active Intention with the highest id. The Intention has no creation time, but ids are handed
 * out in increasing order and never reused (domain `IntentionState`), so the highest id is the most recently created one.
 * There is no pinned Intention (not approved). Returns null when no Intention is active.
 */
fun homeIntentions(intentions: List<Intention>, spaces: List<Space>): HomeIntentions? {
    val active = intentions.filter { it.isActive }.sortedByDescending { it.id }
    val first = active.firstOrNull() ?: return null
    val space = spaces.firstOrNull { it.intentionId == first.id }
    return HomeIntentions(first.text, space?.name, active.drop(1).map { it.text }, active.map { RatoChoice(it.id, it.text) })
}
