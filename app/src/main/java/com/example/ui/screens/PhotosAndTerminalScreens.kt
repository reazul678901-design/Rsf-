package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DevToolbox
import com.example.data.local.SavedPhotoEntity
import com.example.ui.components.NeumorphicSurface
import com.example.ui.theme.ArfinEmerald
import com.example.ui.theme.MayaSkyBlue
import com.example.viewmodel.ArfinWorkspaceViewModel
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinPhotosScreen(
    viewModel: ArfinWorkspaceViewModel,
    onNavigate: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    val savedPhotos by viewModel.savedPhotos.collectAsStateWithLifecycle()
    val generatedImages by viewModel.generatedImages.collectAsStateWithLifecycle()
    val analyzingId by viewModel.photoAnalyzingId.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) } // 0=My Photos, 1=AI Artwork
    var selectedPhoto by remember { mutableStateOf<SavedPhotoEntity?>(null) }
    var visionQuestion by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importPickedPhotos(uris)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Meri Photos & Gallery", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${savedPhotos.size} photos • ${generatedImages.size} AI artworks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("photos_back")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add Photos")
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("My Photos (${savedPhotos.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("AI Art (${generatedImages.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (selectedTab == 0) {
                item {
                    Button(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("photos_pick_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import Photos from Device Gallery")
                    }
                }

                if (savedPhotos.isEmpty()) {
                    item {
                        NeumorphicSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Meri Photos is Empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Pick photos securely via Android Photo Picker to organize them locally and run ARFIN Vision OCR, object detection, or caption writing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(savedPhotos, key = { it.id }) { photo ->
                        val bmp = remember(photo.filePath) {
                            runCatching {
                                if (File(photo.filePath).exists()) BitmapFactory.decodeFile(photo.filePath) else null
                            }.getOrNull()
                        }
                        NeumorphicSurface(
                            shape = RoundedCornerShape(18.dp),
                            onClick = {
                                visionQuestion = ""
                                selectedPhoto = photo
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = photo.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (photo.aiAnalysis.isNotBlank()) "AI Analyzed ✓" else "Tap to Analyze with Vision",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (photo.aiAnalysis.isNotBlank()) ArfinEmerald else MayaSkyBlue
                                    )
                                    Row {
                                        TextButton(
                                            onClick = { viewModel.analyzeSavedPhoto(photo, "") },
                                            enabled = analyzingId != photo.id
                                        ) {
                                            Text(if (analyzingId == photo.id) "Analyzing..." else "Vision OCR")
                                        }
                                        IconButton(onClick = { viewModel.deleteSavedPhoto(photo) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete photo")
                                        }
                                    }
                                }
                                if (photo.aiAnalysis.isNotBlank()) {
                                    Text(photo.aiAnalysis, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Button(
                        onClick = { onNavigate("image_gen") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create New AI Image")
                    }
                }
                items(generatedImages, key = { it.id }) { img ->
                    val bmp = remember(img.filePath) {
                        runCatching {
                            if (File(img.filePath).exists()) BitmapFactory.decodeFile(img.filePath) else null
                        }.getOrNull()
                    }
                    NeumorphicSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = img.prompt,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp))
                                )
                            }
                            Text(img.prompt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("${img.style} • ${img.aspectRatio}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    selectedPhoto?.let { active ->
        val fresh = savedPhotos.firstOrNull { it.id == active.id } ?: active
        AlertDialog(
            onDismissRequest = { selectedPhoto = null },
            title = { Text("Photo AI Vision Inspector") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = visionQuestion,
                        onValueChange = { visionQuestion = it },
                        label = { Text("Ask anything about this photo (or leave blank for OCR + caption)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (analyzingId == fresh.id) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (fresh.aiAnalysis.isNotBlank()) {
                        Text(fresh.aiAnalysis, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { onSpeakText(fresh.aiAnalysis) }) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Speak Analysis")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.analyzeSavedPhoto(fresh, visionQuestion) },
                    enabled = analyzingId != fresh.id
                ) { Text("Analyze Now") }
            },
            dismissButton = {
                TextButton(onClick = { selectedPhoto = null }) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinTerminalScreen(
    viewModel: ArfinWorkspaceViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lines by viewModel.terminalLines.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Shell, 1=Dev Toolbox
    var commandInput by remember { mutableStateOf("") }

    // Dev Toolbox states
    var devInput by remember { mutableStateOf("") }
    var devOutput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("ARFIN Terminal & Dev Lab", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Android local shell, hashing, Base64, JSON & UUID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("terminal_back")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { viewModel.clearTerminal() }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Terminal")
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Shell Console") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Dev Toolbox") })
        }

        if (selectedTab == 0) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("help", "uname -a", "df -h", "uptime", "id", "ls -la", "getprop ro.product.model")) { cmd ->
                        AssistChip(onClick = { viewModel.runTerminalCommand(cmd) }, label = { Text(cmd) })
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0A111F),
                    border = BorderStroke(1.dp, MayaSkyBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        items(lines) { line ->
                            Text(
                                text = line,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (line.startsWith("$ ")) Color(0xFF5EEAD4) else Color(0xFFE2E8F0)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commandInput,
                        onValueChange = { commandInput = it },
                        placeholder = { Text("Enter shell command (e.g. uname -a)...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("terminal_cmd_input")
                    )
                    Button(
                        onClick = {
                            viewModel.runTerminalCommand(commandInput)
                            commandInput = ""
                        },
                        modifier = Modifier.heightIn(min = 52.dp).testTag("terminal_run_button")
                    ) {
                        Text("Run")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = devInput,
                        onValueChange = { devInput = it },
                        label = { Text("Input text or JSON payload") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { devOutput = DevToolbox.sha256(devInput) }, modifier = Modifier.weight(1f)) {
                            Text("SHA-256")
                        }
                        Button(onClick = { devOutput = DevToolbox.encodeBase64(devInput) }, modifier = Modifier.weight(1f)) {
                            Text("B64 Enc")
                        }
                        Button(onClick = {
                            devOutput = DevToolbox.decodeBase64(devInput).getOrElse { "Invalid Base64: ${it.message}" }
                        }, modifier = Modifier.weight(1f)) {
                            Text("B64 Dec")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            devOutput = DevToolbox.formatJson(devInput).getOrElse { "Invalid JSON: ${it.message}" }
                        }, modifier = Modifier.weight(1f)) {
                            Text("Format JSON")
                        }
                        OutlinedButton(onClick = {
                            devOutput = "UUID v4: ${UUID.randomUUID()}\nEpoch ms: ${System.currentTimeMillis()}"
                        }, modifier = Modifier.weight(1f)) {
                            Text("UUID & Epoch")
                        }
                    }
                }
                if (devOutput.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF0A111F),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(devOutput, fontFamily = FontFamily.Monospace, color = Color(0xFF93C5FD), style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Dev Output", devOutput))
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy Output", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
