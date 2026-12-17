package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val modelUsed: String,
    val personalityMode: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String, // "user", "assistant"
    val content: String,
    val modelName: String = "",
    val citations: String = "",
    val imagePath: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_facts")
data class MemoryFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "Preference", "Fact", "Skill", "Context"
    val title: String,
    val content: String,
    val source: String = "Conversation",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "macros")
data class MacroEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val voiceTrigger: String,
    val description: String,
    val stepsDelimited: String, // newline-separated step actions
    val scheduleLabel: String = "Manual / Voice",
    val isEnabled: Boolean = true,
    val runCount: Int = 0,
    val lastRunAt: Long = 0L
)

@Entity(tableName = "macro_history")
data class MacroHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val macroId: Long,
    val macroName: String,
    val status: String, // "Completed", "Partial", "Cancelled"
    val summary: String,
    val executedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "agent_tasks")
data class AgentTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goal: String,
    val status: String, // "Planning", "Awaiting Approval", "Running", "Completed", "Failed", "Cancelled"
    val stepsDelimited: String,
    val currentStep: Int = 0,
    val progressPercent: Int = 0,
    val logOutput: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0L
)

@Entity(tableName = "generated_images")
data class GeneratedImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prompt: String,
    val style: String,
    val aspectRatio: String,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "voice_profiles")
data class VoiceProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val enrollmentPhrase: String,
    val pitchMeanHz: Float,
    val energyDb: Float,
    val isAuthorized: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cloned_voices")
data class ClonedVoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sampleFilePath: String,
    val remoteVoiceId: String = "",
    val engineType: String = "Local Acoustic Profile", // "ElevenLabs Neural Clone" or "Local Acoustic Profile"
    val estimatedPitchHz: Float = 155f,
    val pitchMultiplier: Float = 1.0f,
    val rateMultiplier: Float = 1.0f,
    val recommendedGeminiVoice: String = "Aoede",
    val durationSec: Float = 0f,
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "smart_devices")
data class SmartDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val deviceType: String, // "light", "fan", "plug"
    val room: String,
    val isOn: Boolean = false,
    val levelPercent: Int = 75,
    val webhookOnUrl: String = "",
    val webhookOffUrl: String = "",
    val isLocalWebhookConfigured: Boolean = false
)

@Entity(tableName = "pc_devices")
data class PcDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceName: String,
    val hostAddress: String,
    val port: Int = 8765,
    val pairingCode: String,
    val isConnected: Boolean = false,
    val lastTaskStatus: String = "Idle",
    val lastSeenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders_tasks")
data class ReminderTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: String, // "Alarm", "Timer", "Reminder", "Task"
    val triggerAtMillis: Long = 0L,
    val timeLabel: String = "",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "error_logs")
data class ErrorLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tag: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mood: String, // "Happy", "Calm", "Focused", "Grateful", "Tired", "Stressed"
    val title: String,
    val content: String,
    val aiReflection: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_photos")
data class SavedPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val filePath: String,
    val label: String,
    val aiAnalysis: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
