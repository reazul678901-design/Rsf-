package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.catalog.ArfinFeatureCatalog
import com.example.catalog.ArfinToolItem
import com.example.ui.components.NeumorphicSurface
import com.example.ui.theme.ArfinEmerald
import com.example.ui.theme.MayaSkyBlue
import com.example.viewmodel.ArfinWorkspaceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinToolsHubScreen(
    viewModel: ArfinWorkspaceViewModel,
    onNavigate: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val allTools = remember { ArfinFeatureCatalog.allTools }
    val categories = remember { ArfinFeatureCatalog.categories }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("all") }
    var activeTool by remember { mutableStateOf<ArfinToolItem?>(null) }
    var toolInput by remember { mutableStateOf("") }
    var toolLang by remember { mutableStateOf("Auto") }

    val toolOutput by viewModel.toolOutput.collectAsStateWithLifecycle()
    val isToolBusy by viewModel.isToolBusy.collectAsStateWithLifecycle()
    val toolError by viewModel.toolError.collectAsStateWithLifecycle()
    val statusToast by viewModel.deviceStatusToast.collectAsStateWithLifecycle()

    val filteredTools = remember(searchQuery, selectedCategoryId, allTools) {
        val q = searchQuery.trim().lowercase()
        allTools.filter { item ->
            val catOk = selectedCategoryId == "all" || item.categoryId == selectedCategoryId
            val searchOk = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.categoryId.lowercase().contains(q)
            catOk && searchOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("ARFIN ${allTools.size}+ Tools Hub", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "${filteredTools.size} ready • 12 categories • 100% Unlocked",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tools_hub_back")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        statusToast?.let { toast ->
            Surface(
                color = ArfinEmerald.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(toast, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.clearDeviceToast() }) { Text("OK") }
                }
            }
        }

        // Search field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search ${allTools.size}+ tools (e.g. SEO, Bangla, BMI, Torch, SQL)...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search tools") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).testTag("tools_hub_search")
        )

        // Category Filter Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategoryId == "all",
                    onClick = { selectedCategoryId = "all" },
                    label = { Text("All (${allTools.size})") }
                )
            }
            items(categories, key = { it.id }) { cat ->
                val count = remember(cat.id) { ArfinFeatureCatalog.countByCategory(cat.id) }
                FilterChip(
                    selected = selectedCategoryId == cat.id,
                    onClick = { selectedCategoryId = cat.id },
                    label = { Text("${cat.title} ($count)") }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp)
        ) {
            items(filteredTools, key = { it.id }) { tool ->
                val isStudio = tool.targetRoute != null
                val isHardware = tool.directActionKey != null
                NeumorphicSurface(
                    shape = RoundedCornerShape(18.dp),
                    onClick = {
                        when {
                            tool.targetRoute != null -> onNavigate(tool.targetRoute)
                            tool.directActionKey != null -> viewModel.executeHardwareQuickAction(tool.directActionKey)
                            else -> {
                                viewModel.clearToolOutput()
                                toolInput = ""
                                activeTool = tool
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("tool_card_${tool.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isStudio -> Icons.Default.OpenInNew
                                isHardware -> Icons.Default.Bolt
                                tool.requiresWebSearch -> Icons.Default.Public
                                else -> Icons.Default.AutoAwesome
                            },
                            contentDescription = null,
                            tint = if (isHardware) ArfinEmerald else MayaSkyBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tool.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tool.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AssistChip(
                            onClick = {
                                when {
                                    tool.targetRoute != null -> onNavigate(tool.targetRoute)
                                    tool.directActionKey != null -> viewModel.executeHardwareQuickAction(tool.directActionKey)
                                    else -> {
                                        viewModel.clearToolOutput()
                                        toolInput = ""
                                        activeTool = tool
                                    }
                                }
                            },
                            label = {
                                Text(
                                    when {
                                        isStudio -> "Open"
                                        isHardware -> "Run"
                                        else -> "Use"
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // Interactive AI Tool Runner Dialog
    activeTool?.let { tool ->
        AlertDialog(
            onDismissRequest = {
                viewModel.clearToolOutput()
                activeTool = null
            },
            title = {
                Column {
                    Text(tool.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(tool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Auto", "Bengali", "English", "Hindi").forEach { lang ->
                            FilterChip(
                                selected = toolLang == lang,
                                onClick = { toolLang = lang },
                                label = { Text(lang) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = toolInput,
                        onValueChange = { toolInput = it },
                        label = { Text(tool.inputHint) },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("tool_runner_input")
                    )

                    if (isToolBusy) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("ARFIN is generating...", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    toolError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    if (toolOutput.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(toolOutput, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onSpeakText(toolOutput) }) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Speak")
                                    }
                                    TextButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText(tool.title, toolOutput))
                                    }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy")
                                    }
                                    TextButton(onClick = {
                                        viewModel.saveMemory(
                                            category = "Context",
                                            title = tool.title.take(36),
                                            content = toolOutput.take(600),
                                            pinned = false
                                        )
                                    }) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Save")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.runCatalogTool(tool, toolInput, toolLang) },
                    enabled = !isToolBusy && toolInput.isNotBlank(),
                    modifier = Modifier.testTag("tool_runner_execute")
                ) {
                    Text(if (toolOutput.isBlank()) "Run Tool" else "Regenerate")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.clearToolOutput()
                    activeTool = null
                }) { Text("Close") }
            }
        )
    }
}
