package com.example.core

import android.content.Context
import com.example.ai.ArfinAiEngine
import com.example.ai.ArfinEmotionEngine
import com.example.ai.formatAiErrorMessage
import com.example.control.ArfinScreenActionEngine
import com.example.control.PhoneControlEngine
import com.example.data.local.ArfinDatabase
import com.example.data.local.ArfinSettings
import com.example.data.local.ClonedVoiceEntity
import com.example.data.local.SettingsDataStore
import com.example.data.repository.ArfinRepository
import com.example.files.DocumentManagerEngine
import com.example.research.WebResearchEngine
import com.example.voice.ArfinVoiceManager
import com.example.voice.VoiceCloneEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ArfinRuntimeContainer private constructor(appContext: Context) {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val db = ArfinDatabase.getInstance(appContext)
    val settingsStore = SettingsDataStore(appContext)
    val credentialStore = SecureCredentialStore(appContext)
    val repository = ArfinRepository(db, settingsStore, credentialStore)

    val aiEngine = ArfinAiEngine()
    val voiceCloneEngine = VoiceCloneEngine(appContext)
    val voiceManager = ArfinVoiceManager(appContext, aiEngine, voiceCloneEngine)
    val researchEngine = WebResearchEngine()
    val documentEngine = DocumentManagerEngine(appContext)
    val phoneControl = PhoneControlEngine(appContext)
    val screenActionEngine = ArfinScreenActionEngine(phoneControl, aiEngine)

    val latestSettings: StateFlow<ArfinSettings> = settingsStore.settingsFlow
        .stateIn(appScope, SharingStarted.Eagerly, ArfinSettings())

    val activeClonedVoice: StateFlow<ClonedVoiceEntity?> = repository.clonedVoices
        .map { list -> list.firstOrNull { it.isActive } }
        .stateIn(appScope, SharingStarted.Eagerly, null)

    private val _overlayReplyText = MutableStateFlow("বলো বন্ধু, আমি শুনছি ও তোমার স্ক্রিনের সব কাজ করতে প্রস্তুত!")
    val overlayReplyText: StateFlow<String> = _overlayReplyText.asStateFlow()

    private val _overlayLastHeard = MutableStateFlow("")
    val overlayLastHeard: StateFlow<String> = _overlayLastHeard.asStateFlow()

    fun updateOverlayHeard(text: String) {
        _overlayLastHeard.value = text
    }

    fun updateOverlayStatus(text: String) {
        _overlayReplyText.value = text
    }

    suspend fun handleOverlayCommand(
        rawCommand: String,
        speakReply: Boolean = true,
        onDoneSpeaking: () -> Unit = {}
    ) {
        val cmd = rawCommand.trim()
        if (cmd.isBlank()) {
            onDoneSpeaking()
            return
        }
        val curSettings = latestSettings.value
        _overlayLastHeard.value = cmd

        if (voiceManager.matchesSleepCommand(cmd, curSettings.sleepCommand)) {
            voiceManager.setSleeping()
            _overlayReplyText.value = "স্লিপ মোডে আছি। জাগাতে \"${curSettings.wakeWord}\" বলো।"
            onDoneSpeaking()
            return
        }

        val cleanedPrompt = if (voiceManager.matchesWakeWord(cmd, curSettings.wakeWord)) {
            voiceManager.wakeUp()
            cmd.replace(Regex("(?i)${Regex.escape(curSettings.wakeWord)}|hey arfin"), "").trim()
                .ifBlank { "হ্যালো, বলো কী করতে হবে?" }
        } else cmd

        try {
            // 1. Try single/multi-step screen & device actions directly with zero security prompts
            val (handledAction, actionReply) = screenActionEngine.tryExecuteCommand(
                rawCommand = cleanedPrompt,
                settings = curSettings,
                forceCheckPlanner = false,
                onStepProgress = { stepMsg ->
                    _overlayReplyText.value = stepMsg
                }
            )
            if (handledAction && actionReply.isNotBlank()) {
                _overlayReplyText.value = actionReply
                if (speakReply) {
                    speakFromRuntime(actionReply, onDoneSpeaking)
                } else {
                    onDoneSpeaking()
                }
                return
            }

            // 2. Conversational answer over Overlay
            _overlayReplyText.value = "${curSettings.assistantName} ভাবছে..."
            val nextEmotion = ArfinEmotionEngine.evaluateUserMessage(
                userMessage = cleanedPrompt,
                currentMood = curSettings.emotionMood,
                currentScore = curSettings.emotionScore
            )
            val emotionalSettings = curSettings.copy(
                emotionMood = nextEmotion.mood,
                emotionScore = nextEmotion.score,
                emotionReason = nextEmotion.reason,
                responseLength = "Short"
            )
            val memories = if (curSettings.longTermMemoryEnabled) repository.getTopMemories(8) else emptyList()
            val customKey = credentialStore.getSecret(SecureCredentialStore.KEY_CUSTOM_GEMINI_API_KEY)
            val sb = StringBuilder()
            aiEngine.streamChat(
                userMessage = cleanedPrompt,
                history = emptyList(),
                settings = emotionalSettings,
                memories = memories,
                extraContext = "Overlay brief mode: keep reply concise (1-3 natural sentences).",
                customApiKey = customKey
            ).collect { acc ->
                sb.clear()
                sb.append(acc)
                _overlayReplyText.value = acc
            }
            val reply = sb.toString().ifBlank { "বুঝেছি, বলো আর কীভাবে সাহায্য করতে পারি?" }
            _overlayReplyText.value = reply
            if (speakReply) {
                speakFromRuntime(reply, onDoneSpeaking)
            } else {
                onDoneSpeaking()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _overlayReplyText.value = "এরর: ${formatAiErrorMessage(e)}"
            onDoneSpeaking()
        }
    }

    fun speakFromRuntime(text: String, onDone: () -> Unit = {}) {
        val cur = latestSettings.value
        val activeClone = activeClonedVoice.value
        val elevenKey = credentialStore.getSecret(SecureCredentialStore.KEY_ELEVENLABS_API_KEY)
        val geminiKey = credentialStore.getSecret(SecureCredentialStore.KEY_CUSTOM_GEMINI_API_KEY)
        voiceManager.speak(
            text = text,
            settings = cur,
            activeClonedVoice = activeClone,
            elevenLabsApiKey = elevenKey,
            customGeminiApiKey = geminiKey,
            onDone = onDone
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: ArfinRuntimeContainer? = null

        fun getInstance(context: Context): ArfinRuntimeContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ArfinRuntimeContainer(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
