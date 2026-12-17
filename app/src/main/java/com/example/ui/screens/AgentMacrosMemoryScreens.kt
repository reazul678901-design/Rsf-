package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MacroEntity
import com.example.data.local.MemoryFactEntity
import com.example.firebase.ArfinCloudViewModel
import com.example.firebase.CloudMemory
import com.example.firebase.CloudUiState
import com.example.viewmodel.ArfinWorkspaceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinAgentScreen(
    viewModel: ArfinWorkspaceViewModel,
    onBack: () -> Unit
) {
    val tasks by viewModel.agentTasks.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var goalInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("ARFIN Autonomous Agent") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("agent_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it },
                    label = { Text("Enter multi-step goal for ARFIN Agent") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("agent_goal_input")
                )
            }
            item {
                Button(
                    onClick = {
                        viewModel.createAndPlanAgentTask(goalInput)
                        goalInput = ""
                    },
                    enabled = settings.agentModeEnabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("agent_plan_button")
                ) {
                    Icon(Icons.Default.SmartToy, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (settings.agentModeEnabled) "Plan & Execute Agent Task" else "Agent Mode Disabled in Settings")
                }
            }

            items(tasks, key = { it.id }) { task ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(task.goal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            AssistChip(onClick = {}, label = { Text(task.status) })
                        }
                        LinearProgressIndicator(
                            progress = { task.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (task.stepsDelimited.isNotBlank()) {
                            Text(task.stepsDelimited, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (task.logOutput.isNotBlank()) {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(task.logOutput, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(10.dp))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (task.status == "Awaiting Approval" || task.status == "Failed") {
                                Button(
                                    onClick = { viewModel.executeAgentTask(task) },
                                    modifier = Modifier.weight(1f).testTag("agent_approve_button_${task.id}")
                                ) {
                                    Text(if (task.status == "Failed") "Retry Task" else "Approve & Run")
                                }
                            }
                            if (task.status == "Running" || task.status == "Awaiting Approval") {
                                OutlinedButton(
                                    onClick = { viewModel.cancelActiveAgentTask(task) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cancel")
                                }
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
fun ArfinMacrosScreen(
    viewModel: ArfinWorkspaceViewModel,
    onBack: () -> Unit
) {
    val macros by viewModel.macros.collectAsStateWithLifecycle()
    val history by viewModel.macroHistory.collectAsStateWithLifecycle()
    val toast by viewModel.deviceStatusToast.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var editingMacro by remember { mutableStateOf<MacroEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Task Macros & Automation") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("macros_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = { editingMacro = null; showDialog = true },
                    modifier = Modifier.testTag("macros_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Macro")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            toast?.let { msg ->
                item {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(msg, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.clearDeviceToast() }) { Text("OK") }
                        }
                    }
                }
            }

            items(macros, key = { it.id }) { macro ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(macro.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Runs: ${macro.runCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("Voice Trigger: \"${macro.voiceTrigger}\"", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(macro.description, style = MaterialTheme.typography.bodyMedium)
                        Text("Steps:\n${macro.stepsDelimited}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.runMacro(macro) }, modifier = Modifier.weight(1f).testTag("macro_run_${macro.id}")) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run Now")
                            }
                            OutlinedButton(onClick = { editingMacro = macro; showDialog = true }) {
                                Text("Edit")
                            }
                            IconButton(onClick = { viewModel.deleteMacro(macro.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Macro")
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item { Text("Automation History", style = MaterialTheme.typography.titleMedium) }
                items(history, key = { it.id }) { entry ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${entry.macroName} • ${entry.status}", style = MaterialTheme.typography.titleMedium)
                            Text(entry.summary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember(editingMacro) { mutableStateOf(editingMacro?.name ?: "") }
        var trigger by remember(editingMacro) { mutableStateOf(editingMacro?.voiceTrigger ?: "ARFIN, ") }
        var desc by remember(editingMacro) { mutableStateOf(editingMacro?.description ?: "") }
        var steps by remember(editingMacro) { mutableStateOf(editingMacro?.stepsDelimited ?: "") }
        var schedule by remember(editingMacro) { mutableStateOf(editingMacro?.scheduleLabel ?: "Manual / Voice") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingMacro == null) "Create Macro" else "Edit Macro") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") })
                    OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Voice Trigger Phrase") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text("Steps (one per line)") }, minLines = 3)
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Schedule Label") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveMacro(editingMacro?.id ?: 0L, name, trigger, desc, steps, schedule)
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinMemoryScreen(
    viewModel: ArfinWorkspaceViewModel,
    cloudViewModel: ArfinCloudViewModel? = null,
    onBack: () -> Unit
) {
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val query by viewModel.memoryQuery.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cloudState by (cloudViewModel?.memoriesState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<CloudUiState<List<CloudMemory>>>(CloudUiState.Success(emptyList())) })
    val cloudNotice by (cloudViewModel?.cloudNotice?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<String?>(null) })

    var showDialog by remember { mutableStateOf(false) }
    var editingFact by remember { mutableStateOf<MemoryFactEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Long-Term Memory Vault") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("memory_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { editingFact = null; showDialog = true }, modifier = Modifier.testTag("memory_add_button")) {
                    Icon(Icons.Default.Add, contentDescription = "Add Memory")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Long-Term Memory", style = MaterialTheme.typography.titleMedium)
                            val cloudLabel = when (val st = cloudState) {
                                is CloudUiState.Loading -> " • Cloud syncing..."
                                is CloudUiState.Success -> " • ${st.data.size} synced in Firebase"
                                is CloudUiState.Error -> " • Cloud error"
                            }
                            Text(
                                (if (settings.longTermMemoryEnabled) "Enabled" else "Paused") +
                                    if (cloudViewModel != null) cloudLabel else " (Local only)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        TextButton(onClick = { viewModel.clearAllMemories() }) { Text("Clear Local") }
                    }
                }
            }

            cloudNotice?.let { notice ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(notice, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                            TextButton(onClick = { cloudViewModel?.clearNotice() }) { Text("OK") }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { viewModel.setMemoryQuery(it) },
                    label = { Text("Search saved memories, preferences, or facts") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("memory_search_input")
                )
            }

            if (memories.isEmpty()) {
                item {
                    Text(
                        "No memories stored yet. Tap + to teach ARFIN a preference or fact, or let Auto-Memory extract key facts during chats.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(memories, key = { it.id }) { fact ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("[${fact.category}] ${fact.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Row {
                                    IconButton(onClick = {
                                        cloudViewModel?.saveMemory(
                                            category = fact.category,
                                            title = fact.title,
                                            content = fact.content,
                                            pinned = fact.isPinned
                                        )
                                    }) {
                                        Icon(Icons.Default.CloudUpload, contentDescription = "Sync memory to Firebase")
                                    }
                                    IconButton(onClick = { editingFact = fact; showDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit memory")
                                    }
                                    IconButton(onClick = { viewModel.deleteMemory(fact.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete memory")
                                    }
                                }
                            }
                            Text(fact.content, style = MaterialTheme.typography.bodyMedium)
                            Text("Source: ${fact.source}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (cloudViewModel != null) {
                item {
                    Text(
                        "Firebase Cloud Memories",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                when (val st = cloudState) {
                    is CloudUiState.Loading -> item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Loading cloud memories...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is CloudUiState.Error -> item {
                        Text(st.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                    is CloudUiState.Success -> {
                        val filteredCloud = st.data.filter {
                            query.isBlank() ||
                                it.title.contains(query, ignoreCase = true) ||
                                it.content.contains(query, ignoreCase = true) ||
                                it.category.contains(query, ignoreCase = true)
                        }
                        if (filteredCloud.isEmpty()) {
                            item {
                                Text(
                                    "No cloud memories synced yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(filteredCloud, key = { "cloud_${it.id}" }) { cMem ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth().testTag("cloud_memory_card_${cMem.id}")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("[${cMem.category}] ${cMem.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { cloudViewModel.deleteMemory(cMem.id) }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete cloud memory")
                                            }
                                        }
                                        Text(cMem.content, style = MaterialTheme.typography.bodyMedium)
                                        Text("Firebase Cloud • ${cMem.source}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var category by remember(editingFact) { mutableStateOf(editingFact?.category ?: "Preference") }
        var title by remember(editingFact) { mutableStateOf(editingFact?.title ?: "") }
        var content by remember(editingFact) { mutableStateOf(editingFact?.content ?: "") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingFact == null) "Save Memory Fact" else "Edit Memory Fact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (Preference / Fact / Skill)") })
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Memory Detail") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveMemory(editingFact?.id ?: 0L, category, title, content, editingFact?.isPinned ?: false)
                    cloudViewModel?.saveMemory(
                        category = category,
                        title = title,
                        content = content,
                        pinned = editingFact?.isPinned ?: false
                    )
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}
