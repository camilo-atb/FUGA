package com.fuga.app.data.db

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.fuga.domain.intentions.Intention
import app.fuga.domain.observedapps.ObservedApp
import kotlinx.coroutines.flow.Flow

/**
 * Intention row (design "Room entities"). `autoGenerate = true` makes Room declare `INTEGER PRIMARY KEY
 * AUTOINCREMENT`, so ids are never reused after a delete. [text] is already trimmed and 1..80 code points (D19).
 * No date, subtasks, checkbox or reminder columns (5.11).
 */
@Entity(tableName = "intention")
data class IntentionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
) {
    fun toDomain() = Intention(id, text, isActive)

    // Intention text is never logged (5.8).
    override fun toString(): String = "IntentionEntity(id=$id, active=$isActive)"
}

@Dao
interface IntentionDao {
    /** Creation order. */
    @Query("SELECT * FROM intention ORDER BY id")
    fun observeAll(): Flow<List<IntentionEntity>>

    @Query("SELECT COUNT(*) FROM intention WHERE is_active = 1")
    fun observeActiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM intention WHERE is_active = 1")
    suspend fun activeCount(): Int

    @Query("SELECT * FROM intention WHERE id = :id")
    suspend fun byId(id: Long): IntentionEntity?

    @Insert
    suspend fun insert(entity: IntentionEntity): Long

    @Query("UPDATE intention SET is_active = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean): Int

    @Query("DELETE FROM intention WHERE id = :id")
    suspend fun delete(id: Long): Int
}
/**
 * Observed_App row (design "Room entities", R1). The package name is the key, so an app cannot be selected twice.
 * [displayName] is only a label cache. `preferred_intention_id` references an Intention with ON DELETE SET NULL and
 * is indexed (1.10); the Intention repository also clears it on archive. No icon, no usage data is stored.
 */
@Entity(
    tableName = "observed_app",
    foreignKeys = [
        ForeignKey(
            entity = IntentionEntity::class,
            parentColumns = ["id"],
            childColumns = ["preferred_intention_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("preferred_intention_id")],
)
data class ObservedAppEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "threshold_minutes") val thresholdMinutes: Int,
    @ColumnInfo(name = "preferred_intention_id") val preferredIntentionId: Long?,
) {
    fun toDomain() = ObservedApp(packageName, displayName, thresholdMinutes, preferredIntentionId)

    // Package names and labels are never logged.
    override fun toString(): String = "ObservedAppEntity(threshold=$thresholdMinutes)"
}

@Dao
interface ObservedAppDao {
    @Query("SELECT * FROM observed_app ORDER BY package_name")
    fun observeAll(): Flow<List<ObservedAppEntity>>

    @Query("SELECT COUNT(*) FROM observed_app")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM observed_app WHERE package_name = :packageName")
    suspend fun byPackage(packageName: String): ObservedAppEntity?

    /** Returns the new row id, or -1 if the app was already selected (nothing changes then). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: ObservedAppEntity): Long

    @Query("DELETE FROM observed_app WHERE package_name = :packageName")
    suspend fun delete(packageName: String): Int

    @Query("UPDATE observed_app SET threshold_minutes = :minutes WHERE package_name = :packageName")
    suspend fun setThreshold(packageName: String, minutes: Int): Int

    @Query("UPDATE observed_app SET preferred_intention_id = :intentionId WHERE package_name = :packageName")
    suspend fun setPreferred(packageName: String, intentionId: Long?): Int

    /** Used by the Intention cleaner (1.10): the Threshold stays. */
    @Query("UPDATE observed_app SET preferred_intention_id = NULL WHERE preferred_intention_id = :intentionId")
    suspend fun clearPreferredFor(intentionId: Long): Int
}

/**
 * The app database (task 2.4 / 3.2). Version 2 adds the Observed_App table (Increment E); Spaces (Increment F)
 * arrive with their own Migration (task 3.3). The schema is exported to `app/schemas`.
 * There is no destructive fallback: a missing Migration fails loudly instead of erasing data (13.8).
 */
@Database(entities = [IntentionEntity::class, ObservedAppEntity::class], version = 2, exportSchema = true)
abstract class FugaDatabase : RoomDatabase() {
    abstract fun intentions(): IntentionDao
    abstract fun observedApps(): ObservedAppDao

    companion object {
        const val NAME = "fuga.db"

        /** Version 1 (Intentions) to 2 (Observed_Apps). Existing Intentions are untouched. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `observed_app` (`package_name` TEXT NOT NULL, " +
                        "`display_name` TEXT NOT NULL, `threshold_minutes` INTEGER NOT NULL, " +
                        "`preferred_intention_id` INTEGER, PRIMARY KEY(`package_name`), " +
                        "FOREIGN KEY(`preferred_intention_id`) REFERENCES `intention`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_observed_app_preferred_intention_id` " +
                        "ON `observed_app` (`preferred_intention_id`)",
                )
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        fun build(context: Context, name: String = NAME): FugaDatabase =
            Room.databaseBuilder(context.applicationContext, FugaDatabase::class.java, name)
                .addMigrations(*ALL_MIGRATIONS)
                .build()
    }
}

