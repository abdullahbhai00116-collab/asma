package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "asma"
    val text: String,
    val emotionId: String = "calm",
    val moodId: String = "gf_mode",
    val sourceLabel: String = "Local",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyLabel: String,
    val valueText: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val triggerTimeMillis: Long,
    val completed: Boolean = false
)

@Entity(tableName = "triggers")
data class TriggerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phrase: String,
    val actionType: String, // "OPEN_APP", "TORCH_ON", "TORCH_OFF", "LOCK", "SPEAK", "GUARD_MODE", "TIME_ROUTINE"
    val actionPayload: String,
    val enabled: Boolean = true
)

@Entity(tableName = "mission_items")
data class MissionItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String, // "MISSION" or "TARGET"
    val title: String,
    val detail: String = "",
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sketches")
data class SketchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "meeting_notes")
data class MeetingNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "MEETING" or "CALL"
    val title: String,
    val transcript: String,
    val summary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val appName: String,
    val sender: String,
    val content: String,
    val smartReply: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
