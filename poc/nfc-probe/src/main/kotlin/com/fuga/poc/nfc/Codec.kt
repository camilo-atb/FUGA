package com.fuga.poc.nfc

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Minimal re-implementation of the domain NfcTokenCodec (domain/.../nfc/Nfc.kt): 16-byte SecureRandom value, SHA-256 hex,
 * one NDEF short MIME record (header 0xD2) of type application/vnd.fuga.space. Same byte layout and validation rules.
 */
object Codec {
    const val MIME = "application/vnd.fuga.space"
    const val VALUE_LENGTH = 16
    private const val HEADER: Byte = 0xD2.toByte()
    private val typeBytes = MIME.toByteArray(Charsets.US_ASCII)
    private val secure = SecureRandom()

    fun generate(): ByteArray = ByteArray(VALUE_LENGTH).also { secure.nextBytes(it) }

    fun hashHex(value: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(value).joinToString("") { "%02x".format(it.toInt() and 0xFF) }

    fun buildRecord(value: ByteArray): ByteArray {
        require(value.size == VALUE_LENGTH)
        val out = ByteArray(3 + typeBytes.size + value.size)
        out[0] = HEADER
        out[1] = typeBytes.size.toByte()
        out[2] = value.size.toByte()
        typeBytes.copyInto(out, 3)
        value.copyInto(out, 3 + typeBytes.size)
        return out
    }

    /** The 16-byte value, or null when the bytes are not exactly one valid FUGA record. */
    fun parse(bytes: ByteArray): ByteArray? {
        if (bytes.size < 3 || bytes[0] != HEADER) return null
        val typeLength = bytes[1].toInt() and 0xFF
        val payloadLength = bytes[2].toInt() and 0xFF
        if (typeLength != typeBytes.size || payloadLength != VALUE_LENGTH) return null
        if (bytes.size != 3 + typeLength + payloadLength) return null
        if (!bytes.copyOfRange(3, 3 + typeLength).contentEquals(typeBytes)) return null
        return bytes.copyOfRange(3 + typeLength, bytes.size)
    }
}
