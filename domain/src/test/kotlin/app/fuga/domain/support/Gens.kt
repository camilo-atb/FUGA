package app.fuga.domain.support

import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.engine.InsightProvider
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.DecisionInput
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.InvitationContent
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SelectionSource
import app.fuga.domain.model.SessionFacts
import app.fuga.domain.model.UsageSignal
import app.fuga.domain.model.VerifiableFacts
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import io.kotest.property.Arb
import io.kotest.property.PropTestConfig
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

/** Property tests run at least 100 iterations (DD7); 200 here. */
const val ITERATIONS = 200

fun <A> prop(gen: Arb<A>, iterations: Int = ITERATIONS, seed: Long? = null, body: (A) -> Unit) {
    require(iterations >= 100)
    runBlocking { checkAll(PropTestConfig(iterations = iterations, seed = seed), gen) { a -> body(a) } }
}

/** Runs [body] with a fresh seeded random per iteration (the seed is part of kotest's failure report). A fixed [seed] makes the run repeatable. */
fun propRandom(iterations: Int = ITERATIONS, seed: Long? = null, body: (Random) -> Unit) =
    prop(arbitrary { rs -> rs.random }, iterations, seed, body)

val ZONES: List<ZoneId> = listOf(
    "UTC", "Europe/Madrid", "America/New_York", "Asia/Kolkata", "Pacific/Auckland", "America/Sao_Paulo", "Australia/Lord_Howe",
).map { ZoneId.of(it) }

val UTC: ZoneId = ZoneId.of("UTC")

/** 2026-06-01T09:00:00Z. A calm base for pipeline tests (UTC time 09:00, outside the default quiet hours). */
val BASE_MS: Long = Instant.parse("2026-06-01T09:00:00Z").toEpochMilli()

/** Instants around 2026 DST changes and date rollovers, plus a free range. */
fun Random.instantMs(): Long {
    val specials = listOf(
        "2026-03-29T00:59:59Z", "2026-03-29T01:00:00Z", "2026-10-25T00:59:59Z", "2026-10-25T01:00:00Z",
        "2026-03-08T06:59:59Z", "2026-11-01T05:59:59Z", "2026-12-31T23:59:59Z", "2026-04-04T14:29:59Z",
    ).map { Instant.parse(it).toEpochMilli() }
    return if (nextInt(4) == 0) specials.random(this) + nextLong(-7_200_000L, 7_200_000L)
    else nextLong(1_700_000_000_000L, 1_850_000_000_000L)
}

/** Valid quiet interval (1 h to 12 h). Crosses midnight in about a third of the cases; sometimes forced to cross. */
fun Random.quietInterval(): Pair<LocalTime, LocalTime> {
    if (nextInt(3) == 0) {
        val start = nextInt(18 * 60, 1440)
        val length = nextInt(maxOf(60, 1440 - start), 721) // long enough to pass midnight
        return LocalTime.ofSecondOfDay(start * 60L) to LocalTime.ofSecondOfDay(((start + length) % 1440) * 60L)
    }
    val length = nextInt(60, 721)
    val start = nextInt(1440)
    return LocalTime.ofSecondOfDay(start * 60L) to LocalTime.ofSecondOfDay(((start + length) % 1440) * 60L)
}

fun Random.validSettings(): LimitsSettings {
    val (s, e) = quietInterval()
    return LimitsSettings(nextInt(1, 7), s, e, nextInt(15, 241))
}

/** Arbitrary Unicode text with BMP characters, emoji (surrogate pairs), combining marks and spaces. */
fun Random.unicodeText(minCp: Int, maxCp: Int): String {
    val n = nextInt(minCp, maxCp + 1)
    val pool = listOf("a", "Z", "ñ", "é", "7", " ", "\u0301", "日", "😀", "👩‍💻", "𝔘", "\"", "<", ">", "…", "-")
    val sb = StringBuilder()
    var count = 0
    while (count < n) {
        val piece = if (nextInt(3) == 0) pool.random(this) else String(Character.toChars(nextInt(0x21, 0x2FF)))
        sb.append(piece)
        count += piece.codePointCount(0, piece.length)
    }
    return sb.toString()
}

fun Random.intentions(maxSize: Int = 6): List<IntentionRef> {
    val ids = (1L..20L).shuffled(this).take(nextInt(0, maxSize + 1))
    return ids.map { IntentionRef(it, unicodeText(1, 80).trim().ifEmpty { "x" }, nextInt(3) != 0) }
}

fun Random.limitsState(nowMs: Long, zone: ZoneId, ids: List<Long>): LimitsState {
    val policy = LimitsPolicy()
    val today = policy.dateKey(nowMs, zone)
    val other = policy.dateKey(nowMs - 86_400_000L * nextInt(1, 4), zone)
    fun key() = when (nextInt(3)) { 0 -> null; 1 -> today; else -> other }
    return LimitsState(
        dailyCount = nextInt(0, 8), dailyDateKey = key(),
        consecutiveRejections = nextInt(0, 6), rejectionsDateKey = key(),
        pausedUntilMs = when (nextInt(3)) { 0 -> null; 1 -> nowMs + nextLong(1, 10_000_000L); else -> nowMs - nextLong(0, 10_000_000L) },
        lastOfferedIntentionId = if (ids.isEmpty() || nextInt(3) == 0) null else if (nextInt(4) == 0) 99L else ids.random(this),
    )
}

/** Durations around the Threshold, including exactly equal. */
fun Random.durationAround(thresholdSeconds: Long): Long = when (nextInt(5)) {
    0 -> thresholdSeconds
    1 -> maxOf(0L, thresholdSeconds - 1)
    2 -> thresholdSeconds + 1
    else -> nextLong(0, thresholdSeconds * 2 + 5)
}

/** Spy provider: counts calls and delegates to the rule-based provider. */
class SpyProvider(private val delegate: InsightProvider) : InsightProvider {
    var calls = 0
        private set

    override fun compose(facts: VerifiableFacts, selected: IntentionRef, source: SelectionSource, language: Language): InvitationContent {
        calls++
        return delegate.compose(facts, selected, source, language)
    }
}

object Fixtures {
    val catalog: TemplateCatalog by lazy { TemplateCatalog(ClasspathTemplateSource()) }
    val renderer: TemplateRenderer by lazy { TemplateRenderer(catalog) }
    fun spy() = SpyProvider(RuleBasedInsightProvider(renderer))
    fun engine(provider: InsightProvider = spy()) = DefaultInsightEngine(LimitsPolicy(), provider)
}

val THRESHOLDS_SECONDS = listOf(15L, 60L, 900L, 5400L)

/** A general DecisionInput (limits, Intentions and time are random; some inputs are blocked, some are not). */
fun Random.decisionInput(thresholdSeconds: Long = THRESHOLDS_SECONDS.random(this)): DecisionInput {
    val now = instantMs()
    val zone = ZONES.random(this)
    val ints = intentions()
    val state = limitsState(now, zone, ints.map { it.id })
    return DecisionInput(
        session = SessionFacts("k", "pkg.app", unicodeText(0, 60), durationAround(thresholdSeconds), nextInt(4) == 0),
        thresholdSeconds = thresholdSeconds,
        intentions = ints,
        preferredIntentionId = if (ints.isEmpty() || nextInt(3) == 0) null else if (nextInt(5) == 0) 98L else ints.random(this).id,
        limits = state,
        settings = validSettings(),
        nowMs = now,
        zone = zone,
        language = Language.entries.random(this),
        demo = nextBoolean(),
    )
}

/**
 * A DecisionInput that no limit blocks: UTC, local time exactly at quiet end (outside, end is excluded), empty
 * counters, no Pause, prolonged Session, not yet invited. Intentions and the preferred one stay random.
 */
fun Random.permissiveInput(): DecisionInput {
    val base = decisionInput()
    val settings = validSettings()
    val day = Instant.ofEpochMilli(base.nowMs).atZone(UTC).toLocalDate()
    val now = day.atTime(settings.quietEnd).atZone(UTC).toInstant().toEpochMilli()
    val ints = base.intentions
    return base.copy(
        session = base.session.copy(
            durationSeconds = base.thresholdSeconds + nextLong(0, 5_000),
            alreadyInvited = false,
        ),
        limits = LimitsState(lastOfferedIntentionId = base.limits.lastOfferedIntentionId),
        settings = settings,
        nowMs = now,
        zone = UTC,
        intentions = ints,
    )
}

fun inputArb(): Arb<DecisionInput> = arbitrary { rs -> rs.random.decisionInput() }

/** Signal generator for Observed_Apps and anonymous packages, with edge gaps (29 999, 30 000, 30 001 ms). */
fun Random.signalSequence(maxLen: Int = 30, apps: List<String> = listOf("pkg.a", "pkg.b"), base: Long = 1_000_000L): List<UsageSignal> {
    val gaps = listOf(0L, 1L, 500L, 29_999L, 30_000L, 30_001L, 60_000L, 600_000L)
    var t = base
    val out = ArrayList<UsageSignal>()
    repeat(nextInt(0, maxLen + 1)) {
        t += if (nextInt(3) == 0) nextLong(0, 100_000) else gaps.random(this)
        val app = apps.random(this)
        out += when (nextInt(6)) {
            0, 1 -> UsageSignal.foreground(t, app, "C1")
            2 -> UsageSignal.background(t, app, "C1")
            3 -> UsageSignal.stopped(t, app, "C1")
            4 -> if (nextBoolean()) UsageSignal.foreground(t, null) else UsageSignal.screenInteractive(t)
            else -> UsageSignal.screenNonInteractive(t)
        }
    }
    return out
}

/** Splits [list] into consecutive parts (possibly empty parts). */
fun <T> Random.partition(list: List<T>): List<List<T>> {
    val cuts = List(nextInt(0, 5)) { nextInt(0, list.size + 1) }.sorted()
    val parts = ArrayList<List<T>>()
    var from = 0
    for (c in cuts + list.size) {
        parts += list.subList(from, c)
        from = c
    }
    return parts
}


/** One visible character (one extended grapheme cluster) per entry, written with escapes: ASCII, accented letters, combining marks, emoji, flags, ZWJ sequences, skin-tone modifiers. */
val GRAPHEME_PIECES: List<String> = listOf(
    "a", "Z", "7", "-", "\u00F1", "\u00E9", "e\u0301", "n\u0303", "a\u0301\u0302", // plain, precomposed, letter + combining marks
    "\uD83D\uDC4D", "\uD83D\uDE00", // thumbs up, grinning face
    "\uD83D\uDC4D\uD83C\uDFFD", // thumbs up + skin-tone modifier
    "\uD83C\uDDEA\uD83C\uDDF8", "\uD83C\uDDFA\uD83C\uDDF8", // flags (two regional indicators)
    "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67", "\uD83D\uDC69\u200D\uD83D\uDCBB", // ZWJ family, ZWJ technologist
    "\u65E5", " ",
)

/** Independent oracle for [graphemeText]: the pieces whose concatenation is the text, one visible character each. */
fun Random.graphemePieces(minG: Int, maxG: Int): List<String> = List(nextInt(minG, maxG + 1)) { GRAPHEME_PIECES.random(this) }

/** Number of visible characters of [pieces] after trimming: leading and trailing space pieces do not count. */
fun visibleCountOfTrimmed(pieces: List<String>): Int {
    val first = pieces.indexOfFirst { it != " " }
    if (first < 0) return 0
    return pieces.indexOfLast { it != " " } - first + 1
}