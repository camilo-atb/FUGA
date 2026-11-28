package com.fuga.app.history

import app.fuga.domain.history.HistoryCounts
import app.fuga.domain.history.HistoryEntry
import com.fuga.app.data.repo.HistoryRepository
import com.fuga.app.data.repo.HistoryWrite
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

/** In-memory History for controller and screen tests. A failed deletion keeps every entry, like the Room transaction. */
class FakeHistoryRepository(initial: List<HistoryEntry> = emptyList()) : HistoryRepository {
    val entries = MutableStateFlow(initial)
    var failDelete = false
    var failPurge = false
    var failRead = false
    var deleteCalls = 0
    val purgeAt = mutableListOf<Long>()

    override fun observeEntries(): Flow<List<HistoryEntry>> =
        if (failRead) flow { error("storage failed") } else entries

    override suspend fun deleteAll(): HistoryWrite {
        deleteCalls++
        if (failDelete) return HistoryWrite.Failed
        val n = entries.value.size
        entries.value = emptyList()
        return HistoryWrite.Done(n)
    }

    override suspend fun purgeExpired(nowMs: Long): HistoryWrite {
        purgeAt += nowMs
        return if (failPurge) HistoryWrite.Failed else HistoryWrite.Done(0)
    }

    override suspend fun counts(): HistoryCounts = HistoryCounts.of(emptyList(), 0)
}

/**
 * Fixed formats for screen tests: full text "T<ms>", time-only text "t<ms>", a fixed zone and a fixed "now". With the default
 * [now] (2026-11-28 12:00 UTC) small epoch values fall in 1970, so they show under a full-date heading.
 */
class TestHistoryFormats(
    private val zone: java.time.ZoneId = java.time.ZoneId.of("UTC"),
    private val now: Long = java.time.Instant.parse("2026-11-28T12:00:00Z").toEpochMilli(),
) : HistoryFormats {
    override fun dateTime(epochMs: Long) = "T$epochMs"
    override fun timeOnly(epochMs: Long) = "t$epochMs"
    override fun fullDate(day: java.time.LocalDate) = "D$day"
    override fun zone() = zone
    override fun nowMs() = now
}
