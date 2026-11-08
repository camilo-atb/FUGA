package app.fuga.domain.model

import java.time.ZoneId

/** Shipped languages (requirement 17). Template catalogs exist for each of them. */
enum class Language { EN, ES }

/** Language_Setting (17.2): follow the system, or force one shipped language. */
enum class LanguageSetting { SYSTEM, EN, ES }

/** Theme_Mode (17.7). */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * The only way domain code obtains time (CL8, 8.12). Domain logic itself receives instants as
 * plain parameters; this interface is for the loop and the scheduler.
 *
 * - [nowWallMs]: wall clock (epoch ms). Same domain as UsageEvents timestamps. Used for Session
 *   boundaries, local dates and quiet hours only.
 * - [elapsedRealtimeMs]: monotonic clock. Used only to schedule ticks (D2-N5).
 * - [zone]: the zone in effect at the moment of the call.
 */
interface Clock {
    fun nowWallMs(): Long
    fun elapsedRealtimeMs(): Long
    fun zone(): ZoneId
}
