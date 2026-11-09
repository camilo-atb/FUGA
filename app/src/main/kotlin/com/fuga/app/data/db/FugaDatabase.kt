package com.fuga.app.data.db

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import app.fuga.domain.intentions.Intention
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
 * The app database (task 2.4 / 3.2). Version 1 holds only the Intention table: Observed_Apps (Increment E) and
 * Spaces (Increment F) arrive with their own Migration (task 3.3). The schema is exported to `app/schemas`.
 * There is no destructive fallback: a missing Migration fails loudly instead of erasing data (13.8).
 */
@Database(entities = [IntentionEntity::class], version = 1, exportSchema = true)
abstract class FugaDatabase : RoomDatabase() {
    abstract fun intentions(): IntentionDao

    companion object {
        const val NAME = "fuga.db"

        fun build(context: Context, name: String = NAME): FugaDatabase =
            Room.databaseBuilder(context.applicationContext, FugaDatabase::class.java, name).build()
    }
}
