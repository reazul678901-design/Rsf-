package com.example.ui.screens

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.catalog.ArfinFeatureCatalog
import com.example.ui.components.NeumorphicSurface
import com.example.ui.theme.ArfinEmerald
import com.example.ui.theme.MayaOrbRose
import com.example.ui.theme.MayaSkyBlue
import com.example.viewmodel.ArfinWorkspaceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private enum class SoundscapePreset(val label: String, val desc: String) {
    BROWN_NOISE("Brown Focus Noise", "Deep warm static for study & deep work"),
    RAIN_WASH("Soft Rain Wash", "Filtered gentle rain ambience"),
    GAMMA_40HZ("40Hz Focus Drone", "200Hz + 240Hz harmonic concentration tone"),
    CALM_432HZ("432Hz Calm Drone", "Soothing meditation sine harmonic")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinMusicScreen(
    viewModel: ArfinWorkspaceViewModel,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    var activePreset by remember { mutableStateOf<SoundscapePreset?>(null) }
    var searchSongQuery by remember { mutableStateOf("") }
    var lyricsTopic by remember { mutableStateOf("") }
    val toolOut by viewModel.toolOutput.collectAsStateWithLifecycle()
    val isBusy by viewModel.isToolBusy.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // Procedural real-time AudioTrack synthesizer for ambient focus soundscapes
    DisposableEffect(activePreset) {
        val preset = activePreset
        var job: kotlinx.coroutines.Job? = null
        var audioTrack: AudioTrack? = null
        if (preset != null) {
            job = scope.launch(Dispatchers.IO) {
                val sampleRate = 22050
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                audioTrack = track
                track.play()

                val buffer = ShortArray(minBuf / 2)
                var brownLast = 0.0
                var rainFilter = 0.0
                var sampleIndex = 0L
                val rng = Random(42)

                while (isActive) {
                    for (i in buffer.indices) {
                        val t = sampleIndex.toDouble() / sampleRate
                        val value = when (preset) {
                            SoundscapePreset.BROWN_NOISE -> {
                                val white = rng.nextDouble() * 2.0 - 1.0
                                brownLast = (brownLast + 0.03 * white) / 1.03
                                (brownLast * 3.5).coerceIn(-0.9, 0.9)
                            }
                            SoundscapePreset.RAIN_WASH -> {
                                val white = rng.nextDouble() * 2.0 - 1.0
                                rainFilter = rainFilter * 0.86 + white * 0.14
                                val drop = if (rng.nextInt(900) == 0) 0.25 else 0.0
                                ((rainFilter * 1.4) + drop).coerceIn(-0.85, 0.85)
                            }
                            SoundscapePreset.GAMMA_40HZ -> {
                                val s1 = sin(2.0 * PI * 200.0 * t)
                                val s2 = sin(2.0 * PI * 240.0 * t)
                                (s1 + s2) * 0.16
                            }
                            SoundscapePreset.CALM_432HZ -> {
                                val fundamental = sin(2.0 * PI * 216.0 * t)
                                val harmonic = sin(2.0 * PI * 432.0 * t) * 0.35
                                (fundamental + harmonic) * 0.18
                            }
                        }
                        buffer[i] = (value * 22000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        sampleIndex++
                    }
                    track.write(buffer, 0, buffer.size)
                }
            }
        }
        onDispose {
            job?.cancel()
            runCatching {
                audioTrack?.stop()
                audioTrack?.release()
            }
        }
    }

    val lyricsTool = remember {
        ArfinFeatureCatalog.allTools.first { it.id == "va_song_lyrics" }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Gaane & Focus Audio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        activePreset?.let { "Playing: ${it.label}" } ?: "Ambient Focus Synth & AI Lyrics",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = {
                    activePreset = null
                    onBack()
                }, modifier = Modifier.testTag("music_back")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Text("Live Focus Soundscapes (Offline Synth)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(SoundscapePreset.entries) { preset ->
                val isPlaying = activePreset == preset
                NeumorphicSurface(
                    shape = RoundedCornerShape(18.dp),
                    onClick = { activePreset = if (isPlaying) null else preset },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(preset.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalIconButton(onClick = { activePreset = if (isPlaying) null else preset }) {
                            Icon(
                                if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Stop" else "Play",
                                tint = if (isPlaying) MayaOrbRose else MayaSkyBlue
                            )
                        }
                    }
                }
            }

            item {
                NeumorphicSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Play Song in Music App", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = searchSongQuery,
                            onValueChange = { searchSongQuery = it },
                            label = { Text("Song, artist, or playlist name...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (searchSongQuery.isNotBlank()) viewModel.phoneControl.playMusicSearch(searchSongQuery)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Music Player") }
                            OutlinedButton(
                                onClick = {
                                    if (searchSongQuery.isNotBlank()) viewModel.phoneControl.searchYouTube(searchSongQuery)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("YouTube") }
                        }
                    }
                }
            }

            item {
                NeumorphicSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("AI Song Lyrics Composer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = lyricsTopic,
                            onValueChange = { lyricsTopic = it },
                            label = { Text("Theme, genre & language (e.g. Bangla indie rain song)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { viewModel.runCatalogTool(lyricsTool, lyricsTopic, "Auto") },
                            enabled = !isBusy && lyricsTopic.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(if (isBusy) "Writing Lyrics..." else "Compose Song Lyrics")
                        }
                        if (toolOut.isNotBlank()) {
                            Text(toolOut, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { onSpeakText(toolOut) }) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Read Lyrics Aloud")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinJournalScreen(
    viewModel: ArfinWorkspaceViewModel,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    val entries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val isBusy by viewModel.isJournalBusy.collectAsStateWithLifecycle()

    val moods = listOf("Happy", "Calm", "Focused", "Grateful", "Tired", "Stressed")
    var selectedMood by remember { mutableStateOf("Calm") }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var withAiReflection by remember { mutableStateOf(true) }
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Daily Journal & Mood", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${entries.size} private local entries", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("journal_back")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                NeumorphicSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("How are you feeling today?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(moods) { m ->
                                FilterChip(
                                    selected = selectedMood == m,
                                    onClick = { selectedMood = m },
                                    label = { Text(m) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Entry Title (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            label = { Text("Write your thoughts in বাংলা, English, or हिन्दी...") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth().testTag("journal_content_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Generate empathetic AI reflection", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = withAiReflection, onCheckedChange = { withAiReflection = it })
                        }
                        Button(
                            onClick = {
                                viewModel.saveJournalEntry(selectedMood, title, content, withAiReflection)
                                title = ""
                                content = ""
                            },
                            enabled = !isBusy && content.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("journal_save_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Saving & Reflecting...")
                            } else {
                                Icon(Icons.Default.EditNote, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Save Journal Entry")
                            }
                        }
                    }
                }
            }

            if (entries.isEmpty()) {
                item {
                    NeumorphicSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No journal entries yet. Log your first thought above—everything stays encrypted/private on your device.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssistChip(onClick = {}, label = { Text(entry.mood) })
                                Text(fmt.format(Date(entry.createdAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(entry.content, style = MaterialTheme.typography.bodyMedium)
                            if (entry.aiReflection.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ArfinEmerald.copy(alpha = 0.1f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("ARFIN Reflection", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ArfinEmerald)
                                        Text(entry.aiReflection, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { onSpeakText(entry.aiReflection.ifBlank { entry.content }) }) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Speak")
                                }
                                IconButton(onClick = { viewModel.deleteJournalEntry(entry.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete journal entry")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
