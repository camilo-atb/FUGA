package com.fuga.app.spaces

import android.content.Context
import app.fuga.domain.model.Clock
import app.fuga.domain.nfc.ArrivalDebounce
import app.fuga.domain.nfc.FreshRead
import app.fuga.domain.nfc.NfcTokenCodec
import app.fuga.domain.nfc.RandomBytes
import app.fuga.domain.nfc.SpaceRegistration
import app.fuga.domain.nfc.TagRead
import app.fuga.domain.nfc.TagReadClassifier
import app.fuga.domain.nfc.WriteOutcome
import app.fuga.domain.spaces.Space
import app.fuga.domain.spaces.SpaceRules
import app.fuga.domain.spaces.SpaceBook
import app.fuga.domain.spaces.SpaceState
import app.fuga.domain.spaces.SpaceTransition
import app.fuga.domain.spaces.SpaceWriteResult
import com.fuga.app.data.repo.ArrivalCommit
import com.fuga.app.data.repo.ArrivalRecord
import com.fuga.app.data.repo.ArrivalRepository
import com.fuga.app.data.repo.SpaceRepository
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.NfcAvailability
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcSpaceManager
import com.fuga.app.platform.nfc.TagHandle
import com.fuga.app.platform.nfc.TagIo
import com.fuga.app.platform.nfc.TagListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.time.Duration
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Test-only in-memory store over the pure domain [SpaceBook]; the Intentions come from the Intention fake. */
class FakeSpaceRepository(private val intentions: FakeIntentionRepository = FakeIntentionRepository()) : SpaceRepository {
    private val book = SpaceBook()
    val store = MutableStateFlow(SpaceState())
    var failWrites = false
    var failReads = false
    val items: List<Space> get() = store.value.spaces

    override fun observeAll(): Flow<List<Space>> =
        if (failReads) flow { throw IOException("simulated read failure") } else store.map { it.spaces }

    override suspend fun register(name: String, tokenHash: ByteArray, intentionId: Long?) =
        apply { book.register(store.value, name, tokenHash, intentionId, ::intention) }

    override suspend fun rename(id: Long, name: String) = apply { book.rename(store.value, id, name) }
    override suspend fun setIntention(id: Long, intentionId: Long?) = apply { book.setIntention(store.value, id, intentionId, ::intention) }
    override suspend fun delete(id: Long) = apply { book.delete(store.value, id) }
    override suspend fun findByHash(tokenHash: ByteArray): Space? = store.value.findByHash(tokenHash)

    private fun intention(id: Long) = intentions.items.firstOrNull { it.id == id }

    private fun apply(op: () -> SpaceTransition): SpaceWriteResult {
        if (failWrites) return SpaceWriteResult.Failed
        val t = op()
        store.value = t.state
        return t.result
    }
}

/** Test-only NFC adapter: the state is set by the test; settings openings are counted. */
class FakeNfcSpaceManager(initial: NfcAvailability = NfcAvailability.Available) : NfcSpaceManager {
    val flow = MutableStateFlow(initial)
    override val availability: StateFlow<NfcAvailability> = flow
    var refreshCount = 0
    var settingsOpened = 0
    var settingsCanOpen = true

    override fun refresh() {
        refreshCount++
    }

    override fun openNfcSettings(context: Context): Boolean {
        settingsOpened++
        return settingsCanOpen
    }

    var listener: TagListener? = null
    var readerWanted = false
        private set

    /** Every value passed to setReaderWanted, in order. */
    val readerHistory = mutableListOf<Boolean>()

    override fun setTagListener(listener: TagListener?) {
        this.listener = listener
    }

    override fun setReaderWanted(wanted: Boolean) {
        readerWanted = wanted
        readerHistory += wanted
    }

    /** A tag comes into contact (the reader callback). */
    fun deliver(tag: TagHandle = FakeTagHandle()) = listener?.onTag(tag)
}

class FakeTagHandle : TagHandle

/** Scripted tag I/O. Every attempted record is kept (copied), so a test can see what would have been written. */
class FakeTagIo : TagIo {
    var existing: ExistingTag = ExistingTag.Blank
    val writeResults = ArrayDeque<WriteOutcome>()
    val attempts = mutableListOf<ByteArray>()
    var reads = 0

    /** When set, [readExisting] classifies these two raw sources like the Android adapter does, instead of [existing]. */
    var raw: Pair<ByteArray?, FreshRead>? = null
    private val classifier = TagReadClassifier()

    override fun readExisting(tag: TagHandle): ExistingTag {
        reads++
        val sources = raw ?: return existing
        return when (val read = classifier.classify(sources.first, sources.second)) {
            TagRead.Blank -> ExistingTag.Blank
            TagRead.Foreign -> ExistingTag.Foreign
            TagRead.Incomplete -> ExistingTag.Incomplete
            is TagRead.Fuga -> ExistingTag.Fuga(read.value)
        }
    }

    /** Runs in the middle of a write (the reader state and a second tag can be observed there). */
    var duringWrite: (() -> Unit)? = null

    override fun writeAndVerify(tag: TagHandle, record: ByteArray): WriteOutcome {
        attempts += record.copyOf()
        duringWrite?.invoke()
        return writeResults.removeFirstOrNull() ?: WriteOutcome.VERIFIED
    }
}

/** Monotonic clock set by the test. */
class FakeClock(var elapsed: Long = 1_000, var wall: Long = 0) : Clock {
    override fun nowWallMs(): Long = wall
    override fun elapsedRealtimeMs(): Long = elapsed
    override fun zone(): ZoneId = ZoneId.of("UTC")
}

/** Distinct 16-byte values, so a test can tell tokens apart. */
class CountingBytes : RandomBytes {
    var issued = 0
        private set

    override fun next(count: Int): ByteArray = ByteArray(count) { (issued + 1 + it).toByte() }.also { issued++ }
}

/** Test-only Arrival store: remembers what was asked to be recorded; never a token or a hash. */
class FakeArrivalRepository : ArrivalRepository {
    /** (spaceId, atMs, demo) in call order. */
    val recorded = mutableListOf<Triple<Long, Long, Boolean>>()
    var failWrites = false
    var spaceMissing = false
    private val all = MutableStateFlow<List<ArrivalRecord>>(emptyList())

    override suspend fun record(spaceId: Long, atMs: Long, demo: Boolean): ArrivalCommit {
        if (failWrites) throw IOException("simulated write failure")
        if (spaceMissing) return ArrivalCommit.SpaceMissing
        recorded += Triple(spaceId, atMs, demo)
        val id = recorded.size.toLong()
        all.value = listOf(ArrivalRecord(id, spaceId, atMs, null, demo)) + all.value
        return ArrivalCommit.Recorded(id, null)
    }

    override fun observeAll(): Flow<List<ArrivalRecord>> = all
    override suspend fun count(): Int = recorded.size
}

/** A controller wired with test doubles; the dispatchers are the caller's scope. */
fun newSpacesController(
    spaces: FakeSpaceRepository,
    intentions: FakeIntentionRepository,
    nfc: FakeNfcSpaceManager,
    scope: CoroutineScope,
    tagIo: FakeTagIo = FakeTagIo(),
    clock: FakeClock = FakeClock(),
    bytes: CountingBytes = CountingBytes(),
    arrivalRepository: FakeArrivalRepository = FakeArrivalRepository(),
    demo: () -> Boolean = { false },
    arrivalNoticeMs: Long = 60_000,
    debounceMs: Long = 5_000,
    feedback: ArrivalFeedback = ArrivalFeedback.None,
    rato: com.fuga.app.rato.RatoController? = null,
): SpacesController {
    val rules = SpaceRules()
    val registration = SpaceRegistration(clock, Duration.ofSeconds(30), NfcTokenCodec(bytes), rules)
    val recorder = ArrivalRecorder(arrivalRepository, clock, demo, ArrivalDebounce(debounceMs), rato)
    return SpacesController(
        spaces, intentions, nfc, scope, registration, tagIo, recorder, rules,
        io = Dispatchers.Unconfined, arrivalNoticeMs = arrivalNoticeMs, feedback = feedback, rato = rato,
    )
}

/** A 32-byte hash filled with [seed], for tests (never a real token hash). */
fun fakeHash(seed: Int): ByteArray = ByteArray(32) { seed.toByte() }
