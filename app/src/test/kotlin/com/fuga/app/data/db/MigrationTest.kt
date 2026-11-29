package com.fuga.app.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Migration test (task 3.3, 13.8). `MigrationTestHelper` (room-testing) was tried and dropped: on Robolectric the unit-test
 * source set cannot see the exported schema JSON as assets, and putting the schemas in the main assets would ship them in
 * the APK. Equivalent test with a real SQLite database:
 *
 * 1. a version 1 database is built from the committed `1.json` (its `createSql`, `setupQueries`, `identityHash`, and
 *    `PRAGMA user_version = 1`), with Intentions in it;
 * 2. the real Room database is opened on it with the real [FugaDatabase.ALL_MIGRATIONS] and no destructive fallback.
 *    Room runs the migration and then validates the resulting tables, columns, foreign keys and indices against the
 *    version 2 schema compiled into the app (the one exported as `2.json`), so a wrong migration fails here.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "migration-test.db"

    private val schemaDir = File(System.getProperty("app.schema.dir") ?: error("app.schema.dir not set"))
        .resolve("com.fuga.app.data.db.FugaDatabase")

    @Before
    fun clean() {
        context.deleteDatabase(name)
    }

    @After
    fun cleanUp() {
        context.deleteDatabase(name)
    }

    /** Creates the version [version] file exactly as Room did then (tables, master table with the identity hash). */
    private fun createVersion(version: Int, vararg insertSql: String) {
        val db = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        try {
            val schema = JSONObject(File(schemaDir, "$version.json").readText(Charsets.UTF_8)).getJSONObject("database")
            assertEquals(version, schema.getInt("version"))
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i)
                db.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", e.getString("tableName")))
                // Version 2 and later declare indices; version 1 has none.
                val indices = e.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", e.getString("tableName")))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) {
                db.execSQL(setup.getString(i))
            }
            insertSql.forEach { db.execSQL(it) }
            db.version = version
        } finally {
            db.close()
        }
    }

    private fun createVersion1(vararg insertSql: String) = createVersion(1, *insertSql)

    private fun room() = Room.databaseBuilder(context, FugaDatabase::class.java, name)
        .addMigrations(*FugaDatabase.ALL_MIGRATIONS)
        .build()

    @Test
    fun exportedSchemasForVersions1To9ExistAndMigrationsCoverThem() {
        for (v in 1..9) assertTrue("$v.json", File(schemaDir, "$v.json").isFile)
        assertEquals(
            listOf(1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 7, 7 to 8, 8 to 9),
            FugaDatabase.ALL_MIGRATIONS.map { it.startVersion to it.endVersion },
        )
    }

    @Test
    fun migrating8To9KeepsEveryRowAndAddsAnEmptyRatoTableWithItsRules() = runBlocking {
        createVersion(
            8,
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO observed_app (package_name, display_name, threshold_minutes, preferred_intention_id, observed) VALUES ('a.one', 'One', 20, 1, 1)",
            "INSERT INTO space (id, name, token_hash, intention_id) VALUES (1, 'Desk', X'0909090909090909090909090909090909090909090909090909090909090909', 1)",
            "INSERT INTO invitation_record (id, session_key, decided_at_ms, local_day, package_name, session_duration_seconds, " +
                "session_started_at_ms, offered_intention_id, chosen_intention_id, response, demo, published_at_ms, responded_at_ms, notification_id) " +
                "VALUES (1, 'k', 1000, '2026-11-27', 'a.one', 900, 100, 1, 1, 'accepted', 0, 1100, 1200, 7)",
            "INSERT INTO arrival (id, space_id, arrived_at_ms, invitation_id, demo) VALUES (1, 1, 5000, 1, 0)",
            "INSERT INTO limit_state (id, daily_count, daily_date_key, consecutive_rejections, rejections_date_key, paused_until_ms, last_offered_intention_id) " +
                "VALUES (1, 3, '2026-11-27', 2, '2026-11-27', 777, 1)",
            "INSERT INTO demo_limit_state (id, daily_count, daily_date_key, consecutive_rejections, rejections_date_key, paused_until_ms, last_offered_intention_id) " +
                "VALUES (1, 6, '2026-11-27', 0, NULL, NULL, NULL)",
        )
        val db = room()
        try {
            // Everything from version 8 is kept, and the limit rows are unchanged.
            assertEquals(listOf("Read a chapter"), db.intentions().observeAll().first().map { it.text })
            assertEquals(20, db.observedApps().anyByPackage("a.one")!!.thresholdMinutes)
            assertEquals(listOf("Desk"), db.spaces().observeAll().first().map { it.name })
            assertEquals("accepted", db.invitations().byId(1)!!.response)
            assertEquals(5_000L, db.arrivals().byId(1)!!.arrivedAtMs)
            assertEquals(LimitStateEntity(1, 3, "2026-11-27", 2, "2026-11-27", 777, 1), db.limitState().load())
            assertEquals(DemoLimitStateEntity(1, 6, "2026-11-27", 0, null, null, null), db.demoLimitState().load())
            // The new table starts empty (no row = no Rato) and works: unclosed defaults to 0, one active Rato, SET NULL, unique Arrival.
            assertEquals(0, db.ratos().count())
            assertEquals(null, db.ratos().active())
            fun row(started: Long, arrival: Long?, space: Long?) = RatoEntity(
                startedAtMs = started, endedAtMs = null, durationSeconds = null, startedBy = "NFC", endedBy = null,
                intentionId = 1, spaceId = space, arrivalId = arrival, intentionTextSnapshot = "Read a chapter",
                spaceNameSnapshot = "Desk", demo = false,
            )
            val id = db.ratos().startIfNoneActive(row(9_000, arrival = 1, space = 1))
            assertTrue(id > 0)
            assertFalse(db.ratos().byId(id)!!.unclosed)
            assertEquals(-1L, db.ratos().startIfNoneActive(row(9_500, arrival = null, space = null)))
            db.ratos().close(id, 12_000, 3, "MANUAL", false)
            assertTrue(runCatching { db.ratos().insert(row(20_000, arrival = 1, space = null)) }.isFailure)
            db.spaces().delete(1)
            assertEquals(null, db.ratos().byId(id)!!.spaceId)
            db.arrivals().deleteAll()
            assertEquals(null, db.ratos().byId(id)!!.arrivalId)
            db.intentions().delete(1)
            assertEquals(1L, db.ratos().byId(id)!!.intentionId)
        } finally {
            db.close()
        }
    }
    @Test
    fun migrating7To8KeepsTheNormalLimitRowUnchangedAndAddsAnEmptySeparateDemoTable() = runBlocking {
        createVersion(
            7,
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO observed_app (package_name, display_name, threshold_minutes, preferred_intention_id, observed) VALUES ('a.one', 'One', 20, 1, 1)",
            "INSERT INTO invitation_record (id, session_key, decided_at_ms, local_day, package_name, session_duration_seconds, " +
                "session_started_at_ms, offered_intention_id, chosen_intention_id, response, demo, published_at_ms, responded_at_ms, notification_id) " +
                "VALUES (1, 'k', 1000, '2026-11-20', 'a.one', 900, 100, 1, 1, 'accepted', 0, 1100, 1200, 7)",
            "INSERT INTO arrival (id, space_id, arrived_at_ms, invitation_id, demo) VALUES (1, NULL, 5000, 1, 0)",
            "INSERT INTO limit_state (id, daily_count, daily_date_key, consecutive_rejections, rejections_date_key, paused_until_ms, last_offered_intention_id) " +
                "VALUES (1, 3, '2026-11-20', 2, '2026-11-20', 777, 1)",
        )
        val db = room()
        try {
            // The normal row survives unchanged: daily count 3 of 2026-11-20, and every other field.
            assertEquals(
                LimitStateEntity(1, 3, "2026-11-20", 2, "2026-11-20", 777, 1),
                db.limitState().load(),
            )
            // Everything else from version 7 is kept.
            assertEquals(listOf("Read a chapter"), db.intentions().observeAll().first().map { it.text })
            assertEquals(20, db.observedApps().anyByPackage("a.one")!!.thresholdMinutes)
            assertEquals("accepted", db.invitations().byId(1)!!.response)
            assertEquals(1, db.arrivals().count())
            // The Demo table starts empty (no row = the empty Demo state) and works on its own.
            assertEquals(null, db.demoLimitState().load())
            db.demoLimitState().upsert(DemoLimitStateEntity(1, 6, "2026-11-21", 0, null, null, null))
            assertEquals(6, db.demoLimitState().load()!!.dailyCount)
            assertEquals(3, db.limitState().load()!!.dailyCount) // writing the Demo row leaves the normal row alone
            db.demoLimitState().clear()
            assertEquals(null, db.demoLimitState().load())
            assertEquals(LimitStateEntity(1, 3, "2026-11-20", 2, "2026-11-20", 777, 1), db.limitState().load())
        } finally {
            db.close()
        }
    }

    @Test
    fun migrating6To7KeepsEveryRowAndAddsAnEmptyArrivalTableThatSurvivesASpaceDeletion() = runBlocking {
        val hash = ByteArray(32) { 9 }.joinToString("") { "%02X".format(it) }
        createVersion(
            6,
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO observed_app (package_name, display_name, threshold_minutes, preferred_intention_id, observed) VALUES ('a.one', 'One', 20, 1, 0)",
            "INSERT INTO space (id, name, token_hash, intention_id) VALUES (1, 'Desk', X'$hash', 1)",
            "INSERT INTO invitation_record (id, session_key, decided_at_ms, local_day, package_name, session_duration_seconds, " +
                "session_started_at_ms, offered_intention_id, chosen_intention_id, response, demo, published_at_ms, responded_at_ms, notification_id) " +
                "VALUES (1, 'k', 1000, '2026-06-01', 'a.one', 900, 100, 1, 1, 'accepted', 0, 1100, 1200, 7)",
            "INSERT INTO limit_state (id, daily_count, daily_date_key, consecutive_rejections, rejections_date_key, paused_until_ms, last_offered_intention_id) " +
                "VALUES (1, 2, '2026-06-01', 1, '2026-06-01', 5, 1)",
        )
        val db = room()
        try {
            // Everything from version 6 is kept.
            assertEquals(listOf("Read a chapter"), db.intentions().observeAll().first().map { it.text })
            assertEquals(20, db.observedApps().anyByPackage("a.one")!!.thresholdMinutes)
            assertEquals(listOf("Desk"), db.spaces().observeAll().first().map { it.name })
            assertEquals("accepted", db.invitations().byId(1)!!.response)
            assertEquals(2, db.limitState().load()!!.dailyCount)
            // The new table starts empty and works.
            assertEquals(0, db.arrivals().count())
            val id = db.arrivals().insert(ArrivalEntity(spaceId = 1, arrivedAtMs = 5_000, invitationId = 1, demo = false))
            assertEquals(1L, db.arrivals().byId(id)!!.spaceId)
            // One Arrival per Invitation (unique link); independent Arrivals can be many.
            assertTrue(runCatching { db.arrivals().insert(ArrivalEntity(spaceId = 1, arrivedAtMs = 6_000, invitationId = 1, demo = false)) }.isFailure)
            db.arrivals().insert(ArrivalEntity(spaceId = 1, arrivedAtMs = 7_000, invitationId = null, demo = true))
            db.arrivals().insert(ArrivalEntity(spaceId = null, arrivedAtMs = 8_000, invitationId = null, demo = false))
            // A6: deleting the Space keeps the Arrivals and their time; the reference becomes null.
            db.spaces().delete(1)
            val rows = db.arrivals().observeAll().first().sortedBy { it.arrivedAtMs }
            assertEquals(listOf(5_000L, 7_000L, 8_000L), rows.map { it.arrivedAtMs })
            assertTrue(rows.all { it.spaceId == null })
            assertEquals(1L, rows[0].invitationId)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrating5To6KeepsEveryObservedAppRowAsObservedWithItsConfiguration() = runBlocking {
        createVersion(
            5,
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO observed_app (package_name, display_name, threshold_minutes, preferred_intention_id) VALUES ('a.one', 'One', 20, 1)",
            "INSERT INTO observed_app (package_name, display_name, threshold_minutes, preferred_intention_id) VALUES ('a.two', 'Two', 45, NULL)",
        )
        val db = room()
        try {
            val apps = db.observedApps().observeAll().first()
            assertEquals(listOf("a.one", "a.two"), apps.map { it.packageName })
            assertEquals(listOf(20, 45), apps.map { it.thresholdMinutes })
            assertEquals(listOf<Long?>(1L, null), apps.map { it.preferredIntentionId })
            assertTrue(apps.all { it.observed })
            // The new column works: deselecting keeps the row, selecting again restores it.
            db.observedApps().setObserved("a.one", false)
            assertEquals(listOf("a.two"), db.observedApps().observeAll().first().map { it.packageName })
            assertEquals(20, db.observedApps().anyByPackage("a.one")!!.thresholdMinutes)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrating4To5KeepsEveryPreviousRowAndAddsEmptyInvitationRecordAndLimitStateTables() = runBlocking {
        val hash = ByteArray(32) { 9 }.joinToString("") { "%02X".format(it) }
        createVersion(
            4,
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO intention (id, text, is_active) VALUES (2, 'Walk', 0)",
            "INSERT INTO observed_app (package_name, display_name, threshold_minutes, preferred_intention_id) VALUES ('a.one', 'One', 20, 1)",
            "INSERT INTO space (id, name, token_hash, intention_id) VALUES (1, 'Desk', X'$hash', 1)",
            "INSERT INTO monitor_checkpoint (id, cursor_ms, keys_at_cursor, tracker_state, heartbeat_ms) VALUES (1, 77, '', 'L\t', 88)",
        )
        val db = room()
        try {
            assertEquals(listOf("Read a chapter", "Walk"), db.intentions().observeAll().first().map { it.text })
            assertEquals(listOf("a.one"), db.observedApps().observeAll().first().map { it.packageName })
            assertEquals(listOf(20), db.observedApps().observeAll().first().map { it.thresholdMinutes })
            assertEquals(listOf<Long?>(1L), db.observedApps().observeAll().first().map { it.preferredIntentionId })
            assertEquals(listOf("Desk"), db.spaces().observeAll().first().map { it.name })
            assertEquals(77L, db.monitorCheckpoint().load()!!.cursorMs)
            assertEquals(88L, db.monitorCheckpoint().heartbeat())
            // The new tables exist, start empty and work.
            assertEquals(0, db.invitations().count())
            assertEquals(null, db.limitState().load())
            val id = db.invitations().insertIfAbsent(sampleRecord("key-1"))
            assertTrue(id > 0)
            assertEquals(-1L, db.invitations().insertIfAbsent(sampleRecord("key-1"))) // unique session_key
            assertEquals(100L, db.invitations().byId(id)!!.sessionStartedAtMs) // the nullable measurement column exists
            db.limitState().upsert(LimitStateEntity(dailyCount = 2, dailyDateKey = "2026-06-01", consecutiveRejections = 1, rejectionsDateKey = "2026-06-01", pausedUntilMs = 5, lastOfferedIntentionId = 2))
            assertEquals(2, db.limitState().load()!!.dailyCount)
            // Deleting an Intention keeps the record (no foreign key, 10.14): the id stays as a reference.
            db.intentions().delete(1)
            assertEquals(1L, db.invitations().byId(id)!!.offeredIntentionId)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrating1To5ThroughAllMigrationsKeepsTheIntentions() = runBlocking {
        createVersion1(
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO intention (id, text, is_active) VALUES (2, 'Walk', 0)",
        )
        val db = room()
        try {
            val all = db.intentions().observeAll().first()
            assertEquals(listOf(1L, 2L), all.map { it.id })
            assertEquals(listOf("Read a chapter", "Walk"), all.map { it.text })
            assertEquals(listOf(true, false), all.map { it.isActive })
            assertEquals(0, db.invitations().count())
            assertEquals(null, db.limitState().load())
            assertEquals(null, db.monitorCheckpoint().load())
        } finally {
            db.close()
        }
    }

    private fun sampleRecord(key: String) = InvitationRecordEntity(
        sessionKey = key, decidedAtMs = 1_000, localDay = "2026-06-01", packageName = "a.one", sessionDurationSeconds = 900,
        sessionStartedAtMs = 100, offeredIntentionId = 1, chosenIntentionId = null, response = null, demo = false, publishedAtMs = null,
        respondedAtMs = null, notificationId = null,
    )

    @Test
    fun migrating3To4KeepsIntentionsObservedAppsAndSpacesAndCreatesTheCheckpointTable() = runBlocking {
        val hash = ByteArray(32) { 9 }.joinToString("") { "%02X".format(it) }
        createVersion(
            3,
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO intention (id, text, is_active) VALUES (2, 'Walk', 0)",
            "INSERT INTO observed_app (package_name, display_name, threshold_minutes, preferred_intention_id) VALUES ('a.one', 'One', 20, 1)",
            "INSERT INTO space (id, name, token_hash, intention_id) VALUES (1, 'Desk', X'$hash', 1)",
        )
        val db = room()
        try {
            assertEquals(listOf("Read a chapter", "Walk"), db.intentions().observeAll().first().map { it.text })
            assertEquals(listOf("a.one"), db.observedApps().observeAll().first().map { it.packageName })
            assertEquals(listOf(20), db.observedApps().observeAll().first().map { it.thresholdMinutes })
            assertEquals(listOf("Desk"), db.spaces().observeAll().first().map { it.name })
            // The new table exists, starts empty (no row = first run) and works.
            assertEquals(null, db.monitorCheckpoint().load())
            db.monitorCheckpoint().upsert(MonitorCheckpointEntity(cursorMs = 5, keysAtCursor = "", trackerState = "L\t", heartbeatMs = null))
            db.monitorCheckpoint().upsert(MonitorCheckpointEntity(cursorMs = 6, keysAtCursor = "ab", trackerState = "L\t7", heartbeatMs = 8))
            assertEquals(6L, db.monitorCheckpoint().load()!!.cursorMs)
            assertEquals(8L, db.monitorCheckpoint().heartbeat())
        } finally {
            db.close()
        }
    }

    @Test
    fun migrating1To4ThroughAllMigrationsKeepsTheIntentions() = runBlocking {
        createVersion1(
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO intention (id, text, is_active) VALUES (2, 'Walk', 0)",
        )
        val db = room()
        try {
            val all = db.intentions().observeAll().first()
            assertEquals(listOf(1L, 2L), all.map { it.id })
            assertEquals(listOf("Read a chapter", "Walk"), all.map { it.text })
            assertEquals(listOf(true, false), all.map { it.isActive })
            assertTrue(db.observedApps().observeAll().first().isEmpty())
            assertTrue(db.spaces().observeAll().first().isEmpty())
            assertEquals(null, db.monitorCheckpoint().load())
        } finally {
            db.close()
        }
    }

    @Test
    fun migrating2To3KeepsIntentionsAndObservedAppsAndAddsAnEmptyValidSpaceTable() = runBlocking {
        createVersion(
            2,
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO intention (id, text, is_active) VALUES (2, 'Walk', 0)",
            "INSERT INTO observed_app (package_name, display_name, threshold_minutes, preferred_intention_id) VALUES ('a.one', 'One', 20, 1)",
            "INSERT INTO observed_app (package_name, display_name, threshold_minutes, preferred_intention_id) VALUES ('a.two', 'Two', 45, NULL)",
        )
        val db = room()
        try {
            val intentions = db.intentions().observeAll().first()
            assertEquals(listOf(1L, 2L), intentions.map { it.id })
            assertEquals(listOf("Read a chapter", "Walk"), intentions.map { it.text })
            assertEquals(listOf(true, false), intentions.map { it.isActive })
            val apps = db.observedApps().observeAll().first()
            assertEquals(listOf("a.one", "a.two"), apps.map { it.packageName })
            assertEquals(listOf(20, 45), apps.map { it.thresholdMinutes })
            assertEquals(listOf<Long?>(1L, null), apps.map { it.preferredIntentionId })
            assertTrue(db.spaces().observeAll().first().isEmpty())
            // The new table works: unique hash, unique Intention, and deleting the Intention clears the link but keeps the Space.
            val hash = ByteArray(32) { 7 }
            db.spaces().insert(SpaceEntity(name = "Desk", tokenHash = hash, intentionId = 1))
            assertEquals(1L, db.spaces().byHash(hash)!!.intentionId)
            assertTrue(runCatching { db.spaces().insert(SpaceEntity(name = "Dup", tokenHash = hash, intentionId = null)) }.isFailure)
            assertTrue(runCatching { db.spaces().insert(SpaceEntity(name = "Two", tokenHash = ByteArray(32) { 8 }, intentionId = 1)) }.isFailure)
            db.intentions().delete(1)
            assertEquals(null, db.spaces().byHash(hash)!!.intentionId)
            assertEquals(1, db.spaces().observeAll().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrating1To3ThroughBothMigrationsKeepsTheIntentions() = runBlocking {
        createVersion1(
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO intention (id, text, is_active) VALUES (2, 'Walk', 0)",
        )
        val db = room()
        try {
            val all = db.intentions().observeAll().first()
            assertEquals(listOf(1L, 2L), all.map { it.id })
            assertEquals(listOf("Read a chapter", "Walk"), all.map { it.text })
            assertEquals(listOf(true, false), all.map { it.isActive })
            assertTrue(db.observedApps().observeAll().first().isEmpty())
            assertTrue(db.spaces().observeAll().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun migrating1To2KeepsTheIntentionsAndAddsAnEmptyValidObservedAppTable() = runBlocking {
        createVersion1(
            "INSERT INTO intention (id, text, is_active) VALUES (1, 'Read a chapter', 1)",
            "INSERT INTO intention (id, text, is_active) VALUES (2, 'Walk', 0)",
        )
        val db = room()
        try {
            val all = db.intentions().observeAll().first()
            assertEquals(listOf(1L, 2L), all.map { it.id })
            assertEquals(listOf("Read a chapter", "Walk"), all.map { it.text })
            assertEquals(listOf(true, false), all.map { it.isActive })
            assertTrue(db.observedApps().observeAll().first().isEmpty())
            // The new table works with its foreign key: an app can point at an existing Intention, and deleting it clears the link.
            db.observedApps().insertIfAbsent(ObservedAppEntity("a.one", "One", 15, 1))
            assertEquals(1L, db.observedApps().byPackage("a.one")!!.preferredIntentionId)
            db.intentions().delete(1)
            assertEquals(null, db.observedApps().byPackage("a.one")!!.preferredIntentionId)
        } finally {
            db.close()
        }
    }

    @Test
    fun aVersion1DatabaseWithoutDataMigratesToo() = runBlocking {
        createVersion1()
        val db = room()
        try {
            assertTrue(db.intentions().observeAll().first().isEmpty())
            assertFalse(db.observedApps().observeAll().first().any())
        } finally {
            db.close()
        }
    }
}
