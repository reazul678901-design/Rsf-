package com.example.data.repository

import com.example.core.SecureCredentialStore
import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ArfinRepository(
    private val db: ArfinDatabase,
    val settingsStore: SettingsDataStore,
    val credentialStore: SecureCredentialStore
) {
    val conversations: Flow<List<ConversationEntity>> = db.conversationDao().observeConversations()
    val memories: Flow<List<MemoryFactEntity>> = db.memoryDao().observeMemories()
    val macros: Flow<List<MacroEntity>> = db.macroDao().observeMacros()
    val macroHistory: Flow<List<MacroHistoryEntity>> = db.macroDao().observeMacroHistory()
    val agentTasks: Flow<List<AgentTaskEntity>> = db.agentTaskDao().observeTasks()
    val generatedImages: Flow<List<GeneratedImageEntity>> = db.generatedImageDao().observeImages()
    val voiceProfiles: Flow<List<VoiceProfileEntity>> = db.voiceProfileDao().observeProfiles()
    val clonedVoices: Flow<List<ClonedVoiceEntity>> = db.clonedVoiceDao().observeClonedVoices()
    val smartDevices: Flow<List<SmartDeviceEntity>> = db.smartDeviceDao().observeDevices()
    val pcDevices: Flow<List<PcDeviceEntity>> = db.pcDeviceDao().observeDevices()
    val productivityItems: Flow<List<ReminderTaskEntity>> = db.productivityDao().observeItems()
    val errorLogs: Flow<List<ErrorLogEntity>> = db.errorLogDao().observeLogs()
    val journalEntries: Flow<List<JournalEntryEntity>> = db.journalDao().observeEntries()
    val savedPhotos: Flow<List<SavedPhotoEntity>> = db.savedPhotoDao().observePhotos()

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        db.conversationDao().observeMessages(conversationId)

    fun searchMemories(query: String): Flow<List<MemoryFactEntity>> =
        if (query.isBlank()) memories else db.memoryDao().searchMemories(query)

    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity> =
        db.conversationDao().getMessagesOnce(conversationId)

    suspend fun getTopMemories(limit: Int = 15): List<MemoryFactEntity> =
        db.memoryDao().getTopMemories(limit)

    suspend fun createConversation(title: String, model: String, personality: String): Long =
        db.conversationDao().insertConversation(
            ConversationEntity(title = title, modelUsed = model, personalityMode = personality)
        )

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        modelName: String = "",
        citations: String = "",
        imagePath: String = ""
    ): Long {
        val id = db.conversationDao().insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                modelName = modelName,
                citations = citations,
                imagePath = imagePath
            )
        )
        val convs = db.conversationDao().observeConversations().first()
        convs.find { it.id == conversationId }?.let { conv ->
            val updatedTitle = if (conv.title == "New Conversation" && role == "user") {
                content.take(36).ifBlank { conv.title }
            } else conv.title
            db.conversationDao().updateConversation(
                conv.copy(title = updatedTitle, updatedAt = System.currentTimeMillis())
            )
        }
        return id
    }

    suspend fun deleteConversation(id: Long) {
        db.conversationDao().deleteMessagesForConversation(id)
        db.conversationDao().deleteConversation(id)
    }

    suspend fun clearAllConversations() {
        db.conversationDao().clearAllMessages()
        db.conversationDao().clearAllConversations()
    }

    suspend fun saveMemory(fact: MemoryFactEntity): Long = db.memoryDao().insertMemory(fact)
    suspend fun updateMemory(fact: MemoryFactEntity) = db.memoryDao().updateMemory(fact.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteMemory(id: Long) = db.memoryDao().deleteMemory(id)
    suspend fun clearAllMemories() = db.memoryDao().clearAllMemories()

    suspend fun saveMacro(macro: MacroEntity): Long = db.macroDao().insertMacro(macro)
    suspend fun updateMacro(macro: MacroEntity) = db.macroDao().updateMacro(macro)
    suspend fun deleteMacro(id: Long) = db.macroDao().deleteMacro(id)
    suspend fun getAllMacrosOnce(): List<MacroEntity> = db.macroDao().getAllMacrosOnce()
    suspend fun recordMacroRun(macro: MacroEntity, status: String, summary: String) {
        db.macroDao().updateMacro(macro.copy(runCount = macro.runCount + 1, lastRunAt = System.currentTimeMillis()))
        db.macroDao().insertMacroHistory(MacroHistoryEntity(macroId = macro.id, macroName = macro.name, status = status, summary = summary))
    }

    suspend fun insertAgentTask(task: AgentTaskEntity): Long = db.agentTaskDao().insertTask(task)
    suspend fun updateAgentTask(task: AgentTaskEntity) = db.agentTaskDao().updateTask(task)
    suspend fun deleteAgentTask(id: Long) = db.agentTaskDao().deleteTask(id)

    suspend fun insertGeneratedImage(image: GeneratedImageEntity): Long = db.generatedImageDao().insertImage(image)
    suspend fun deleteGeneratedImage(id: Long) = db.generatedImageDao().deleteImage(id)

    suspend fun insertVoiceProfile(profile: VoiceProfileEntity): Long = db.voiceProfileDao().insertProfile(profile)
    suspend fun deleteVoiceProfile(id: Long) = db.voiceProfileDao().deleteProfile(id)
    suspend fun getAuthorizedVoiceProfiles(): List<VoiceProfileEntity> = db.voiceProfileDao().getAuthorizedProfiles()

    suspend fun getActiveClonedVoice(): ClonedVoiceEntity? = db.clonedVoiceDao().getActiveClonedVoice()
    suspend fun insertClonedVoice(voice: ClonedVoiceEntity): Long = db.clonedVoiceDao().insertClonedVoice(voice)
    suspend fun saveAndActivateClonedVoice(voice: ClonedVoiceEntity): Long {
        val id = db.clonedVoiceDao().insertClonedVoice(voice)
        db.clonedVoiceDao().setActiveClonedVoice(id)
        return id
    }
    suspend fun updateClonedVoice(voice: ClonedVoiceEntity) = db.clonedVoiceDao().updateClonedVoice(voice)
    suspend fun activateClonedVoice(id: Long) = db.clonedVoiceDao().setActiveClonedVoice(id)
    suspend fun deactivateAllClonedVoices() = db.clonedVoiceDao().clearActiveClonedVoice()
    suspend fun clearActiveClonedVoice() = db.clonedVoiceDao().clearActiveClonedVoice()
    suspend fun deleteClonedVoice(id: Long) = db.clonedVoiceDao().deleteClonedVoice(id)

    suspend fun saveSmartDevice(device: SmartDeviceEntity): Long = db.smartDeviceDao().insertDevice(device)
    suspend fun updateSmartDevice(device: SmartDeviceEntity) = db.smartDeviceDao().updateDevice(device)
    suspend fun deleteSmartDevice(device: SmartDeviceEntity) = db.smartDeviceDao().deleteDevice(device)

    suspend fun savePcDevice(device: PcDeviceEntity): Long = db.pcDeviceDao().insertDevice(device)
    suspend fun updatePcDevice(device: PcDeviceEntity) = db.pcDeviceDao().updateDevice(device)
    suspend fun deletePcDevice(id: Long) = db.pcDeviceDao().deleteDevice(id)

    suspend fun saveProductivityItem(item: ReminderTaskEntity): Long = db.productivityDao().insertItem(item)
    suspend fun updateProductivityItem(item: ReminderTaskEntity) = db.productivityDao().updateItem(item)
    suspend fun deleteProductivityItem(id: Long) = db.productivityDao().deleteItem(id)

    suspend fun logError(tag: String, message: String) {
        db.errorLogDao().insertLog(ErrorLogEntity(tag = tag, message = message))
    }

    suspend fun clearLogs() = db.errorLogDao().clearLogs()

    suspend fun saveJournalEntry(entry: JournalEntryEntity): Long = db.journalDao().insertEntry(entry)
    suspend fun updateJournalEntry(entry: JournalEntryEntity) = db.journalDao().updateEntry(entry)
    suspend fun deleteJournalEntry(id: Long) = db.journalDao().deleteEntry(id)

    suspend fun savePhoto(photo: SavedPhotoEntity): Long = db.savedPhotoDao().insertPhoto(photo)
    suspend fun updatePhoto(photo: SavedPhotoEntity) = db.savedPhotoDao().updatePhoto(photo)
    suspend fun deletePhoto(id: Long) = db.savedPhotoDao().deletePhoto(id)

    suspend fun seedDefaultsIfNeeded() {
        settingsStore.ensureLocalAnonymousProfile()
        if (db.macroDao().getAllMacrosOnce().isEmpty()) {
            db.macroDao().insertMacro(
                MacroEntity(
                    name = "Study Mode",
                    voiceTrigger = "ARFIN, start my study mode",
                    description = "Activates calm focus tone, opens Study Whiteboard, and starts a 25m Pomodoro focus timer.",
                    stepsDelimited = "Set personality to Calm\nSet 25-minute focus timer\nOpen Study Whiteboard",
                    scheduleLabel = "Voice Trigger"
                )
            )
            db.macroDao().insertMacro(
                MacroEntity(
                    name = "Morning Briefing",
                    voiceTrigger = "ARFIN, morning briefing",
                    description = "Fetches latest world & tech news, weather summary, and reads pending reminders aloud.",
                    stepsDelimited = "Fetch live weather & top headlines\nRead pending reminders\nSpeak briefing summary",
                    scheduleLabel = "Daily 08:00 AM"
                )
            )
        }
    }

    suspend fun exportAllDataJson(): String {
        val convs = db.conversationDao().observeConversations().first()
        val mems = db.memoryDao().observeMemories().first()
        val macrosList = db.macroDao().observeMacros().first()
        val tasks = db.productivityDao().observeItems().first()
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"assistant\": \"ARFIN AI\",\n")
        sb.append("  \"exportedAt\": ${System.currentTimeMillis()},\n")
        sb.append("  \"conversationsCount\": ${convs.size},\n")
        sb.append("  \"memories\": [\n")
        mems.forEachIndexed { idx, m ->
            sb.append("    {\"category\": \"${m.category.escapeJson()}\", \"title\": \"${m.title.escapeJson()}\", \"content\": \"${m.content.escapeJson()}\"}")
            if (idx < mems.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")
        sb.append("  \"macrosCount\": ${macrosList.size},\n")
        sb.append("  \"tasksCount\": ${tasks.size}\n")
        sb.append("}")
        return sb.toString()
    }
}

private fun String.escapeJson(): String =
    replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
