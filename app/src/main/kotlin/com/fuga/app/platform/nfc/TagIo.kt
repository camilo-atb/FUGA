package com.fuga.app.platform.nfc

import android.nfc.FormatException
import android.nfc.NdefMessage
import android.nfc.Tag
import android.nfc.TagLostException
import android.nfc.tech.MifareUltralight
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.nfc.tech.TagTechnology
import app.fuga.domain.nfc.FreshRead
import app.fuga.domain.nfc.IoPhase
import app.fuga.domain.nfc.PresenceClassifier
import app.fuga.domain.nfc.NfcTokenCodec
import app.fuga.domain.nfc.TagRead
import app.fuga.domain.nfc.TagReadClassifier
import app.fuga.domain.nfc.WriteOutcome
import java.io.ByteArrayOutputStream
import java.io.IOException

/** A tag in contact, opaque to everything except the [TagIo] that understands it. Never logged. */
interface TagHandle

/** The Android tag. The tag id is never read. */
class AndroidTagHandle(val tag: Tag) : TagHandle {
    override fun toString(): String = "AndroidTagHandle"
}

/** What a tag held before FUGA touched it. [Fuga] carries the 16-byte value of a valid FUGA record. */
sealed interface ExistingTag {
    /** No NDEF message, an empty one, or an unformatted tag that can be formatted. */
    data object Blank : ExistingTag

    /** A complete message that is not a FUGA record (text, another MIME type, several records, wrong length). */
    data object Foreign : ExistingTag

    class Fuga(val value: ByteArray) : ExistingTag {
        override fun toString(): String = "Fuga"
    }

    /** The read failed or was cut short (the tag left, weak coupling). Never "invalid format" (9.19). */
    data object Incomplete : ExistingTag

    /** Neither NDEF nor formattable: nothing FUGA can use. */
    data object Incompatible : ExistingTag
}

/**
 * The Android I/O of registration (design "Write", "Per-tag check"). Blocking: callers run it off the main thread.
 * One call is one attempt; the single automatic retry belongs to the registration state machine, which calls
 * [writeAndVerify] again. Nothing here logs or stores a value, a hash or a tag id.
 */
interface TagIo {
    /** Reads what the tag holds without writing anything. */
    fun readExisting(tag: TagHandle): ExistingTag

    /** Writes [record] (one NDEF record) and reads it back in the same connection; see [WriteOutcome]. */
    fun writeAndVerify(tag: TagHandle, record: ByteArray): WriteOutcome
}

/**
 * Validated in PoC-8 (probe): `Ndef` connect, size and writable checks, write, read back in the same connection, and if
 * the read-back differs a raw `MifareUltralight` page read for the comparison; `NdefFormatable.format` for unformatted
 * tags. [codec] only recognises the FUGA record.
 */
class AndroidTagIo(codec: NfcTokenCodec = NfcTokenCodec()) : TagIo {
    private val classifier = TagReadClassifier(codec)

    override fun readExisting(tag: TagHandle): ExistingTag {
        val t = (tag as? AndroidTagHandle)?.tag ?: return ExistingTag.Incompatible
        val ndef = Ndef.get(t)
            ?: return if (NdefFormatable.get(t) != null) ExistingTag.Blank else ExistingTag.Incompatible
        // Read by the system at discovery (reader mode keeps the NDEF check on); may be null on a weak read.
        val cached = try {
            ndef.cachedNdefMessage?.toByteArray()
        } catch (_: RuntimeException) {
            null
        }
        val fresh = try {
            ndef.connect()
            try {
                FreshRead.Message(ndef.ndefMessage?.toByteArray())
            } finally {
                closeQuietly { ndef.close() }
            }
        } catch (_: FormatException) {
            FreshRead.Malformed
        } catch (_: IOException) {
            // TagLostException is an IOException: the tag left or the read was cut short.
            FreshRead.Failed
        } catch (_: SecurityException) {
            FreshRead.Failed
        }
        return when (val read = classifier.classify(cached, fresh)) {
            TagRead.Blank -> ExistingTag.Blank
            TagRead.Foreign -> ExistingTag.Foreign
            TagRead.Incomplete -> ExistingTag.Incomplete
            is TagRead.Fuga -> ExistingTag.Fuga(read.value)
        }
    }

    override fun writeAndVerify(tag: TagHandle, record: ByteArray): WriteOutcome {
        val t = (tag as? AndroidTagHandle)?.tag ?: return WriteOutcome.INCOMPATIBLE
        val message = try {
            NdefMessage(record)
        } catch (_: FormatException) {
            return WriteOutcome.WRITE_FAILED
        }
        return try {
            val ndef = Ndef.get(t)
            if (ndef != null) writeNdef(t, ndef, message) else formatAndVerify(t, message)
        } catch (_: TagLostException) {
            WriteOutcome.TAG_LOST
        } catch (_: SecurityException) {
            // "Tag is out of date": the tag left the field.
            WriteOutcome.TAG_LOST
        } catch (_: IOException) {
            WriteOutcome.WRITE_FAILED
        } catch (_: FormatException) {
            WriteOutcome.WRITE_FAILED
        }
    }

    /** True if [tech] connects; a failure means the tag is not reachable. */
    private fun connectOrFalse(tech: TagTechnology): Boolean = try {
        tech.connect()
        true
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalStateException) {
        false
    }

    /** After an I/O failure on a connected [tech]: close, try one reconnect, close again, and classify by presence. */
    private fun classifyAfterIoFailure(tech: TagTechnology, phase: IoPhase): WriteOutcome {
        closeQuietly { tech.close() }
        val reconnected = connectOrFalse(tech)
        closeQuietly { tech.close() }
        return PresenceClassifier.classify(true, true, phase, reconnected) ?: WriteOutcome.WRITE_FAILED
    }

    private fun writeNdef(tag: Tag, ndef: Ndef, message: NdefMessage): WriteOutcome {
        val want = message.toByteArray()
        var readBack: NdefMessage? = null
        if (!connectOrFalse(ndef)) return PresenceClassifier.classify(false, false, IoPhase.WRITE, false)!!
        try {
            if (!ndef.isWritable || ndef.maxSize < want.size) return WriteOutcome.INCOMPATIBLE
            try {
                ndef.writeNdefMessage(message)
            } catch (e: TagLostException) {
                throw e
            } catch (_: IOException) {
                return classifyAfterIoFailure(ndef, IoPhase.WRITE)
            }
            // Read back inside the same open connection (PoC-8: stale reads come from reconnecting).
            readBack = try {
                ndef.ndefMessage
            } catch (e: TagLostException) {
                throw e
            } catch (_: IOException) {
                // Gone -> hold still; still present -> fall through to the raw comparison.
                if (classifyAfterIoFailure(ndef, IoPhase.READBACK) == WriteOutcome.TAG_LOST) return WriteOutcome.TAG_LOST
                null
            } catch (_: FormatException) {
                null
            }
        } finally {
            closeQuietly { ndef.close() }
        }
        if (readBack?.toByteArray()?.contentEquals(want) == true) return WriteOutcome.VERIFIED
        // The same-connection read can return stale data on some tags: compare through raw pages.
        return if (readRawNdef(tag)?.contentEquals(want) == true) WriteOutcome.VERIFIED else WriteOutcome.VERIFY_FAILED
    }

    private fun formatAndVerify(tag: Tag, message: NdefMessage): WriteOutcome {
        val formatable = NdefFormatable.get(tag) ?: return WriteOutcome.INCOMPATIBLE
        if (!connectOrFalse(formatable)) return PresenceClassifier.classify(false, false, IoPhase.WRITE, false)!!
        try {
            try {
                formatable.format(message)
            } catch (e: TagLostException) {
                throw e
            } catch (_: IOException) {
                return classifyAfterIoFailure(formatable, IoPhase.WRITE)
            }
        } finally {
            closeQuietly { formatable.close() }
        }
        // A formatted tag has no Ndef technology in this Tag object, so the comparison uses raw pages.
        return if (readRawNdef(tag)?.contentEquals(message.toByteArray()) == true) WriteOutcome.VERIFIED else WriteOutcome.VERIFY_FAILED
    }

    /** NDEF message bytes of an Ultralight-family tag from its TLV, or null. Used only for the comparison. */
    private fun readRawNdef(tag: Tag): ByteArray? {
        val mfu = MifareUltralight.get(tag) ?: return null
        // A tag that cannot be reached is a weak contact, not a defective tag.
        if (!connectOrFalse(mfu)) throw TagLostException("not reachable")
        return try {
            val buffer = ByteArrayOutputStream()
            var page = FIRST_DATA_PAGE
            var needed = -1
            var header = 0
            while (page <= LAST_PAGE_TO_READ) {
                buffer.write(mfu.readPages(page))
                page += 4
                val bytes = buffer.toByteArray()
                if (bytes.isNotEmpty() && bytes[0] != NDEF_TLV) return null
                if (needed < 0 && bytes.size >= 2) {
                    val length = bytes[1].toInt() and 0xFF
                    if (length == 0xFF) {
                        if (bytes.size >= 4) {
                            header = 4
                            needed = 4 + (((bytes[2].toInt() and 0xFF) shl 8) or (bytes[3].toInt() and 0xFF))
                        }
                    } else {
                        header = 2
                        needed = 2 + length
                    }
                }
                if (needed in 0..bytes.size) return bytes.copyOfRange(header, needed)
            }
            null
        } catch (e: TagLostException) {
            throw e
        } catch (_: IOException) {
            if (classifyAfterIoFailure(mfu, IoPhase.READBACK) == WriteOutcome.TAG_LOST) throw TagLostException("gone")
            null
        } finally {
            closeQuietly { mfu.close() }
        }
    }

    private inline fun closeQuietly(close: () -> Unit) {
        try {
            close()
        } catch (_: IOException) {
            // nothing to do: the connection is gone
        }
    }

    private companion object {
        const val FIRST_DATA_PAGE = 4
        const val LAST_PAGE_TO_READ = 130
        const val NDEF_TLV: Byte = 0x03
    }
}
