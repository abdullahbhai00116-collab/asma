package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int = 12): List<ChatMessageEntity>

    @Insert
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(memory: MemoryEntity)

    @Delete
    suspend fun delete(memory: MemoryEntity)

    @Query("DELETE FROM memories")
    suspend fun clearAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY triggerTimeMillis ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert
    suspend fun insert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Delete
    suspend fun delete(reminder: ReminderEntity)
}

@Dao
interface TriggerDao {
    @Query("SELECT * FROM triggers ORDER BY id ASC")
    fun observeTriggers(): Flow<List<TriggerEntity>>

    @Query("SELECT * FROM triggers WHERE enabled = 1")
    suspend fun getEnabled(): List<TriggerEntity>

    @Insert
    suspend fun insert(trigger: TriggerEntity)

    @Update
    suspend fun update(trigger: TriggerEntity)

    @Delete
    suspend fun delete(trigger: TriggerEntity)
}

@Dao
interface MissionDao {
    @Query("SELECT * FROM mission_items WHERE mode = :mode ORDER BY createdAt DESC")
    fun observeByMode(mode: String): Flow<List<MissionItemEntity>>

    @Insert
    suspend fun insert(item: MissionItemEntity)

    @Update
    suspend fun update(item: MissionItemEntity)

    @Delete
    suspend fun delete(item: MissionItemEntity)
}

@Dao
interface SketchDao {
    @Query("SELECT * FROM sketches ORDER BY createdAt DESC")
    fun observeSketches(): Flow<List<SketchEntity>>

    @Insert
    suspend fun insert(sketch: SketchEntity)

    @Delete
    suspend fun delete(sketch: SketchEntity)
}

@Dao
interface MeetingNoteDao {
    @Query("SELECT * FROM meeting_notes ORDER BY createdAt DESC")
    fun observeNotes(): Flow<List<MeetingNoteEntity>>

    @Insert
    suspend fun insert(note: MeetingNoteEntity)

    @Delete
    suspend fun delete(note: MeetingNoteEntity)
}

@Dao
interface NotificationLogDao {
    @Query("SELECT * FROM notification_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeLogs(): Flow<List<NotificationLogEntity>>

    @Insert
    suspend fun insert(log: NotificationLogEntity)

    @Query("DELETE FROM notification_logs")
    suspend fun clearAll()
}

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryEntity::class,
        ReminderEntity::class,
        TriggerEntity::class,
        MissionItemEntity::class,
        SketchEntity::class,
        MeetingNoteEntity::class,
        NotificationLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AsmaDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun memoryDao(): MemoryDao
    abstract fun reminderDao(): ReminderDao
    abstract fun triggerDao(): TriggerDao
    abstract fun missionDao(): MissionDao
    abstract fun sketchDao(): SketchDao
    abstract fun meetingNoteDao(): MeetingNoteDao
    abstract fun notificationLogDao(): NotificationLogDao

    companion object {
        @Volatile
        private var INSTANCE: AsmaDatabase? = null

        fun getInstance(context: Context): AsmaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AsmaDatabase::class.java,
                    "asma_ai_local.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
    }
}
