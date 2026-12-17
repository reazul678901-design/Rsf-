package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.UUID

private val Context.arfinDataStore: DataStore<Preferences> by preferencesDataStore(name = "arfin_settings")

enum class AutoSaveState {
    IDLE,
    SAVING,
    SAVED,
    FAILED
}

data class ArfinSettings(
    // A. General
    val localProfileId: String = "",
    val appLanguage: String = "Bengali",
    val defaultResponseLanguage: String = "Bengali",
    val themeMode: String = "Light", // Light (Ice HUD), Dark, System
    val assistantName: String = "ARFIN",
    val userGender: String = "Male", // Male, Female
    val startupBehavior: String = "Home Orb", // Home Orb, Voice Mode, Chat
    val onboardingCompleted: Boolean = false,

    // B. Voice Settings & Voice Add
    val voiceEngine: String = "ARFIN Real Voice", // ARFIN Real Voice, Added Voice, Device Voice
    val selectedVoiceName: String = "ARFIN Core (Balanced)",
    val geminiVoiceName: String = "Aoede",
    val clonedVoiceEnabled: Boolean = false,
    val activeClonedVoiceId: Long = 0L,
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val voiceVolume: Float = 0.9f,
    val voiceLanguage: String = "bn-BD", // bn-BD, en-US, hi-IN
    val continuousConversation: Boolean = true,
    val interruptibleSpeech: Boolean = true,
    val autoListening: Boolean = true,
    val autoSpeakReplies: Boolean = true,
    val overlayOnExitEnabled: Boolean = true,

    // C. Voice Guardian & Security (Disabled by default for seamless hands-free control)
    val voiceRecognitionEnabled: Boolean = false,
    val sensitiveActionConfirmation: Boolean = false,
    val voiceGuardianMode: String = "Instant",
    val appLockEnabled: Boolean = false,
    val touchGuardEnabled: Boolean = false,
    val sosContactNumber: String = "",
    val sosMessage: String = "Emergency! Please check on me immediately.",

    // D. Wake Word Settings
    val wakeWord: String = "Hey ARFIN",
    val sleepCommand: String = "Goodnight ARFIN",
    val wakeSensitivity: Float = 0.65f,
    val backgroundListening: Boolean = false,
    val startAfterReboot: Boolean = false,

    // E. Character & Personality
    val personalityMode: String = "Friendly", // Friendly, Professional, Technical, Energetic, Calm
    val emotionMood: String = "Happy", // Happy, Loving, Calm, Annoyed, Hurt, Angry
    val emotionScore: Int = 65, // -100..+100
    val emotionReason: String = "Ready to talk with feeling",
    val avatarStyle: String = "Hologram Core", // Hologram Core, Cyber Prism, Aurora Ring, Minimal Pulse
    val animatedCharacter: Boolean = true,
    val responseStyle: String = "Balanced", // Concise, Balanced, Detailed

    // F. AI Model Settings
    val aiProvider: String = "ARFIN Cloud Engine",
    val selectedModel: String = "gemini-4-hydrogen", // Internal engine IDs mapped cleanly in UI
    val responseLength: String = "Medium", // Short, Medium, Long
    val temperature: Float = 0.7f,
    val streamingEnabled: Boolean = true,
    val webSearchInChat: Boolean = true,

    // G. Agent Settings
    val agentModeEnabled: Boolean = true,
    val agentBackgroundTasks: Boolean = true,
    val agentRequireApproval: Boolean = false,

    // H. Memory Settings
    val longTermMemoryEnabled: Boolean = true,
    val conversationMemoryEnabled: Boolean = true,
    val autoExtractFacts: Boolean = true,

    // L. Appearance Settings
    val accentTheme: String = "Cyan", // Cyan, Indigo, Emerald, Amber
    val chatBubbleStyle: String = "Glassmorphic", // Glassmorphic, Compact, Editorial
    val orbAnimationsEnabled: Boolean = true,

    // M. Privacy Settings
    val localStorageOnly: Boolean = true,
    val cameraPrivacyIndicator: Boolean = true,
    val micPrivacyIndicator: Boolean = true,

    // N. Advanced Settings
    val debugMode: Boolean = false,
    val pcBridgeUrl: String = "http://192.168.1.100:8765"
)

class SettingsDataStore(private val context: Context) {

    private val _autoSaveState = MutableStateFlow(AutoSaveState.IDLE)
    val autoSaveState: StateFlow<AutoSaveState> = _autoSaveState.asStateFlow()

    val settingsFlow: Flow<ArfinSettings> = context.arfinDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            val profileId = prefs[KEY_LOCAL_PROFILE_ID] ?: ""
            ArfinSettings(
                localProfileId = profileId,
                appLanguage = prefs[KEY_APP_LANGUAGE] ?: "Bengali",
                defaultResponseLanguage = prefs[KEY_RESPONSE_LANGUAGE] ?: "Bengali",
                themeMode = prefs[KEY_THEME_MODE] ?: "Light",
                assistantName = prefs[KEY_ASSISTANT_NAME] ?: "ARFIN",
                startupBehavior = prefs[KEY_STARTUP_BEHAVIOR] ?: "Home Orb",
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                voiceEngine = normalizeVoiceEngine(prefs[KEY_VOICE_ENGINE] ?: "ARFIN Real Voice"),
                selectedVoiceName = prefs[KEY_VOICE_NAME] ?: "ARFIN Core (Balanced)",
                geminiVoiceName = prefs[KEY_GEMINI_VOICE_NAME] ?: "Aoede",
                clonedVoiceEnabled = prefs[KEY_CLONED_VOICE_ENABLED] ?: false,
                activeClonedVoiceId = prefs[KEY_ACTIVE_CLONED_VOICE_ID] ?: 0L,
                voiceSpeed = prefs[KEY_VOICE_SPEED] ?: 1.0f,
                voicePitch = prefs[KEY_VOICE_PITCH] ?: 1.0f,
                voiceVolume = prefs[KEY_VOICE_VOLUME] ?: 0.9f,
                voiceLanguage = prefs[KEY_VOICE_LANG] ?: "bn-BD",
                continuousConversation = prefs[KEY_CONTINUOUS_CONV] ?: true,
                interruptibleSpeech = prefs[KEY_INTERRUPTIBLE] ?: true,
                autoListening = prefs[KEY_AUTO_LISTEN] ?: true,
                autoSpeakReplies = prefs[KEY_AUTO_SPEAK_REPLIES] ?: true,
                overlayOnExitEnabled = prefs[KEY_OVERLAY_ON_EXIT] ?: true,
                voiceRecognitionEnabled = prefs[KEY_VOICE_REC] ?: false,
                sensitiveActionConfirmation = prefs[KEY_SENSITIVE_CONFIRM] ?: false,
                voiceGuardianMode = prefs[KEY_GUARDIAN_MODE] ?: "Instant",
                appLockEnabled = prefs[KEY_APP_LOCK] ?: false,
                touchGuardEnabled = prefs[KEY_TOUCH_GUARD] ?: false,
                sosContactNumber = prefs[KEY_SOS_NUMBER] ?: "",
                sosMessage = prefs[KEY_SOS_MESSAGE] ?: "Emergency! Please check on me immediately.",
                wakeWord = prefs[KEY_WAKE_WORD] ?: "Hey ARFIN",
                sleepCommand = prefs[KEY_SLEEP_CMD] ?: "Goodnight ARFIN",
                wakeSensitivity = prefs[KEY_WAKE_SENS] ?: 0.65f,
                backgroundListening = prefs[KEY_BG_LISTEN] ?: false,
                startAfterReboot = prefs[KEY_START_BOOT] ?: false,
                personalityMode = prefs[KEY_PERSONALITY] ?: "Friendly",
                emotionMood = prefs[KEY_EMOTION_MOOD] ?: "Happy",
                emotionScore = prefs[KEY_EMOTION_SCORE] ?: 65,
                emotionReason = prefs[KEY_EMOTION_REASON] ?: "Ready to talk with feeling",
                avatarStyle = prefs[KEY_AVATAR_STYLE] ?: "Hologram Core",
                animatedCharacter = prefs[KEY_ANIM_CHAR] ?: true,
                responseStyle = prefs[KEY_RESPONSE_STYLE] ?: "Balanced",
                aiProvider = normalizeAiProvider(prefs[KEY_AI_PROVIDER] ?: "ARFIN Cloud Engine"),
                selectedModel = prefs[KEY_SELECTED_MODEL] ?: "gemini-4-hydrogen",
                responseLength = prefs[KEY_RESPONSE_LENGTH] ?: "Medium",
                temperature = prefs[KEY_TEMPERATURE] ?: 0.7f,
                streamingEnabled = prefs[KEY_STREAMING] ?: true,
                webSearchInChat = prefs[KEY_WEB_SEARCH] ?: true,
                agentModeEnabled = prefs[KEY_AGENT_MODE] ?: true,
                agentBackgroundTasks = prefs[KEY_AGENT_BG] ?: true,
                agentRequireApproval = prefs[KEY_AGENT_APPROVAL] ?: false,
                longTermMemoryEnabled = prefs[KEY_LTM] ?: true,
                conversationMemoryEnabled = prefs[KEY_CONV_MEM] ?: true,
                autoExtractFacts = prefs[KEY_AUTO_FACTS] ?: true,
                accentTheme = prefs[KEY_ACCENT] ?: "Cyan",
                chatBubbleStyle = prefs[KEY_BUBBLE_STYLE] ?: "Glassmorphic",
                orbAnimationsEnabled = prefs[KEY_ORB_ANIM] ?: true,
                localStorageOnly = prefs[KEY_LOCAL_ONLY] ?: true,
                cameraPrivacyIndicator = prefs[KEY_CAM_PRIVACY] ?: true,
                micPrivacyIndicator = prefs[KEY_MIC_PRIVACY] ?: true,
                debugMode = prefs[KEY_DEBUG_MODE] ?: false,
                pcBridgeUrl = prefs[KEY_PC_BRIDGE_URL] ?: "http://192.168.1.100:8765"
            )
        }

    suspend fun ensureLocalAnonymousProfile() {
        context.arfinDataStore.edit { prefs ->
            if (prefs[KEY_LOCAL_PROFILE_ID].isNullOrBlank()) {
                prefs[KEY_LOCAL_PROFILE_ID] = "arfin-local-${UUID.randomUUID().toString().take(8)}"
            }
        }
    }

    suspend fun updateSettings(transform: (ArfinSettings) -> ArfinSettings) {
        _autoSaveState.value = AutoSaveState.SAVING
        try {
            context.arfinDataStore.edit { prefs ->
                val current = ArfinSettings(
                    localProfileId = prefs[KEY_LOCAL_PROFILE_ID] ?: "",
                    appLanguage = prefs[KEY_APP_LANGUAGE] ?: "Bengali",
                    defaultResponseLanguage = prefs[KEY_RESPONSE_LANGUAGE] ?: "Bengali",
                    themeMode = prefs[KEY_THEME_MODE] ?: "Light",
                    assistantName = prefs[KEY_ASSISTANT_NAME] ?: "ARFIN",
                    userGender = prefs[KEY_USER_GENDER] ?: "Male",
                    startupBehavior = prefs[KEY_STARTUP_BEHAVIOR] ?: "Home Orb",
                    onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                    voiceEngine = normalizeVoiceEngine(prefs[KEY_VOICE_ENGINE] ?: "ARFIN Real Voice"),
                    selectedVoiceName = prefs[KEY_VOICE_NAME] ?: "ARFIN Core (Balanced)",
                    geminiVoiceName = prefs[KEY_GEMINI_VOICE_NAME] ?: "Aoede",
                    clonedVoiceEnabled = prefs[KEY_CLONED_VOICE_ENABLED] ?: false,
                    activeClonedVoiceId = prefs[KEY_ACTIVE_CLONED_VOICE_ID] ?: 0L,
                    voiceSpeed = prefs[KEY_VOICE_SPEED] ?: 1.0f,
                    voicePitch = prefs[KEY_VOICE_PITCH] ?: 1.0f,
                    voiceVolume = prefs[KEY_VOICE_VOLUME] ?: 0.9f,
                    voiceLanguage = prefs[KEY_VOICE_LANG] ?: "bn-BD",
                    continuousConversation = prefs[KEY_CONTINUOUS_CONV] ?: true,
                    interruptibleSpeech = prefs[KEY_INTERRUPTIBLE] ?: true,
                    autoListening = prefs[KEY_AUTO_LISTEN] ?: true,
                    autoSpeakReplies = prefs[KEY_AUTO_SPEAK_REPLIES] ?: true,
                    overlayOnExitEnabled = prefs[KEY_OVERLAY_ON_EXIT] ?: true,
                    voiceRecognitionEnabled = prefs[KEY_VOICE_REC] ?: false,
                    sensitiveActionConfirmation = prefs[KEY_SENSITIVE_CONFIRM] ?: false,
                    voiceGuardianMode = prefs[KEY_GUARDIAN_MODE] ?: "Instant",
                    appLockEnabled = prefs[KEY_APP_LOCK] ?: false,
                    touchGuardEnabled = prefs[KEY_TOUCH_GUARD] ?: false,
                    sosContactNumber = prefs[KEY_SOS_NUMBER] ?: "",
                    sosMessage = prefs[KEY_SOS_MESSAGE] ?: "Emergency! Please check on me immediately.",
                    wakeWord = prefs[KEY_WAKE_WORD] ?: "Hey ARFIN",
                    sleepCommand = prefs[KEY_SLEEP_CMD] ?: "Goodnight ARFIN",
                    wakeSensitivity = prefs[KEY_WAKE_SENS] ?: 0.65f,
                    backgroundListening = prefs[KEY_BG_LISTEN] ?: false,
                    startAfterReboot = prefs[KEY_START_BOOT] ?: false,
                    personalityMode = prefs[KEY_PERSONALITY] ?: "Friendly",
                    emotionMood = prefs[KEY_EMOTION_MOOD] ?: "Happy",
                    emotionScore = prefs[KEY_EMOTION_SCORE] ?: 65,
                    emotionReason = prefs[KEY_EMOTION_REASON] ?: "Ready to talk with feeling",
                    avatarStyle = prefs[KEY_AVATAR_STYLE] ?: "Hologram Core",
                    animatedCharacter = prefs[KEY_ANIM_CHAR] ?: true,
                    responseStyle = prefs[KEY_RESPONSE_STYLE] ?: "Balanced",
                    aiProvider = normalizeAiProvider(prefs[KEY_AI_PROVIDER] ?: "ARFIN Cloud Engine"),
                    selectedModel = prefs[KEY_SELECTED_MODEL] ?: "gemini-4-hydrogen",
                    responseLength = prefs[KEY_RESPONSE_LENGTH] ?: "Medium",
                    temperature = prefs[KEY_TEMPERATURE] ?: 0.7f,
                    streamingEnabled = prefs[KEY_STREAMING] ?: true,
                    webSearchInChat = prefs[KEY_WEB_SEARCH] ?: true,
                    agentModeEnabled = prefs[KEY_AGENT_MODE] ?: true,
                    agentBackgroundTasks = prefs[KEY_AGENT_BG] ?: true,
                    agentRequireApproval = prefs[KEY_AGENT_APPROVAL] ?: false,
                    longTermMemoryEnabled = prefs[KEY_LTM] ?: true,
                    conversationMemoryEnabled = prefs[KEY_CONV_MEM] ?: true,
                    autoExtractFacts = prefs[KEY_AUTO_FACTS] ?: true,
                    accentTheme = prefs[KEY_ACCENT] ?: "Cyan",
                    chatBubbleStyle = prefs[KEY_BUBBLE_STYLE] ?: "Glassmorphic",
                    orbAnimationsEnabled = prefs[KEY_ORB_ANIM] ?: true,
                    localStorageOnly = prefs[KEY_LOCAL_ONLY] ?: true,
                    cameraPrivacyIndicator = prefs[KEY_CAM_PRIVACY] ?: true,
                    micPrivacyIndicator = prefs[KEY_MIC_PRIVACY] ?: true,
                    debugMode = prefs[KEY_DEBUG_MODE] ?: false,
                    pcBridgeUrl = prefs[KEY_PC_BRIDGE_URL] ?: "http://192.168.1.100:8765"
                )
                val updated = transform(current)
                prefs[KEY_APP_LANGUAGE] = updated.appLanguage
                prefs[KEY_RESPONSE_LANGUAGE] = updated.defaultResponseLanguage
                prefs[KEY_THEME_MODE] = updated.themeMode
                prefs[KEY_ASSISTANT_NAME] = updated.assistantName
                prefs[KEY_USER_GENDER] = updated.userGender
                prefs[KEY_STARTUP_BEHAVIOR] = updated.startupBehavior
                prefs[KEY_ONBOARDING_COMPLETED] = updated.onboardingCompleted
                prefs[KEY_VOICE_ENGINE] = updated.voiceEngine
                prefs[KEY_VOICE_NAME] = updated.selectedVoiceName
                prefs[KEY_GEMINI_VOICE_NAME] = updated.geminiVoiceName
                prefs[KEY_CLONED_VOICE_ENABLED] = updated.clonedVoiceEnabled
                prefs[KEY_ACTIVE_CLONED_VOICE_ID] = updated.activeClonedVoiceId
                prefs[KEY_VOICE_SPEED] = updated.voiceSpeed
                prefs[KEY_VOICE_PITCH] = updated.voicePitch
                prefs[KEY_VOICE_VOLUME] = updated.voiceVolume
                prefs[KEY_VOICE_LANG] = updated.voiceLanguage
                prefs[KEY_CONTINUOUS_CONV] = updated.continuousConversation
                prefs[KEY_INTERRUPTIBLE] = updated.interruptibleSpeech
                prefs[KEY_AUTO_LISTEN] = updated.autoListening
                prefs[KEY_AUTO_SPEAK_REPLIES] = updated.autoSpeakReplies
                prefs[KEY_OVERLAY_ON_EXIT] = updated.overlayOnExitEnabled
                prefs[KEY_VOICE_REC] = updated.voiceRecognitionEnabled
                prefs[KEY_SENSITIVE_CONFIRM] = updated.sensitiveActionConfirmation
                prefs[KEY_GUARDIAN_MODE] = updated.voiceGuardianMode
                prefs[KEY_APP_LOCK] = updated.appLockEnabled
                prefs[KEY_TOUCH_GUARD] = updated.touchGuardEnabled
                prefs[KEY_SOS_NUMBER] = updated.sosContactNumber
                prefs[KEY_SOS_MESSAGE] = updated.sosMessage
                prefs[KEY_WAKE_WORD] = updated.wakeWord
                prefs[KEY_SLEEP_CMD] = updated.sleepCommand
                prefs[KEY_WAKE_SENS] = updated.wakeSensitivity
                prefs[KEY_BG_LISTEN] = updated.backgroundListening
                prefs[KEY_START_BOOT] = updated.startAfterReboot
                prefs[KEY_PERSONALITY] = updated.personalityMode
                prefs[KEY_EMOTION_MOOD] = updated.emotionMood
                prefs[KEY_EMOTION_SCORE] = updated.emotionScore
                prefs[KEY_EMOTION_REASON] = updated.emotionReason
                prefs[KEY_AVATAR_STYLE] = updated.avatarStyle
                prefs[KEY_ANIM_CHAR] = updated.animatedCharacter
                prefs[KEY_RESPONSE_STYLE] = updated.responseStyle
                prefs[KEY_AI_PROVIDER] = updated.aiProvider
                prefs[KEY_SELECTED_MODEL] = updated.selectedModel
                prefs[KEY_RESPONSE_LENGTH] = updated.responseLength
                prefs[KEY_TEMPERATURE] = updated.temperature
                prefs[KEY_STREAMING] = updated.streamingEnabled
                prefs[KEY_WEB_SEARCH] = updated.webSearchInChat
                prefs[KEY_AGENT_MODE] = updated.agentModeEnabled
                prefs[KEY_AGENT_BG] = updated.agentBackgroundTasks
                prefs[KEY_AGENT_APPROVAL] = updated.agentRequireApproval
                prefs[KEY_LTM] = updated.longTermMemoryEnabled
                prefs[KEY_CONV_MEM] = updated.conversationMemoryEnabled
                prefs[KEY_AUTO_FACTS] = updated.autoExtractFacts
                prefs[KEY_ACCENT] = updated.accentTheme
                prefs[KEY_BUBBLE_STYLE] = updated.chatBubbleStyle
                prefs[KEY_ORB_ANIM] = updated.orbAnimationsEnabled
                prefs[KEY_LOCAL_ONLY] = updated.localStorageOnly
                prefs[KEY_CAM_PRIVACY] = updated.cameraPrivacyIndicator
                prefs[KEY_MIC_PRIVACY] = updated.micPrivacyIndicator
                prefs[KEY_DEBUG_MODE] = updated.debugMode
                prefs[KEY_PC_BRIDGE_URL] = updated.pcBridgeUrl
            }
            _autoSaveState.value = AutoSaveState.SAVED
        } catch (e: Exception) {
            _autoSaveState.value = AutoSaveState.FAILED
        }
    }

    suspend fun resetAllSettings() {
        _autoSaveState.value = AutoSaveState.SAVING
        try {
            val profileId = context.arfinDataStore.data.map { it[KEY_LOCAL_PROFILE_ID] ?: "" }
            var savedId = ""
            profileId.collect { savedId = it; return@collect }
            context.arfinDataStore.edit { prefs ->
                prefs.clear()
                if (savedId.isNotBlank()) prefs[KEY_LOCAL_PROFILE_ID] = savedId
            }
            _autoSaveState.value = AutoSaveState.SAVED
        } catch (e: Exception) {
            _autoSaveState.value = AutoSaveState.FAILED
        }
    }

    companion object {
        private val KEY_LOCAL_PROFILE_ID = stringPreferencesKey("local_profile_id")
        private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        private val KEY_RESPONSE_LANGUAGE = stringPreferencesKey("default_response_language")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        private val KEY_USER_GENDER = stringPreferencesKey("user_gender")
        private val KEY_STARTUP_BEHAVIOR = stringPreferencesKey("startup_behavior")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_VOICE_ENGINE = stringPreferencesKey("voice_engine")
        private val KEY_VOICE_NAME = stringPreferencesKey("voice_name")
        private val KEY_GEMINI_VOICE_NAME = stringPreferencesKey("gemini_voice_name")
        private val KEY_CLONED_VOICE_ENABLED = booleanPreferencesKey("cloned_voice_enabled")
        private val KEY_ACTIVE_CLONED_VOICE_ID = longPreferencesKey("active_cloned_voice_id")
        private val KEY_VOICE_SPEED = floatPreferencesKey("voice_speed")
        private val KEY_VOICE_PITCH = floatPreferencesKey("voice_pitch")
        private val KEY_VOICE_VOLUME = floatPreferencesKey("voice_volume")
        private val KEY_VOICE_LANG = stringPreferencesKey("voice_lang")
        private val KEY_CONTINUOUS_CONV = booleanPreferencesKey("continuous_conv")
        private val KEY_INTERRUPTIBLE = booleanPreferencesKey("interruptible")
        private val KEY_AUTO_LISTEN = booleanPreferencesKey("auto_listen")
        private val KEY_AUTO_SPEAK_REPLIES = booleanPreferencesKey("auto_speak_replies")
        private val KEY_OVERLAY_ON_EXIT = booleanPreferencesKey("overlay_on_exit")
        private val KEY_VOICE_REC = booleanPreferencesKey("voice_rec")
        private val KEY_SENSITIVE_CONFIRM = booleanPreferencesKey("sensitive_confirm")
        private val KEY_GUARDIAN_MODE = stringPreferencesKey("guardian_mode")
        private val KEY_APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        private val KEY_TOUCH_GUARD = booleanPreferencesKey("touch_guard_enabled")
        private val KEY_SOS_NUMBER = stringPreferencesKey("sos_number")
        private val KEY_SOS_MESSAGE = stringPreferencesKey("sos_message")
        private val KEY_WAKE_WORD = stringPreferencesKey("wake_word")
        private val KEY_SLEEP_CMD = stringPreferencesKey("sleep_cmd")
        private val KEY_WAKE_SENS = floatPreferencesKey("wake_sens")
        private val KEY_BG_LISTEN = booleanPreferencesKey("bg_listen")
        private val KEY_START_BOOT = booleanPreferencesKey("start_boot")
        private val KEY_PERSONALITY = stringPreferencesKey("personality")
        private val KEY_EMOTION_MOOD = stringPreferencesKey("emotion_mood")
        private val KEY_EMOTION_SCORE = intPreferencesKey("emotion_score")
        private val KEY_EMOTION_REASON = stringPreferencesKey("emotion_reason")
        private val KEY_AVATAR_STYLE = stringPreferencesKey("avatar_style")
        private val KEY_ANIM_CHAR = booleanPreferencesKey("anim_char")
        private val KEY_RESPONSE_STYLE = stringPreferencesKey("response_style")
        private val KEY_AI_PROVIDER = stringPreferencesKey("ai_provider")
        private val KEY_SELECTED_MODEL = stringPreferencesKey("selected_model")
        private val KEY_RESPONSE_LENGTH = stringPreferencesKey("response_length")
        private val KEY_TEMPERATURE = floatPreferencesKey("temperature")
        private val KEY_STREAMING = booleanPreferencesKey("streaming")
        private val KEY_WEB_SEARCH = booleanPreferencesKey("web_search")
        private val KEY_AGENT_MODE = booleanPreferencesKey("agent_mode")
        private val KEY_AGENT_BG = booleanPreferencesKey("agent_bg")
        private val KEY_AGENT_APPROVAL = booleanPreferencesKey("agent_approval")
        private val KEY_LTM = booleanPreferencesKey("ltm_enabled")
        private val KEY_CONV_MEM = booleanPreferencesKey("conv_mem_enabled")
        private val KEY_AUTO_FACTS = booleanPreferencesKey("auto_facts")
        private val KEY_ACCENT = stringPreferencesKey("accent_theme")
        private val KEY_BUBBLE_STYLE = stringPreferencesKey("bubble_style")
        private val KEY_ORB_ANIM = booleanPreferencesKey("orb_anim")
        private val KEY_LOCAL_ONLY = booleanPreferencesKey("local_only")
        private val KEY_CAM_PRIVACY = booleanPreferencesKey("cam_privacy")
        private val KEY_MIC_PRIVACY = booleanPreferencesKey("mic_privacy")
        private val KEY_DEBUG_MODE = booleanPreferencesKey("debug_mode")
        private val KEY_PC_BRIDGE_URL = stringPreferencesKey("pc_bridge_url")
    }
}

fun displayArfinModelName(modelId: String): String = when (modelId.trim().lowercase()) {
    "gemini-4-hydrogen", "arfin core pro", "arfin pro" -> "ARFIN Core Pro"
    "gemini-3.5-flash-lite", "arfin fast" -> "ARFIN Fast"
    "gemini-3.8-flash", "arfin flash" -> "ARFIN Flash"
    "gemini-4-argon", "arfin ultra" -> "ARFIN Ultra"
    "arfin macro engine" -> "ARFIN Routine"
    "arfin device control" -> "ARFIN Device"
    else -> if (modelId.contains("gemini", ignoreCase = true) || modelId.isBlank()) {
        "ARFIN Core"
    } else {
        modelId
    }
}

fun displayMayaVoiceName(voiceId: String): String = when (voiceId.trim()) {
    "Aoede" -> "Maya Real (প্রাণবন্ত)"
    "Kore" -> "Maya Soft (মিষ্টি)"
    "Puck" -> "Rafi (বন্ধুত্বপূর্ণ)"
    "Zephyr" -> "Zoya (শান্ত)"
    "Charon" -> "Arif (গভীর)"
    "Fenrir" -> "Kabir (গম্ভীর)"
    else -> if (voiceId.isBlank() || voiceId.contains("gemini", ignoreCase = true)) {
        "Maya Real (প্রাণবন্ত)"
    } else {
        voiceId
    }
}

fun normalizeVoiceEngine(raw: String): String = when {
    raw.equals("Cloned Voice", ignoreCase = true) ||
        raw.equals("Added Voice", ignoreCase = true) -> "Added Voice"
    raw.equals("System Neural TTS", ignoreCase = true) ||
        raw.equals("Device Voice", ignoreCase = true) -> "Device Voice"
    else -> "ARFIN Real Voice"
}

fun normalizeAiProvider(raw: String): String =
    if (raw.isBlank() || raw.contains("gemini", ignoreCase = true) || raw.contains("firebase", ignoreCase = true)) {
        "ARFIN Cloud Engine"
    } else {
        raw
    }

