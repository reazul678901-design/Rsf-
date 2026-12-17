package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(item: ConversationEntity): Long

    @Update
    suspend fun updateConversation(item: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: Long)

    @Query("DELETE FROM conversations")
    suspend fun clearAllConversations()

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: MessageEntity): Long

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: Long)

    @Query("DELETE FROM messages")
    suspend fun clearAllMessages()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_facts ORDER BY isPinned DESC, updatedAt DESC")
    fun observeMemories(): Flow<List<MemoryFactEntity>>

    @Query("SELECT * FROM memory_facts WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY updatedAt DESC")
    fun searchMemories(query: String): Flow<List<MemoryFactEntity>>

    @Query("SELECT * FROM memory_facts ORDER BY isPinned DESC, updatedAt DESC LIMIT :limit")
    suspend fun getTopMemories(limit: Int = 15): List<MemoryFactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(fact: MemoryFactEntity): Long

    @Update
    suspend fun updateMemory(fact: MemoryFactEntity)

    @Query("DELETE FROM memory_facts WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Query("DELETE FROM memory_facts")
    suspend fun clearAllMemories()
}

@Dao
interface MacroDao {
    @Query("SELECT * FROM macros ORDER BY runCount DESC, id ASC")
    fun observeMacros(): Flow<List<MacroEntity>>

    @Query("SELECT * FROM macros")
    suspend fun getAllMacrosOnce(): List<MacroEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMacro(macro: MacroEntity): Long

    @Update
    suspend fun updateMacro(macro: MacroEntity)

    @Query("DELETE FROM macros WHERE id = :id")
    suspend fun deleteMacro(id: Long)

    @Query("SELECT * FROM macro_history ORDER BY executedAt DESC LIMIT 50")
    fun observeMacroHistory(): Flow<List<MacroHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMacroHistory(entry: MacroHistoryEntity)
}

@Dao
interface AgentTaskDao {
    @Query("SELECT * FROM agent_tasks ORDER BY createdAt DESC")
    fun observeTasks(): Flow<List<AgentTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: AgentTaskEntity): Long

    @Update
    suspend fun updateTask(task: AgentTaskEntity)

    @Query("DELETE FROM agent_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)
}

@Dao
interface GeneratedImageDao {
    @Query("SELECT * FROM generated_images ORDER BY createdAt DESC")
    fun observeImages(): Flow<List<GeneratedImageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImage(item: GeneratedImageEntity): Long

    @Query("DELETE FROM generated_images WHERE id = :id")
    suspend fun deleteImage(id: Long)
}

@Dao
interface VoiceProfileDao {
    @Query("SELECT * FROM voice_profiles ORDER BY createdAt DESC")
    fun observeProfiles(): Flow<List<VoiceProfileEntity>>

    @Query("SELECT * FROM voice_profiles WHERE isAuthorized = 1")
    suspend fun getAuthorizedProfiles(): List<VoiceProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: VoiceProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: VoiceProfileEntity)

    @Query("DELETE FROM voice_profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)
}

@Dao
interface ClonedVoiceDao {
    @Query("SELECT * FROM cloned_voices ORDER BY isActive DESC, createdAt DESC")
    fun observeClonedVoices(): Flow<List<ClonedVoiceEntity>>

    @Query("SELECT * FROM cloned_voices WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveClonedVoice(): ClonedVoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClonedVoice(voice: ClonedVoiceEntity): Long

    @Update
    suspend fun updateClonedVoice(voice: ClonedVoiceEntity)

    @Query("UPDATE cloned_voices SET isActive = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setActiveClonedVoice(id: Long)

    @Query("UPDATE cloned_voices SET isActive = 0")
    suspend fun clearActiveClonedVoice()

    @Query("DELETE FROM cloned_voices WHERE id = :id")
    suspend fun deleteClonedVoice(id: Long)
}

@Dao
interface SmartDeviceDao {
    @Query("SELECT * FROM smart_devices ORDER BY id ASC")
    fun observeDevices(): Flow<List<SmartDeviceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: SmartDeviceEntity): Long

    @Update
    suspend fun updateDevice(device: SmartDeviceEntity)

    @Delete
    suspend fun deleteDevice(device: SmartDeviceEntity)
}

@Dao
interface PcDeviceDao {
    @Query("SELECT * FROM pc_devices ORDER BY lastSeenAt DESC")
    fun observeDevices(): Flow<List<PcDeviceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: PcDeviceEntity): Long

    @Update
    suspend fun updateDevice(device: PcDeviceEntity)

    @Query("DELETE FROM pc_devices WHERE id = :id")
    suspend fun deleteDevice(id: Long)
}

@Dao
interface ProductivityDao {
    @Query("SELECT * FROM reminders_tasks ORDER BY isCompleted ASC, createdAt DESC")
    fun observeItems(): Flow<List<ReminderTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ReminderTaskEntity): Long

    @Update
    suspend fun updateItem(item: ReminderTaskEntity)

    @Query("DELETE FROM reminders_tasks WHERE id = :id")
    suspend fun deleteItem(id: Long)
}

@Dao
interface ErrorLogDao {
    @Query("SELECT * FROM error_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeLogs(): Flow<List<ErrorLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ErrorLogEntity)

    @Query("DELETE FROM error_logs")
    suspend fun clearLogs()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY createdAt DESC")
    fun observeEntries(): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: JournalEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteEntry(id: Long)
}

@Dao
interface SavedPhotoDao {
    @Query("SELECT * FROM saved_photos ORDER BY createdAt DESC")
    fun observePhotos(): Flow<List<SavedPhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: SavedPhotoEntity): Long

    @Update
    suspend fun updatePhoto(photo: SavedPhotoEntity)

    @Query("DELETE FROM saved_photos WHERE id = :id")
    suspend fun deletePhoto(id: Long)
}
