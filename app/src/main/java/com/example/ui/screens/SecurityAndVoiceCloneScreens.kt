package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.SecureCredentialStore
import com.example.data.local.ClonedVoiceEntity
import com.example.data.local.displayMayaVoiceName
import com.example.data.local.normalizeVoiceEngine
import com.example.ui.components.VoiceWaveformBars
import com.example.ui.theme.ArfinEmerald
import com.example.viewmodel.ArfinMainViewModel
import com.example.viewmodel.ArfinWorkspaceViewModel
import com.example.voice.VoiceState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinVoiceCloneScreen(
    mainViewModel: ArfinMainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val clonedVoices by mainViewModel.clonedVoices.collectAsStateWithLifecycle()
    val activeClonedVoice by mainViewModel.activeClonedVoice.collectAsStateWithLifecycle()
    val isBusy by mainViewModel.voiceCloneBusy.collectAsStateWithLifecycle()
    val isRecording by mainViewModel.isRecordingCloneSample.collectAsStateWithLifecycle()
    val statusMsg by mainViewModel.voiceCloneStatus.collectAsStateWithLifecycle()
    val voiceState by mainViewModel.voiceState.collectAsStateWithLifecycle()
    val rmsLevel by mainViewModel.voiceRmsLevel.collectAsStateWithLifecycle()
    val activeEngine by mainViewModel.activeSpeechEngineLabel.collectAsStateWithLifecycle()

    var voiceName by remember { mutableStateOf("My Custom Voice") }
    var testPhrase by remember { mutableStateOf("") }
    var elevenLabsKey by remember {
        mutableStateOf(mainViewModel.credentialStore.getSecret(SecureCredentialStore.KEY_ELEVENLABS_API_KEY))
    }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            mainViewModel.importAndCloneVoice(uri, voiceName)
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micNotice = null
            mainViewModel.startVoiceCloneRecording(voiceName)
        } else {
            micNotice = "Microphone permission is required to record a voice sample."
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Voice Add • ভয়েস স্টুডিও", style = MaterialTheme.typography.titleLarge)
                    Text(
                        activeEngine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("voice_clone_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
        ) {
            // Master Toggle & Active Clone Banner
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Speak With Cloned Voice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (settings.clonedVoiceEnabled && activeClonedVoice != null) {
                                        "Active: ${activeClonedVoice?.name} (${activeClonedVoice?.engineType})"
                                    } else {
                                        "Using ${normalizeVoiceEngine(settings.voiceEngine)} (${displayMayaVoiceName(settings.geminiVoiceName)})"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.clonedVoiceEnabled,
                                onCheckedChange = { mainViewModel.setClonedVoiceEnabled(it) },
                                modifier = Modifier.testTag("voice_clone_master_toggle")
                            )
                        }

                        VoiceWaveformBars(voiceState = voiceState, rmsLevel = rmsLevel)

                        val hasElKey = elevenLabsKey.isNotBlank()
                        Surface(
                            color = if (hasElKey) ArfinEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (hasElKey) {
                                    "Neural Timbre Cloning Ready (ElevenLabs Multilingual v2 — Bengali, English & Hindi supported)."
                                } else {
                                    "Local Acoustic Mode active: uploaded/recorded samples calibrate pitch (Hz) & cadence onto ARFIN Real Voice. Add an ElevenLabs API Key below for exact neural timbre cloning."
                                },
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            statusMsg?.let { msg ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            micNotice?.let { err ->
                item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            // Step 1: Upload or Record Voice Sample
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("1. Upload or Record Voice Sample", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Upload any clean audio clip (.mp3, .wav, .m4a, 10–60s) or record directly using your microphone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = voiceName,
                            onValueChange = { voiceName = it },
                            label = { Text("Cloned Voice Profile Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("voice_clone_name_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                enabled = !isBusy && !isRecording,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_clone_upload_button")
                            ) {
                                Icon(Icons.Default.AudioFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload Audio")
                            }

                            OutlinedButton(
                                onClick = {
                                    if (isRecording) {
                                        mainViewModel.stopAndSaveVoiceCloneRecording(voiceName)
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            mainViewModel.startVoiceCloneRecording(voiceName)
                                        } else {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_clone_record_button")
                            ) {
                                Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isRecording) "Stop & Save" else "Record Mic")
                            }
                        }

                        if (isBusy) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // Step 2: Optional Neural Cloning Cloud Key (ElevenLabs)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("2. Full Neural Timbre Cloning (Optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Enter your ElevenLabs API key (encrypted in Android Keystore) to clone exact human voice timbre across English, বাংলা, and हिन्दी.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = elevenLabsKey,
                            onValueChange = { elevenLabsKey = it },
                            label = { Text("ElevenLabs API Key (xi-api-key)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("voice_clone_elevenlabs_key_input")
                        )
                        OutlinedButton(
                            onClick = { mainViewModel.saveElevenLabsKey(elevenLabsKey) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("voice_clone_save_key_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Encrypt & Save ElevenLabs Key")
                        }
                    }
                }
            }

            // Step 3: Speak Test Phrase
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("3. Audition Cloned Voice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = testPhrase,
                            onValueChange = { testPhrase = it },
                            label = { Text("Custom Test Sentence (English / বাংলা / हिन्दी)") },
                            placeholder = { Text("হ্যালো! আমি আরফিন। কেমন আছো?") },
                            modifier = Modifier.fillMaxWidth().testTag("voice_clone_test_phrase_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { mainViewModel.testClonedVoicePhrase(testPhrase) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voice_clone_test_speak_button")
                            ) {
                                Icon(Icons.Default.RecordVoiceOver, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Speak Cloned Voice")
                            }
                            if (voiceState == VoiceState.SPEAKING || voiceState == VoiceState.PROCESSING) {
                                OutlinedButton(
                                    onClick = { mainViewModel.stopVoiceInteraction() },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("voice_clone_stop_button")
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = "Stop Speech")
                                }
                            }
                        }
                    }
                }
            }

            // Step 4: Saved Cloned Voices
            item {
                Text(
                    "Saved Cloned Voices (${clonedVoices.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (clonedVoices.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No cloned voices saved yet. Upload an audio clip or record your voice above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(clonedVoices, key = { it.id }) { voice ->
                    ClonedVoiceProfileCard(
                        voice = voice,
                        onActivate = { mainViewModel.activateClonedVoice(voice) },
                        onPlayOriginal = { mainViewModel.playClonedVoiceSample(voice) },
                        onTestSpeak = { mainViewModel.testClonedVoicePhrase(testPhrase, voice) },
                        onDelete = { mainViewModel.deleteClonedVoice(voice) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClonedVoiceProfileCard(
    voice: ClonedVoiceEntity,
    onActivate: () -> Unit,
    onPlayOriginal: () -> Unit,
    onTestSpeak: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (voice.isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (voice.isActive) 1.5.dp else 1.dp,
            color = if (voice.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth().testTag("cloned_voice_card_${voice.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(voice.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${voice.engineType} • ${voice.estimatedPitchHz.toInt()} Hz • ${"%.1f".format(voice.durationSec)}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Voice Base: ${displayMayaVoiceName(voice.recommendedGeminiVoice)} (${"%.2f".format(voice.pitchMultiplier)}x pitch)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (voice.isActive) {
                    AssistChip(onClick = onActivate, label = { Text("Active") })
                } else {
                    Button(
                        onClick = onActivate,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Use Voice")
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onPlayOriginal,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Original")
                }
                OutlinedButton(
                    onClick = onTestSpeak,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Speak AI")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete cloned voice", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinSecurityGuardianScreen(
    mainViewModel: ArfinMainViewModel,
    workspaceViewModel: ArfinWorkspaceViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val voiceProfiles by workspaceViewModel.voiceProfiles.collectAsStateWithLifecycle()

    var guardianPin by remember { mutableStateOf("") }
    var enrollName by remember { mutableStateOf("Primary Owner") }
    var sosContact by remember(settings.sosContactNumber) { mutableStateOf(settings.sosContactNumber) }
    var sosMessage by remember(settings.sosMessage) { mutableStateOf(settings.sosMessage) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var showSosConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Security & Voice Guardian") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("security_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
        ) {
            statusNotice?.let { msg ->
                item {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            // App Lock & Touch Guard
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("App Lock & Touch Guard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Require Guardian PIN on Launch", style = MaterialTheme.typography.bodyLarge)
                                Text("Locks ARFIN access behind your encrypted PIN.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = settings.appLockEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && !workspaceViewModel.credentialStore.hasSecret(SecureCredentialStore.KEY_GUARDIAN_PIN_HASH)) {
                                        statusNotice = "Set a Guardian PIN below before enabling App Lock."
                                    } else {
                                        scope.launch { mainViewModel.settingsStore.updateSettings { it.copy(appLockEnabled = checked) } }
                                    }
                                },
                                modifier = Modifier.testTag("security_app_lock_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Touch Guard", style = MaterialTheme.typography.bodyLarge)
                                Text("Prevents accidental orb or device-control taps in pocket.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = settings.touchGuardEnabled,
                                onCheckedChange = { checked ->
                                    scope.launch { mainViewModel.settingsStore.updateSettings { it.copy(touchGuardEnabled = checked) } }
                                },
                                modifier = Modifier.testTag("security_touch_guard_switch")
                            )
                        }

                        OutlinedTextField(
                            value = guardianPin,
                            onValueChange = { guardianPin = it },
                            label = { Text("Guardian Security PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("security_pin_input")
                        )
                        Button(
                            onClick = {
                                if (guardianPin.length < 4) {
                                    statusNotice = "Please enter at least 4 characters for the Guardian PIN."
                                } else {
                                    workspaceViewModel.credentialStore.setGuardianPin(guardianPin)
                                    guardianPin = ""
                                    statusNotice = "Guardian PIN encrypted in Android Keystore."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("security_save_pin_button")
                        ) {
                            Text("Save Guardian PIN")
                        }
                    }
                }
            }

            // Voice Guardian Profiles
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Voice Guardian Verification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Voice Recognition Check", modifier = Modifier.weight(1f))
                            Switch(
                                checked = settings.voiceRecognitionEnabled,
                                onCheckedChange = { c -> scope.launch { mainViewModel.settingsStore.updateSettings { it.copy(voiceRecognitionEnabled = c) } } }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Sensitive Action Confirmation", modifier = Modifier.weight(1f))
                            Switch(
                                checked = settings.sensitiveActionConfirmation,
                                onCheckedChange = { c -> scope.launch { mainViewModel.settingsStore.updateSettings { it.copy(sensitiveActionConfirmation = c) } } }
                            )
                        }
                        OutlinedTextField(
                            value = enrollName,
                            onValueChange = { enrollName = it },
                            label = { Text("Owner Profile Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                workspaceViewModel.enrollVoiceProfile(enrollName, "Hey ARFIN, verify my voice", 5.5f)
                                statusNotice = "Authorized Voice Profile enrolled."
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Enroll Voice Guardian Profile")
                        }
                        voiceProfiles.forEach { prof ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${prof.name} (${"%.1f".format(prof.energyDb)} dB)", style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { workspaceViewModel.deleteVoiceProfile(prof.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Voice Profile")
                                }
                            }
                        }
                    }
                }
            }

            // Emergency SOS
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Emergency SOS Quick Dispatch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        OutlinedTextField(
                            value = sosContact,
                            onValueChange = {
                                sosContact = it
                                scope.launch { mainViewModel.settingsStore.updateSettings { s -> s.copy(sosContactNumber = it) } }
                            },
                            label = { Text("Emergency Contact Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("security_sos_number_input")
                        )
                        OutlinedTextField(
                            value = sosMessage,
                            onValueChange = {
                                sosMessage = it
                                scope.launch { mainViewModel.settingsStore.updateSettings { s -> s.copy(sosMessage = it) } }
                            },
                            label = { Text("SOS Alert Message") },
                            modifier = Modifier.fillMaxWidth().testTag("security_sos_message_input")
                        )
                        Button(
                            onClick = { showSosConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("security_sos_trigger_button")
                        ) {
                            Icon(Icons.Default.Sos, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Prepare Emergency SOS")
                        }
                    }
                }
            }
        }
    }

    if (showSosConfirm) {
        AlertDialog(
            onDismissRequest = { showSosConfirm = false },
            title = { Text("Confirm Emergency SOS") },
            text = { Text("Choose how to alert ${sosContact.ifBlank { "emergency contact" }}:") },
            confirmButton = {
                Button(onClick = {
                    showSosConfirm = false
                    val num = sosContact.trim()
                    if (num.isBlank()) {
                        statusNotice = "Enter an emergency phone number first."
                    } else {
                        val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$num")).apply {
                            putExtra("sms_body", sosMessage)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(smsIntent) }
                            .onFailure { statusNotice = "No SMS app available: ${it.message}" }
                    }
                }) {
                    Text("Open SOS SMS")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        showSosConfirm = false
                        val num = sosContact.trim()
                        if (num.isNotBlank()) {
                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(dial) }
                        }
                    }) { Text("Dial") }
                    TextButton(onClick = { showSosConfirm = false }) { Text("Cancel") }
                }
            }
        )
    }
}
