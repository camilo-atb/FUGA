package com.fuga.app.history

import app.fuga.domain.history.DailyGate
import app.fuga.domain.history.HistoryEntry
import app.fuga.domain.model.Clock
import com.fuga.app.data.repo.HistoryRepository
import com.fuga.app.data.repo.HistoryWrite
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** What the list area shows (10.3). */
sealed interface HistoryLoad {
    data object Loading : HistoryLoad
    data object Failed : HistoryLoad
    data class Ready(val entries: List<HistoryEntry>) : HistoryLoad
}

/** One status message at a time, after a deletion (10.7, 10.10). */
enum class HistoryNotice { DELETED, DELETE_FAILED }

data class HistoryUiState(
    val load: HistoryLoad = HistoryLoad.Loading,
    /** The delete-all confirmation is open (10.6). Nothing is changed before the confirmation. */
    val confirmingDelete: Boolean = false,
    val notice: HistoryNotice? = null,
    /** A deletion is running; further requests are ignored. */
    val busy: Boolean = false,
)

/** State holder of the History screen (task 10.2, 10.3). Same pattern as the Intentions controller. */
class HistoryController(
    private val repository: HistoryRepository,
    private val scope: CoroutineScope,
) {
    private val ui = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = ui

    private var loading: Job? = null

    init {
        load()
    }

    /** (Re)starts reading the list. A read error shows an error state with a retry action. */
    fun load() {
        loading?.cancel()
        ui.update { it.copy(load = HistoryLoad.Loading) }
        loading = scope.launch {
            try {
                repository.observeEntries().collect { entries -> ui.update { it.copy(load = HistoryLoad.Ready(entries)) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ui.update { it.copy(load = HistoryLoad.Failed) }
            }
        }
    }

    fun requestDelete() {
        if (ui.value.busy) return
        ui.update { it.copy(confirmingDelete = true, notice = null) }
    }

    /** Cancel keeps every record and leaves the History unchanged (10.15). */
    fun cancelDelete() {
        ui.update { it.copy(confirmingDelete = false) }
    }

    fun confirmDelete() {
        if (!ui.value.confirmingDelete || ui.value.busy) return
        ui.update { it.copy(confirmingDelete = false, busy = true) }
        scope.launch {
            val result = try {
                repository.deleteAll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                HistoryWrite.Failed
            }
            ui.update {
                it.copy(
                    busy = false,
                    notice = if (result is HistoryWrite.Done) HistoryNotice.DELETED else HistoryNotice.DELETE_FAILED,
                )
            }
        }
    }

    fun clearNotice() {
        ui.update { it.copy(notice = null) }
    }
}

/**
 * Formats a stored UTC instant for display (task 10.1: "display from stored epoch ms"). The zone and the locale are
 * injected and read at each call, so a zone change or a language change shows the same record at its new local time and
 * nothing stored is rewritten. Locale-aware, short style.
 */
class HistoryTimeFormatter(
    private val zoneProvider: () -> ZoneId,
    private val locale: () -> Locale,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) : HistoryFormats {
    /** Full date and time: the self-contained text a screen reader speaks. */
    fun format(epochMs: Long): String =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale())
            .withZone(zoneProvider())
            .format(Instant.ofEpochMilli(epochMs))

    override fun dateTime(epochMs: Long): String = format(epochMs)

    override fun timeOnly(epochMs: Long): String =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            .withLocale(locale())
            .withZone(zoneProvider())
            .format(Instant.ofEpochMilli(epochMs))

    override fun fullDate(day: LocalDate): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale()).format(day)

    override fun zone(): ZoneId = zoneProvider()

    override fun nowMs(): Long = nowProvider()
}

/** What the History screen needs to show times and days. Zone, locale and "now" are read at each call (zone or language changes apply live). */
interface HistoryFormats {
    /** Full local date and time, spoken by a screen reader. */
    fun dateTime(epochMs: Long): String

    /** Local time only, shown in the row under its day heading. */
    fun timeOnly(epochMs: Long): String

    /** The full localized date of a day heading ("Today" and "Yesterday" are strings). */
    fun fullDate(day: LocalDate): String

    fun zone(): ZoneId

    fun nowMs(): Long
}

/**
 * Runs the 90-day retention (10.8). [onAppOpen] runs every time the app comes to the foreground (cheap and idempotent);
 * [onMonitorCycle] is called after each committed monitor tick and runs at most once per local day (the first cycle of the
 * day). A failed run marks nothing, so the next check retries (10.10). Nothing here is logged.
 */
class HistoryRetention(
    private val repository: HistoryRepository,
    private val clock: Clock,
    private val gate: DailyGate,
) {
    suspend fun onAppOpen() {
        run()
    }

    suspend fun onMonitorCycle() {
        if (gate.isDue(clock.nowWallMs(), clock.zone())) run()
    }

    private suspend fun run() {
        val now = clock.nowWallMs()
        if (repository.purgeExpired(now) is HistoryWrite.Done) gate.markDone(now, clock.zone())
    }
}
