package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.viewmodel.ArfinWorkspaceViewModel
import com.example.viewmodel.StudyUiState
import java.io.File

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinCodingScreen(
    viewModel: ArfinWorkspaceViewModel,
    onBack: () -> Unit
) {
    val language by viewModel.codingLanguage.collectAsStateWithLifecycle()
    val htmlCode by viewModel.generatedHtml.collectAsStateWithLifecycle()
    val codeOutput by viewModel.generatedCodeOutput.collectAsStateWithLifecycle()
    val isBusy by viewModel.isCodingBusy.collectAsStateWithLifecycle()
    val statusMsg by viewModel.codingStatusMessage.collectAsStateWithLifecycle()
    val repos by viewModel.githubRepos.collectAsStateWithLifecycle()

    var prompt by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Code, 1=Live Web Preview, 2=GitHub & Vercel
    var targetRepo by remember { mutableStateOf("") }
    var targetPath by remember { mutableStateOf("index.html") }
    var vercelProject by remember { mutableStateOf("arfin-web-app") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("ARFIN Coding & Web Lab") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("coding_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { viewModel.exportCodingProjectZip("arfin_studio_project") }, modifier = Modifier.testTag("coding_export_zip")) {
                    Icon(Icons.Default.FolderZip, contentDescription = "Export ZIP")
                }
            }
        )

        TabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Code AI") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Web Preview") })
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("GitHub / Vercel") })
        }

        when (activeTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("HTML/CSS/JS", "Python", "Kotlin / Android")) { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { viewModel.setCodingLanguage(lang) },
                                label = { Text(lang) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Describe website, feature, code to debug, or Android screen") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("coding_prompt_input")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.generateCode(prompt, "Generate") }, modifier = Modifier.weight(1f).testTag("coding_generate_button")) {
                            Text("Generate")
                        }
                        OutlinedButton(onClick = { viewModel.generateCode(prompt, "Debug") }, modifier = Modifier.weight(1f)) {
                            Text("Debug")
                        }
                        OutlinedButton(onClick = { viewModel.generateCode(prompt, "Explain") }, modifier = Modifier.weight(1f)) {
                            Text("Explain")
                        }
                    }
                }
                if (isBusy) {
                    item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
                }
                statusMsg?.let { msg ->
                    item {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(msg, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
                if (codeOutput.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = codeOutput,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }

            1 -> Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            loadDataWithBaseURL(null, htmlCode, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL(null, htmlCode, "text/html", "UTF-8", null)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                statusMsg?.let { msg ->
                    item {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(msg, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
                item {
                    Button(onClick = { viewModel.loadGitHubRepos() }, modifier = Modifier.fillMaxWidth().testTag("coding_load_github_repos")) {
                        Icon(Icons.Default.CloudSync, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load My GitHub Repositories")
                    }
                }
                items(repos) { repo ->
                    Surface(
                        onClick = { targetRepo = repo.fullName },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(repo.fullName, style = MaterialTheme.typography.titleMedium)
                            Text(repo.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item {
                    OutlinedTextField(value = targetRepo, onValueChange = { targetRepo = it }, label = { Text("GitHub Repo (owner/repo)") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = targetPath, onValueChange = { targetPath = it }, label = { Text("File Path (e.g. index.html)") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Button(onClick = { viewModel.pushToGitHub(targetRepo, targetPath) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Push Current Code to GitHub")
                    }
                }
                item { HorizontalDivider() }
                item {
                    OutlinedTextField(value = vercelProject, onValueChange = { vercelProject = it }, label = { Text("Vercel Project Name") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Button(onClick = { viewModel.deployToVercel(vercelProject) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Deploy Website to Vercel")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinFilesScreen(
    viewModel: ArfinWorkspaceViewModel,
    onBack: () -> Unit
) {
    val docs by viewModel.documents.collectAsStateWithLifecycle()
    val search by viewModel.docSearchQuery.collectAsStateWithLifecycle()
    val status by viewModel.docStatus.collectAsStateWithLifecycle()

    var docTitle by remember { mutableStateOf("") }
    var docBody by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf("PDF") }

    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.analyzeDocumentUri(it) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Document & File Manager") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("files_back_button")) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { openDocLauncher.launch(arrayOf("application/pdf", "text/*", "application/json")) },
                        modifier = Modifier.fillMaxWidth().testTag("files_analyze_uri_button")
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open & Summarize PDF / Text File")
                    }
                }
            }

            status?.let { msg ->
                item {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(14.dp))
                    }
                }
            }

            item {
                Text("Create Real Document", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("PDF", "DOCX", "XLSX", "PPTX")) { fmt ->
                        FilterChip(selected = selectedFormat == fmt, onClick = { selectedFormat = fmt }, label = { Text(fmt) })
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = docTitle,
                    onValueChange = { docTitle = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("files_title_input")
                )
            }
            item {
                OutlinedTextField(
                    value = docBody,
                    onValueChange = { docBody = it },
                    label = { Text(if (selectedFormat == "XLSX") "Comma-separated rows (Col1, Col2)" else "Document Content / Slides (blank line separates slides)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("files_body_input")
                )
            }
            item {
                Button(
                    onClick = { viewModel.createDocument(selectedFormat, docTitle, docBody) },
                    modifier = Modifier.fillMaxWidth().testTag("files_create_button")
                ) {
                    Icon(Icons.Default.NoteAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate $selectedFormat File")
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { viewModel.setDocSearchQuery(it) },
                    label = { Text("Search saved files...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(docs, key = { it.path }) { doc ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                            Text(doc.extension, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.name, style = MaterialTheme.typography.titleMedium)
                            Text("${doc.sizeBytes} bytes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.documentEngine.shareFile(File(doc.path)) }) {
                            Icon(Icons.Default.Share, contentDescription = "Share file")
                        }
                        IconButton(onClick = { viewModel.deleteDocument(doc) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete file")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinStudyScreen(
    viewModel: ArfinWorkspaceViewModel,
    onBack: () -> Unit
) {
    val studyState by viewModel.studyUiState.collectAsStateWithLifecycle()
    var topic by remember { mutableStateOf("") }
    var strokes by remember { mutableStateOf<List<Pair<Color, List<Offset>>>>(emptyList()) }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var brushColor by remember { mutableStateOf(Color(0xFF00E5FF)) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Study Mode & Whiteboard") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("study_back_button")) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Math, Science, Coding, or Language lesson") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("study_topic_input")
                    )
                    Button(
                        onClick = { viewModel.generateStudyLesson(topic) },
                        modifier = Modifier.heightIn(min = 56.dp).testTag("study_teach_button")
                    ) {
                        Text("Teach")
                    }
                }
            }

            when (val st = studyState) {
                is StudyUiState.Loading -> item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text("ARFIN Tutor is preparing formulas & concept diagram...")
                    }
                }
                is StudyUiState.Error -> item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(st.message, modifier = Modifier.padding(14.dp))
                    }
                }
                is StudyUiState.Success -> {
                    val lesson = st.lesson
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(lesson.topic, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(lesson.explanation, style = MaterialTheme.typography.bodyLarge)
                                if (lesson.formulas.isNotEmpty()) {
                                    Text("Key Formulas / Rules", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    lesson.formulas.forEach { f ->
                                        Text("• $f", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                if (lesson.diagramNodes.isNotEmpty()) {
                                    Text("Concept Flow Diagram", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(lesson.diagramNodes.joinToString("  →  "), style = MaterialTheme.typography.bodyMedium)
                                }
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("Practice: ${lesson.practiceQuestion}", modifier = Modifier.padding(10.dp))
                                }
                            }
                        }
                    }
                }
                StudyUiState.Idle -> {}
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Interactive Whiteboard", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(Color(0xFF00E5FF), Color(0xFFF59E0B), Color(0xFF10B981), Color.White).forEach { col ->
                            Surface(
                                onClick = { brushColor = col },
                                color = col,
                                shape = RoundedCornerShape(50),
                                border = if (brushColor == col) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.size(28.dp)
                            ) {}
                        }
                        TextButton(onClick = { strokes = emptyList(); currentStroke = emptyList() }) {
                            Text("Clear")
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0A1120),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .testTag("study_whiteboard_canvas")
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(brushColor) {
                                detectDragGestures(
                                    onDragStart = { offset -> currentStroke = listOf(offset) },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        currentStroke = currentStroke + change.position
                                    },
                                    onDragEnd = {
                                        if (currentStroke.isNotEmpty()) {
                                            strokes = strokes + (brushColor to currentStroke)
                                            currentStroke = emptyList()
                                        }
                                    }
                                )
                            }
                    ) {
                        (strokes + (brushColor to currentStroke)).forEach { (color, pts) ->
                            if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(path, color = color, style = Stroke(width = 6f, cap = StrokeCap.Round))
                            }
                        }
                    }
                }
            }
        }
    }
}
