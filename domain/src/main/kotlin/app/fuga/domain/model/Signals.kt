package app.fuga.domain.model

/**
 * Kinds of [UsageSignal] that reach the SessionTracker (design.md, "SessionTracker" inputs; D2-N1).
 * All other platform event types are ignored by the `:app` mapper and never get here.
 */
enum class SignalKind {
    /** `ACTIVITY_RESUMED`. With a non-null appId it is an Observed_App; with null it is any other package. */
    FOREGROUND,

    /** `ACTIVITY_PAUSED` of an Observed_App. */
    BACKGROUND,

    /** `ACTIVITY_STOPPED` of an Observed_App (marks a forced close even without BACKGROUND). */
    STOPPED,

    /** `SCREEN_INTERACTIVE`. Opens nothing by itself. */
    SCREEN_INTERACTIVE,

    /** `SCREEN_NON_INTERACTIVE`. Ends every Session at once, no tolerance. */
    SCREEN_NON_INTERACTIVE,
}

/**
 * One normalized usage signal. Time is the wall-clock timestamp of the platform event (epoch ms).
 *
 * - [appId]: package of an Observed_App, or null for "any other package" (the `:app` mapper replaces the
 *   package of every non-observed app by null, so the domain never sees it, 4.10).
 * - [className]: used only for the in-memory deduplication key. Null for non-observed apps.
 *
 * [toString] is redacted on purpose: package and class names must never reach logs (13.5).
 */
data class UsageSignal(
    val atMs: Long,
    val kind: SignalKind,
    val appId: String? = null,
    val className: String? = null,
) {
    init {
        when (kind) {
            SignalKind.BACKGROUND, SignalKind.STOPPED ->
                require(appId != null) { "$kind needs an Observed_App" }
            SignalKind.SCREEN_INTERACTIVE, SignalKind.SCREEN_NON_INTERACTIVE ->
                require(appId == null && className == null) { "screen signals carry no app" }
            SignalKind.FOREGROUND -> require(appId != null || className == null) { "an anonymous signal carries no class" }
        }
    }

    override fun toString(): String = "UsageSignal(atMs=$atMs, kind=$kind, app=${appId?.let { "#" + Integer.toHexString(it.hashCode()) }})"

    companion object {
        fun foreground(atMs: Long, appId: String?, className: String? = null) = UsageSignal(atMs, SignalKind.FOREGROUND, appId, className)
        fun background(atMs: Long, appId: String, className: String? = null) = UsageSignal(atMs, SignalKind.BACKGROUND, appId, className)
        fun stopped(atMs: Long, appId: String, className: String? = null) = UsageSignal(atMs, SignalKind.STOPPED, appId, className)
        fun screenInteractive(atMs: Long) = UsageSignal(atMs, SignalKind.SCREEN_INTERACTIVE)
        fun screenNonInteractive(atMs: Long) = UsageSignal(atMs, SignalKind.SCREEN_NON_INTERACTIVE)
    }
}
