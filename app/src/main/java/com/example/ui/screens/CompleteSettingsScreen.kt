package com.example.ui.screens

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.SecureCredentialStore
import com.example.data.local.ArfinSettings
import com.example.data.local.displayArfinModelName
import com.example.data.local.displayMayaVoiceName
import com.example.data.local.normalizeVoiceEngine
import com.example.firebase.signOutCloudAccount
import com.example.service.ArfinAccessibilityService
import com.example.service.ArfinNotificationListenerService
import com.example.service.ArfinOverlayService
import com.example.ui.components.AutoSaveIndicatorBadge
import com.example.viewmodel.ArfinMainViewModel
import com.example.viewmodel.ArfinWorkspaceViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompleteSettingsScreen(
    mainViewModel: ArfinMainViewModel,
    workspaceViewModel: ArfinWorkspaceViewModel,
    cloudUserEmail: String? = null,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val autoSaveState by mainViewModel.autoSaveState.collectAsStateWithLifecycle()
    val voiceProfiles by workspaceViewModel.voiceProfiles.collectAsStateWithLifecycle()
    val clonedVoices by mainViewModel.clonedVoices.collectAsStateWithLifecycle()
    val activeClonedVoice by mainViewModel.activeClonedVoice.collectAsStateWithLifecycle()
    val voiceCloneBusy by mainViewModel.voiceCloneBusy.collectAsStateWithLifecycle()
    val isRecordingClone by mainViewModel.isRecordingCloneSample.collectAsStateWithLifecycle()
    val voiceCloneStatus by mainViewModel.voiceCloneStatus.collectAsStateWithLifecycle()
    val errorLogs by workspaceViewModel.errorLogs.collectAsStateWithLifecycle()
    val isVoiceBgRunning by mainViewModel.isVoiceServiceRunning.collectAsStateWithLifecycle()

    val accConnected by ArfinAccessibilityService.isConnected.collectAsStateWithLifecycle()
    val notifConnected by ArfinNotificationListenerService.isConnected.collectAsStateWithLifecycle()

    var expandedSection by remember { mutableStateOf("VC") }

    // Credential fields (encrypted via Android Keystore)
    var githubToken by remember { mutableStateOf(workspaceViewModel.credentialStore.getSecret(SecureCredentialStore.KEY_GITHUB_TOKEN)) }
    var vercelToken by remember { mutableStateOf(workspaceViewModel.credentialStore.getSecret(SecureCredentialStore.KEY_VERCEL_TOKEN)) }
    var pcToken by remember { mutableStateOf(workspaceViewModel.credentialStore.getSecret(SecureCredentialStore.KEY_CUSTOM_BRIDGE_TOKEN)) }
    var smartToken by remember { mutableStateOf(workspaceViewModel.credentialStore.getSecret(SecureCredentialStore.KEY_SMART_HOME_TOKEN)) }
    var elevenLabsKey by remember { mutableStateOf(workspaceViewModel.credentialStore.getSecret(SecureCredentialStore.KEY_ELEVENLABS_API_KEY)) }
    var customGeminiKey by remember { mutableStateOf(workspaceViewModel.credentialStore.getSecret(SecureCredentialStore.KEY_CUSTOM_GEMINI_API_KEY)) }
    var cloneVoiceName by remember { mutableStateOf("My Cloned Voice") }
    var guardianPin by remember { mutableStateOf("") }
    var enrollName by remember { mutableStateOf("Primary Owner") }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        statusNotice = "Permissions updated."
    }

    val cloneAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            mainViewModel.importAndCloneVoice(uri, cloneVoiceName)
        }
    }

    val cloneMicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            mainViewModel.startVoiceCloneRecording(cloneVoiceName)
        } else {
            statusNotice = "Microphone permission required to record voice clone sample."
        }
    }

    fun save(transform: (ArfinSettings) -> ArfinSettings) {
        scope.launch { mainViewModel.settingsStore.updateSettings(transform) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ARFIN Settings")
                    AutoSaveIndicatorBadge(autoSaveState)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            statusNotice?.let { msg ->
                item {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            // A. GENERAL SETTINGS
            item {
                val credManager = remember(context) { CredentialManager.create(context) }
                SettingsSectionCard("A", "A. General & Google Cloud Account", "Account sync, language, theme & startup", expandedSection == "A", { expandedSection = if (expandedSection == "A") "" else "A" }) {
                    Text("Google Cloud Sync: ${cloudUserEmail ?: "Connected"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(
                        onClick = {
                            signOutCloudAccount(credManager, scope) {
                                statusNotice = "Signed out of Google Cloud account."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_google_signout_button")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign out Google Account")
                    }
                    var assistantName by remember(settings.assistantName) { mutableStateOf(settings.assistantName) }
                    OutlinedTextField(
                        value = assistantName,
                        onValueChange = { assistantName = it; save { s -> s.copy(assistantName = it) } },
                        label = { Text("Assistant Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_assistant_name_input")
                    )
                    SettingsChoiceRow("App Language", listOf("English", "Bengali", "Hindi"), settings.appLanguage) { v -> save { it.copy(appLanguage = v) } }
                    SettingsChoiceRow("Default Response Language", listOf("Auto-Detect", "English", "Bengali", "Hindi"), settings.defaultResponseLanguage) { v -> save { it.copy(defaultResponseLanguage = v) } }
                    SettingsChoiceRow("Theme Mode", listOf("Light", "Dark", "System"), settings.themeMode) { v -> save { it.copy(themeMode = v) } }
                    SettingsChoiceRow("Startup Behavior", listOf("Home Orb", "Voice Mode", "Chat"), settings.startupBehavior) { v -> save { it.copy(startupBehavior = v) } }
                }
            }

            // B. VOICE SETTINGS
            item {
                SettingsSectionCard("B", "B. Voice Settings & Real Voice", "Maya-style natural human voice, speed, pitch, volume & languages", expandedSection == "B", { expandedSection = if (expandedSection == "B") "" else "B" }) {
                    SettingsChoiceRow(
                        "Speech Engine",
                        listOf("ARFIN Real Voice", "Added Voice", "Device Voice"),
                        normalizeVoiceEngine(settings.voiceEngine)
                    ) { v ->
                        save { it.copy(voiceEngine = v, clonedVoiceEnabled = v == "Added Voice") }
                    }
                    val voiceIds = mainViewModel.voiceManager.geminiNeuralVoices
                    SettingsChoiceRow(
                        "Maya Real Voice Persona",
                        voiceIds.map { displayMayaVoiceName(it) },
                        displayMayaVoiceName(settings.geminiVoiceName)
                    ) { pickedLabel ->
                        val matchedId = voiceIds.firstOrNull { displayMayaVoiceName(it) == pickedLabel } ?: "Aoede"
                        save { it.copy(geminiVoiceName = matchedId) }
                    }
                    SettingsChoiceRow("Fallback Voice Preset", mainViewModel.voiceManager.presetVoices.map { it.label }, settings.selectedVoiceName) { v ->
                        save { it.copy(selectedVoiceName = v) }
                    }
                    SettingsChoiceRow("Voice Language", listOf("en-US", "bn-BD", "hi-IN"), settings.voiceLanguage) { v -> save { it.copy(voiceLanguage = v) } }
                    Text("Voice Speed: ${"%.2f".format(settings.voiceSpeed)}x", style = MaterialTheme.typography.labelMedium)
                    Slider(value = settings.voiceSpeed, onValueChange = { v -> save { it.copy(voiceSpeed = v) } }, valueRange = 0.5f..2.0f)
                    Text("Voice Pitch: ${"%.2f".format(settings.voicePitch)}x", style = MaterialTheme.typography.labelMedium)
                    Slider(value = settings.voicePitch, onValueChange = { v -> save { it.copy(voicePitch = v) } }, valueRange = 0.5f..2.0f)
                    Text("Voice Volume: ${(settings.voiceVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = settings.voiceVolume, onValueChange = { v -> save { it.copy(voiceVolume = v) } }, valueRange = 0.1f..1.0f)
                    SettingsToggleRow("Auto-Speak Replies (চ্যাটেও মুখে উত্তর)", settings.autoSpeakReplies) { c -> save { it.copy(autoSpeakReplies = c) } }
                    SettingsToggleRow("Continuous Conversation", settings.continuousConversation) { c -> save { it.copy(continuousConversation = c) } }
                    SettingsToggleRow("Interruptible Speech", settings.interruptibleSpeech) { c -> save { it.copy(interruptibleSpeech = c) } }
                    SettingsToggleRow("Auto Voice Detection (ওর্ব ক্লিক ছাড়াই কথা শোনা)", settings.autoListening) { c -> mainViewModel.setAutoListening(c) }
                    Button(onClick = { mainViewModel.previewVoice() }, modifier = Modifier.fillMaxWidth().testTag("settings_voice_preview")) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview ARFIN Voice")
                    }
                }
            }

            // VC. VOICE ADD (ভয়েস স্টুডিও)
            item {
                SettingsSectionCard(
                    "VC",
                    "Voice Add • ভয়েস স্টুডিও",
                    if (settings.clonedVoiceEnabled && activeClonedVoice != null) "Active: ${activeClonedVoice?.name} (${activeClonedVoice?.engineType})"
                    else "Upload or record any voice so ARFIN speaks in that voice",
                    expandedSection == "VC",
                    { expandedSection = if (expandedSection == "VC") "" else "VC" }
                ) {
                    SettingsToggleRow("Speak With Cloned Voice", settings.clonedVoiceEnabled) { c ->
                        mainViewModel.setClonedVoiceEnabled(c)
                    }
                    voiceCloneStatus?.let { msg ->
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    OutlinedTextField(
                        value = cloneVoiceName,
                        onValueChange = { cloneVoiceName = it },
                        label = { Text("Voice Profile Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_clone_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { cloneAudioPicker.launch(arrayOf("audio/*")) },
                            enabled = !voiceCloneBusy && !isRecordingClone,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_clone_upload_button")
                        ) {
                            Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload Voice")
                        }
                        OutlinedButton(
                            onClick = {
                                if (isRecordingClone) {
                                    mainViewModel.stopAndSaveVoiceCloneRecording(cloneVoiceName)
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) mainViewModel.startVoiceCloneRecording(cloneVoiceName)
                                    else cloneMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            enabled = !voiceCloneBusy,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_clone_record_button")
                        ) {
                            Icon(if (isRecordingClone) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isRecordingClone) "Stop & Save" else "Record")
                        }
                    }
                    if (voiceCloneBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(
                        value = elevenLabsKey,
                        onValueChange = { elevenLabsKey = it },
                        label = { Text("ElevenLabs API Key (Optional for Full Neural Clone)") },
                        visualTransformation = PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                                if (clip.isNotBlank()) {
                                    elevenLabsKey = clip
                                }
                            }) {
                                Icon(Icons.Default.ContentPaste, contentDescription = "Paste ElevenLabs Key")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_clone_elevenlabs_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { mainViewModel.saveElevenLabsKey(elevenLabsKey) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_clone_save_key_button")
                        ) {
                            Text("Save Key")
                        }
                        Button(
                            onClick = { onNavigate("voice_clone") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_open_voice_clone_studio")
                        ) {
                            Text("Voice Studio")
                        }
                    }
                    if (clonedVoices.isNotEmpty()) {
                        Text("Saved Cloned Voices", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        clonedVoices.forEach { cv ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cv.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${cv.engineType} • ${cv.estimatedPitchHz.toInt()} Hz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    TextButton(onClick = { mainViewModel.activateClonedVoice(cv) }) {
                                        Text(if (cv.isActive) "Active" else "Use")
                                    }
                                    IconButton(onClick = { mainViewModel.testClonedVoicePhrase("", cv) }) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = "Test Cloned Voice")
                                    }
                                    IconButton(onClick = { mainViewModel.deleteClonedVoice(cv) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Cloned Voice")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // C. VOICE GUARDIAN & SECURITY
            item {
                SettingsSectionCard("C", "C. Voice Guardian & Security", "Authorized voice profiles, App Lock, Touch Guard, SOS & PIN", expandedSection == "C", { expandedSection = if (expandedSection == "C") "" else "C" }) {
                    SettingsToggleRow("Voice Recognition Check", settings.voiceRecognitionEnabled) { c -> save { it.copy(voiceRecognitionEnabled = c) } }
                    SettingsToggleRow("Require Confirmation for Sensitive Actions", settings.sensitiveActionConfirmation) { c -> save { it.copy(sensitiveActionConfirmation = c) } }
                    SettingsToggleRow("Touch Guard (Prevent Accidental Taps)", settings.touchGuardEnabled) { c -> save { it.copy(touchGuardEnabled = c) } }
                    Text("Note: Voice recognition is always paired with explicit UI or PIN confirmation for sensitive operations.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(value = enrollName, onValueChange = { enrollName = it }, label = { Text("Profile Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { workspaceViewModel.enrollVoiceProfile(enrollName, "Hey ARFIN, authorize me", 5.5f); statusNotice = "Voice profile enrolled." }, modifier = Modifier.fillMaxWidth()) {
                        Text("Enroll Authorized Voice Profile")
                    }
                    voiceProfiles.forEach { prof ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${prof.name} (RMS ${"%.1f".format(prof.energyDb)}dB)", style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = { workspaceViewModel.deleteVoiceProfile(prof.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Voice Profile")
                            }
                        }
                    }
                    OutlinedTextField(value = guardianPin, onValueChange = { guardianPin = it }, label = { Text("Set Guardian PIN (optional extra gate)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = {
                            workspaceViewModel.credentialStore.setGuardianPin(guardianPin)
                            guardianPin = ""
                            statusNotice = "Guardian PIN encrypted & stored in Android Keystore."
                        }, modifier = Modifier.weight(1f)) { Text("Save PIN") }
                        Button(onClick = { onNavigate("security") }, modifier = Modifier.weight(1f).testTag("settings_open_security_suite")) {
                            Text("Security & SOS")
                        }
                    }
                }
            }

            // D. WAKE WORD SETTINGS
            item {
                SettingsSectionCard("D", "D. Wake Word & Sleep Command", "Custom wake/sleep phrases, sensitivity & standby service", expandedSection == "D", { expandedSection = if (expandedSection == "D") "" else "D" }) {
                    var wake by remember(settings.wakeWord) { mutableStateOf(settings.wakeWord) }
                    var sleepCmd by remember(settings.sleepCommand) { mutableStateOf(settings.sleepCommand) }
                    OutlinedTextField(value = wake, onValueChange = { wake = it; save { s -> s.copy(wakeWord = it) } }, label = { Text("Wake Word") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sleepCmd, onValueChange = { sleepCmd = it; save { s -> s.copy(sleepCommand = it) } }, label = { Text("Sleep Command") }, modifier = Modifier.fillMaxWidth())
                    Text("Wake Sensitivity: ${(settings.wakeSensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = settings.wakeSensitivity, onValueChange = { v -> save { it.copy(wakeSensitivity = v) } }, valueRange = 0.1f..1.0f)
                    SettingsToggleRow("Background Voice Standby (Visible Notification)", isVoiceBgRunning) { enable ->
                        mainViewModel.toggleBackgroundVoiceService(enable)
                    }
                    SettingsToggleRow("Start Standby After Reboot", settings.startAfterReboot) { c -> save { it.copy(startAfterReboot = c) } }
                }
            }

            // E. CHARACTER & FEELINGS
            item {
                SettingsSectionCard("E", "E. Character, Feelings & Personality", "Live Maya-style mood, personality & avatar", expandedSection == "E", { expandedSection = if (expandedSection == "E") "" else "E" }) {
                    SettingsChoiceRow("Current Feeling (Emotion)", listOf("Happy", "Loving", "Calm", "Annoyed", "Hurt", "Angry"), settings.emotionMood) { v -> mainViewModel.setEmotionMood(v) }
                    SettingsChoiceRow("Personality Mode", listOf("Friendly", "Professional", "Technical", "Energetic", "Calm"), settings.personalityMode) { v -> save { it.copy(personalityMode = v) } }
                    SettingsChoiceRow("Avatar Core Style", listOf("Hologram Core", "Cyber Prism", "Aurora Ring", "Minimal Pulse"), settings.avatarStyle) { v -> save { it.copy(avatarStyle = v) } }
                    SettingsChoiceRow("Response Style", listOf("Concise", "Balanced", "Detailed"), settings.responseStyle) { v -> save { it.copy(responseStyle = v) } }
                    SettingsToggleRow("Animated Character & Orb", settings.animatedCharacter) { c -> save { it.copy(animatedCharacter = c, orbAnimationsEnabled = c) } }
                }
            }

            // F. AI MODEL & API KEY SETTINGS
            item {
                SettingsSectionCard("F", "F. AI Model & Personal API Key", "Model selection, optional API key, temperature & streaming", expandedSection == "F", { expandedSection = if (expandedSection == "F") "" else "F" }) {
                    Text("Provider: ${settings.aiProvider}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = customGeminiKey,
                        onValueChange = { customGeminiKey = it },
                        label = { Text("Custom AI API Key (Optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                                if (clip.isNotBlank()) customGeminiKey = clip
                            }) {
                                Icon(Icons.Default.ContentPaste, contentDescription = "Paste API Key")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_gemini_key_input")
                    )
                    Button(
                        onClick = {
                            mainViewModel.saveCustomGeminiApiKey(customGeminiKey)
                            statusNotice = if (customGeminiKey.isNotBlank()) "Custom AI API key saved & encrypted." else "Using Built-in ARFIN AI Cloud."
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_save_gemini_key_button")
                    ) {
                        Text(if (customGeminiKey.isNotBlank()) "Save API Key" else "Use Built-in Cloud (No Key)")
                    }
                    val modelIds = listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-4-argon")
                    SettingsChoiceRow(
                        "Active Model",
                        modelIds.map { displayArfinModelName(it) },
                        displayArfinModelName(settings.selectedModel)
                    ) { chosenLabel ->
                        val matchedId = modelIds.firstOrNull { displayArfinModelName(it) == chosenLabel } ?: "gemini-4-hydrogen"
                        save { it.copy(selectedModel = matchedId) }
                    }
                    SettingsChoiceRow("Response Length", listOf("Short", "Medium", "Long"), settings.responseLength) { v -> save { it.copy(responseLength = v) } }
                    Text("Temperature: ${"%.2f".format(settings.temperature)}", style = MaterialTheme.typography.labelMedium)
                    Slider(value = settings.temperature, onValueChange = { v -> save { it.copy(temperature = v) } }, valueRange = 0.0f..1.0f)
                    SettingsToggleRow("Streaming Responses", settings.streamingEnabled) { c -> save { it.copy(streamingEnabled = c) } }
                    SettingsToggleRow("Auto Web Search in Chat", settings.webSearchInChat) { c -> save { it.copy(webSearchInChat = c) } }
                }
            }

            // G. AGENT SETTINGS
            item {
                SettingsSectionCard("G", "G. Agent Settings", "Autonomous planning, background tasks & approval", expandedSection == "G", { expandedSection = if (expandedSection == "G") "" else "G" }) {
                    SettingsToggleRow("Enable Agent Mode", settings.agentModeEnabled) { c -> save { it.copy(agentModeEnabled = c) } }
                    SettingsToggleRow("Allow Background Agent Tasks", settings.agentBackgroundTasks) { c -> save { it.copy(agentBackgroundTasks = c) } }
                    SettingsToggleRow("Require Step Approval Before Execution", settings.agentRequireApproval) { c -> save { it.copy(agentRequireApproval = c) } }
                    OutlinedButton(onClick = { onNavigate("agent") }, modifier = Modifier.fillMaxWidth()) { Text("Open Agent Workspace") }
                }
            }

            // H. MEMORY SETTINGS
            item {
                SettingsSectionCard("H", "H. Memory Settings", "Long-term memory, conversation context & management", expandedSection == "H", { expandedSection = if (expandedSection == "H") "" else "H" }) {
                    SettingsToggleRow("Long-Term Memory", settings.longTermMemoryEnabled) { c -> save { it.copy(longTermMemoryEnabled = c) } }
                    SettingsToggleRow("Conversation Memory", settings.conversationMemoryEnabled) { c -> save { it.copy(conversationMemoryEnabled = c) } }
                    SettingsToggleRow("Auto-Extract Facts from Chat", settings.autoExtractFacts) { c -> save { it.copy(autoExtractFacts = c) } }
                    OutlinedButton(onClick = { onNavigate("memory") }, modifier = Modifier.fillMaxWidth()) { Text("Manage Memory Vault") }
                }
            }

            // I. PHONE CONTROL & OVERLAY SETTINGS
            item {
                SettingsSectionCard("I", "I. Display Overlay, Phone Control & Permissions", "Floating Overlay on exit, Accessibility, Mic & Camera", expandedSection == "I", { expandedSection = if (expandedSection == "I") "" else "I" }) {
                    val micOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    val camOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    val contactsOk = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                    val overlayOk = Settings.canDrawOverlays(context)
                    Text("Display Overlay: ${if (overlayOk) "Granted" else "Not Granted"}", style = MaterialTheme.typography.bodyMedium)
                    Text("Accessibility Screen Control: ${if (accConnected) "Enabled" else "Disabled"}", style = MaterialTheme.typography.bodyMedium)
                    Text("Microphone: ${if (micOk) "Granted" else "Not Granted"} • Camera: ${if (camOk) "Granted" else "Not Granted"}", style = MaterialTheme.typography.bodyMedium)
                    Text("Contacts: ${if (contactsOk) "Granted" else "Not Granted"} • Notifs: ${if (notifConnected) "Enabled" else "Disabled"}", style = MaterialTheme.typography.bodyMedium)
                    SettingsToggleRow("Exit App Display Overlay (অ্যাপ থেকে বের হলে ভাসবে)", settings.overlayOnExitEnabled) { c ->
                        mainViewModel.setOverlayOnExit(c)
                    }
                    Button(
                        onClick = {
                            if (overlayOk) ArfinOverlayService.show(context)
                            else mainViewModel.phoneControl.openOverlayPermissionSettings()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_overlay_launch_button")
                    ) {
                        Text(if (overlayOk) "Launch Floating Overlay Now" else "Allow Display Over Other Apps")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onNavigate("permissions_setup") }, modifier = Modifier.weight(1f)) { Text("Auto-Check Screen") }
                        OutlinedButton(onClick = { mainViewModel.reopenOnboarding() }, modifier = Modifier.weight(1f)) { Text("Run Setup Wizard") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val list = mutableListOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA, Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) list.add(Manifest.permission.POST_NOTIFICATIONS)
                            permLauncher.launch(list.toTypedArray())
                        }, modifier = Modifier.weight(1f)) { Text("Grant Runtime Perms") }
                        OutlinedButton(onClick = { workspaceViewModel.phoneControl.openAccessibilitySettings() }, modifier = Modifier.weight(1f)) { Text("Accessibility") }
                    }
                    OutlinedButton(onClick = { workspaceViewModel.phoneControl.openNotificationListenerSettings() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Notification Listener Settings")
                    }
                }
            }

            // J & K. PC LINK & TASK MACROS
            item {
                SettingsSectionCard("JK", "J & K. PC Link & Task Macros", "Quick access to paired PCs and voice routines", expandedSection == "JK", { expandedSection = if (expandedSection == "JK") "" else "JK" }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onNavigate("devices") }, modifier = Modifier.weight(1f)) { Text("PC Link & Smart Home") }
                        Button(onClick = { onNavigate("macros") }, modifier = Modifier.weight(1f)) { Text("Task Macros") }
                    }
                }
            }

            // L. APPEARANCE SETTINGS
            item {
                SettingsSectionCard("L", "L. Appearance & Live Wallpaper", "Colors, chat style, orb animations & home wallpaper", expandedSection == "L", { expandedSection = if (expandedSection == "L") "" else "L" }) {
                    SettingsChoiceRow("Accent Palette", listOf("Cyan", "Indigo", "Emerald", "Amber"), settings.accentTheme) { v -> save { it.copy(accentTheme = v) } }
                    SettingsChoiceRow("Chat Bubble Style", listOf("Glassmorphic", "Compact", "Editorial"), settings.chatBubbleStyle) { v -> save { it.copy(chatBubbleStyle = v) } }
                    SettingsToggleRow("Orb & Particle Animations", settings.orbAnimationsEnabled) { c -> save { it.copy(orbAnimationsEnabled = c) } }
                    Button(onClick = { workspaceViewModel.phoneControl.openLiveWallpaperPicker() }, modifier = Modifier.fillMaxWidth().testTag("settings_live_wallpaper_button")) {
                        Icon(Icons.Default.Wallpaper, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Apply ARFIN Live Wallpaper")
                    }
                }
            }

            // M. PRIVACY SETTINGS
            item {
                SettingsSectionCard("M", "M. Privacy & Data Management", "Local storage, export data & delete history", expandedSection == "M", { expandedSection = if (expandedSection == "M") "" else "M" }) {
                    SettingsToggleRow("Local-First Storage (No Mandatory Cloud)", settings.localStorageOnly) { c -> save { it.copy(localStorageOnly = c) } }
                    SettingsToggleRow("Show Camera Privacy Indicator", settings.cameraPrivacyIndicator) { c -> save { it.copy(cameraPrivacyIndicator = c) } }
                    SettingsToggleRow("Show Mic Privacy Indicator", settings.micPrivacyIndicator) { c -> save { it.copy(micPrivacyIndicator = c) } }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { workspaceViewModel.exportAllDataAndShare() }, modifier = Modifier.weight(1f)) { Text("Export Data ZIP") }
                        OutlinedButton(onClick = { workspaceViewModel.clearAllHistoryAndLogs() }, modifier = Modifier.weight(1f)) { Text("Clear History") }
                    }
                }
            }

            // N. ADVANCED SETTINGS
            item {
                SettingsSectionCard("N", "N. Advanced, Credentials & Diagnostics", "Encrypted tokens, debug mode, error logs & reset", expandedSection == "N", { expandedSection = if (expandedSection == "N") "" else "N" }) {
                    OutlinedTextField(value = githubToken, onValueChange = { githubToken = it }, label = { Text("GitHub PAT (Encrypted)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vercelToken, onValueChange = { vercelToken = it }, label = { Text("Vercel API Token (Encrypted)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pcToken, onValueChange = { pcToken = it }, label = { Text("PC Bridge Token (Encrypted)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = smartToken, onValueChange = { smartToken = it }, label = { Text("Smart Home Token (Encrypted)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        workspaceViewModel.credentialStore.putSecret(SecureCredentialStore.KEY_GITHUB_TOKEN, githubToken)
                        workspaceViewModel.credentialStore.putSecret(SecureCredentialStore.KEY_VERCEL_TOKEN, vercelToken)
                        workspaceViewModel.credentialStore.putSecret(SecureCredentialStore.KEY_CUSTOM_BRIDGE_TOKEN, pcToken)
                        workspaceViewModel.credentialStore.putSecret(SecureCredentialStore.KEY_SMART_HOME_TOKEN, smartToken)
                        statusNotice = "API tokens encrypted in Android Keystore."
                    }, modifier = Modifier.fillMaxWidth().testTag("settings_apply_credentials_button")) {
                        Text("Apply & Encrypt Credentials")
                    }
                    SettingsToggleRow("Debug Diagnostics Mode", settings.debugMode) { c -> save { it.copy(debugMode = c) } }
                    if (errorLogs.isNotEmpty()) {
                        Text("Recent Error Logs (${errorLogs.size})", style = MaterialTheme.typography.titleMedium)
                        errorLogs.take(5).forEach { log ->
                            Text("• [${log.tag}] ${log.message}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                mainViewModel.settingsStore.resetAllSettings()
                                statusNotice = "All settings reset to defaults."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_reset_all_button")
                    ) {
                        Text("Reset All Settings")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    id: String,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                onClick = onToggle,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().testTag("settings_section_$id")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = "Expand $title")
                }
            }
            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                content()
            }
        }
    }
}

@Composable
private fun SettingsChoiceRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { opt ->
                FilterChip(selected = selected == opt, onClick = { onSelect(opt) }, label = { Text(opt) })
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
