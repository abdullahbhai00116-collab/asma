package com.example.data.local

import com.example.data.model.AsmaSettings
import kotlinx.coroutines.flow.Flow

class AsmaRepository(
    private val db: AsmaDatabase,
    private val prefs: AsmaPreferencesRepository
) {
    val settings: Flow<AsmaSettings> = prefs.settingsFlow
    val messages: Flow<List<ChatMessageEntity>> = db.chatDao().observeMessages()
    val memories: Flow<List<MemoryEntity>> = db.memoryDao().observeMemories()
    val reminders: Flow<List<ReminderEntity>> = db.reminderDao().observeReminders()
    val triggers: Flow<List<TriggerEntity>> = db.triggerDao().observeTriggers()
    val sketches: Flow<List<SketchEntity>> = db.sketchDao().observeSketches()
    val meetingNotes: Flow<List<MeetingNoteEntity>> = db.meetingNoteDao().observeNotes()
    val notificationLogs: Flow<List<NotificationLogEntity>> = db.notificationLogDao().observeLogs()

    fun observeMissions(mode: String): Flow<List<MissionItemEntity>> =
        db.missionDao().observeByMode(mode)

    suspend fun updateSettings(transform: (AsmaSettings) -> AsmaSettings) = prefs.update(transform)

    suspend fun addMessage(role: String, text: String, emotionId: String, moodId: String, sourceLabel: String) {
        db.chatDao().insert(
            ChatMessageEntity(
                role = role,
                text = text,
                emotionId = emotionId,
                moodId = moodId,
                sourceLabel = sourceLabel
            )
        )
    }

    suspend fun getRecentMessages(limit: Int = 12): List<ChatMessageEntity> =
        db.chatDao().getRecentMessages(limit).reversed()

    suspend fun clearChat() = db.chatDao().clearAll()

    suspend fun saveMemory(keyLabel: String, valueText: String) {
        db.memoryDao().insert(MemoryEntity(keyLabel = keyLabel, valueText = valueText))
    }

    suspend fun getAllMemories(): List<MemoryEntity> = db.memoryDao().getAll()

    suspend fun deleteMemory(memory: MemoryEntity) = db.memoryDao().delete(memory)

    suspend fun addReminder(title: String, triggerTimeMillis: Long): Long =
        db.reminderDao().insert(ReminderEntity(title = title, triggerTimeMillis = triggerTimeMillis))

    suspend fun updateReminder(reminder: ReminderEntity) = db.reminderDao().update(reminder)

    suspend fun deleteReminder(reminder: ReminderEntity) = db.reminderDao().delete(reminder)

    suspend fun addTrigger(phrase: String, actionType: String, payload: String) {
        db.triggerDao().insert(TriggerEntity(phrase = phrase.trim(), actionType = actionType, actionPayload = payload.trim()))
    }

    suspend fun getEnabledTriggers(): List<TriggerEntity> = db.triggerDao().getEnabled()

    suspend fun updateTrigger(trigger: TriggerEntity) = db.triggerDao().update(trigger)

    suspend fun deleteTrigger(trigger: TriggerEntity) = db.triggerDao().delete(trigger)

    suspend fun addMissionItem(mode: String, title: String, detail: String = "") {
        db.missionDao().insert(MissionItemEntity(mode = mode, title = title, detail = detail))
    }

    suspend fun toggleMissionItem(item: MissionItemEntity) {
        db.missionDao().update(item.copy(completed = !item.completed))
    }

    suspend fun deleteMissionItem(item: MissionItemEntity) = db.missionDao().delete(item)

    suspend fun addSketch(title: String, filePath: String) {
        db.sketchDao().insert(SketchEntity(title = title, filePath = filePath))
    }

    suspend fun deleteSketch(sketch: SketchEntity) = db.sketchDao().delete(sketch)

    suspend fun addMeetingNote(category: String, title: String, transcript: String, summary: String) {
        db.meetingNoteDao().insert(
            MeetingNoteEntity(category = category, title = title, transcript = transcript, summary = summary)
        )
    }

    suspend fun deleteMeetingNote(note: MeetingNoteEntity) = db.meetingNoteDao().delete(note)

    suspend fun addNotificationLog(appName: String, sender: String, content: String, smartReply: String) {
        db.notificationLogDao().insert(
            NotificationLogEntity(appName = appName, sender = sender, content = content, smartReply = smartReply)
        )
    }

    suspend fun clearNotificationLogs() = db.notificationLogDao().clearAll()
}
