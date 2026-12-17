package com.example.viewmodel

import android.app.Application
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ArfinAiEngine
import com.example.ai.WhiteboardLesson
import com.example.ai.formatAiErrorMessage
import com.example.catalog.ArfinToolItem
import com.example.coding.CodingStudioBridge
import com.example.coding.GitHubRepoSummary
import com.example.coding.VercelDeploymentResult
import com.example.control.ContactMatch
import com.example.control.InstalledAppInfo
import com.example.control.PhoneControlEngine
import com.example.core.MarketAndTerminalEngine
import com.example.core.MarketSnapshot
import com.example.core.SecureCredentialStore
import com.example.data.local.*
import com.example.data.repository.ArfinRepository
import com.example.devices.DeviceBridgeEngine
import com.example.files.DocumentManagerEngine
import com.example.files.LocalDocumentItem
import com.example.research.WebResearchEngine
import com.example.service.ArfinAccessibilityService
import com.example.service.ArfinAgentService
import com.example.service.ArfinNotificationListenerService
import com.example.service.CapturedNotification
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "ArfinWorkspaceVM"

sealed interface StudyUiState {
    data object Idle : StudyUiState
    data object Loading : StudyUiState
    data class Success(val lesson: WhiteboardLesson) : StudyUiState
    data class Error(val message: String) : StudyUiState
}

class ArfinWorkspaceViewModel(application: Application) : AndroidViewModel(application) {

    private val db = ArfinDatabase.getInstance(application)
    val settingsStore = SettingsDataStore(application)
    val credentialStore = SecureCredentialStore(application)
    val repository = ArfinRepository(db, settingsStore, credentialStore)

    private val aiEngine = ArfinAiEngine()
    private val researchEngine = WebResearchEngine()
    val documentEngine = DocumentManagerEngine(application)
    val codingBridge = CodingStudioBridge()
    val phoneControl = PhoneControlEngine(application)
    val deviceBridge = DeviceBridgeEngine()
    val marketAndTerminalEngine = MarketAndTerminalEngine()

    val settings: StateFlow<ArfinSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ArfinSettings())

    // Coding Studio
    private val _codingLanguage = MutableStateFlow("HTML/CSS/JS")
    val codingLanguage: StateFlow<String> = _codingLanguage.asStateFlow()

    private val _generatedHtml = MutableStateFlow(
        """<!DOCTYPE html>
<html>
<head><meta name="viewport" content="width=device-width,initial-scale=1"/>
<style>body{margin:0;min-height:100vh;display:grid;place-items:center;background:#060A14;color:#E2E8F0;font-family:sans-serif}
.card{padding:28px;border-radius:20px;background:rgba(15,23,42,.8);border:1px solid rgba(0,229,255,.35);text-align:center}
h1{color:#00E5FF;margin:0 0 8px}</style></head>
<body><div class="card"><h1>ARFIN Web Preview</h1><p>Ask ARFIN to generate a website, Python script, or Android screen.</p></div></body></html>"""
    )
    val generatedHtml: StateFlow<String> = _generatedHtml.asStateFlow()

    private val _generatedCodeOutput = MutableStateFlow("")
    val generatedCodeOutput: StateFlow<String> = _generatedCodeOutput.asStateFlow()

    private val _isCodingBusy = MutableStateFlow(false)
    val isCodingBusy: StateFlow<Boolean> = _isCodingBusy.asStateFlow()

    private val _codingStatusMessage = MutableStateFlow<String?>(null)
    val codingStatusMessage: StateFlow<String?> = _codingStatusMessage.asStateFlow()

    private val _githubRepos = MutableStateFlow<List<GitHubRepoSummary>>(emptyList())
    val githubRepos: StateFlow<List<GitHubRepoSummary>> = _githubRepos.asStateFlow()

    private val _vercelResult = MutableStateFlow<VercelDeploymentResult?>(null)
    val vercelResult: StateFlow<VercelDeploymentResult?> = _vercelResult.asStateFlow()

    // Documents
    private val _docSearchQuery = MutableStateFlow("")
    val docSearchQuery: StateFlow<String> = _docSearchQuery.asStateFlow()

    private val _documents = MutableStateFlow<List<LocalDocumentItem>>(emptyList())
    val documents: StateFlow<List<LocalDocumentItem>> = _documents.asStateFlow()

    private val _docStatus = MutableStateFlow<String?>(null)
    val docStatus: StateFlow<String?> = _docStatus.asStateFlow()

    // Study Mode
    private val _studyUiState = MutableStateFlow<StudyUiState>(StudyUiState.Idle)
    val studyUiState: StateFlow<StudyUiState> = _studyUiState.asStateFlow()

    // Agent Mode
    val agentTasks: StateFlow<List<AgentTaskEntity>> = repository.agentTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private var activeAgentJob: Job? = null

    // Macros
    val macros: StateFlow<List<MacroEntity>> = repository.macros
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val macroHistory: StateFlow<List<MacroHistoryEntity>> = repository.macroHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Memory
    private val _memoryQuery = MutableStateFlow("")
    val memoryQuery: StateFlow<String> = _memoryQuery.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val memories: StateFlow<List<MemoryFactEntity>> = _memoryQuery
        .flatMapLatest { repository.searchMemories(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Phone, Contacts, Notifications, Devices, Productivity
    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactMatch>>(emptyList())
    val contacts: StateFlow<List<ContactMatch>> = _contacts.asStateFlow()

    val notifications: StateFlow<List<CapturedNotification>> = ArfinNotificationListenerService.notifications
    val isNotificationListenerConnected: StateFlow<Boolean> = ArfinNotificationListenerService.isConnected

    val smartDevices: StateFlow<List<SmartDeviceEntity>> = repository.smartDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val pcDevices: StateFlow<List<PcDeviceEntity>> = repository.pcDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val productivityItems: StateFlow<List<ReminderTaskEntity>> = repository.productivityItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val voiceProfiles: StateFlow<List<VoiceProfileEntity>> = repository.voiceProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val errorLogs: StateFlow<List<ErrorLogEntity>> = repository.errorLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val journalEntries: StateFlow<List<JournalEntryEntity>> = repository.journalEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val savedPhotos: StateFlow<List<SavedPhotoEntity>> = repository.savedPhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val generatedImages: StateFlow<List<GeneratedImageEntity>> = repository.generatedImages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _deviceStatusToast = MutableStateFlow<String?>(null)
    val deviceStatusToast: StateFlow<String?> = _deviceStatusToast.asStateFlow()

    // 360+ Tools Runner & Marketing Studio
    private val _toolOutput = MutableStateFlow("")
    val toolOutput: StateFlow<String> = _toolOutput.asStateFlow()
    private val _isToolBusy = MutableStateFlow(false)
    val isToolBusy: StateFlow<Boolean> = _isToolBusy.asStateFlow()
    private val _toolError = MutableStateFlow<String?>(null)
    val toolError: StateFlow<String?> = _toolError.asStateFlow()
    private var toolJob: Job? = null

    // Markets
    private val _marketSnapshot = MutableStateFlow<MarketSnapshot?>(null)
    val marketSnapshot: StateFlow<MarketSnapshot?> = _marketSnapshot.asStateFlow()
    private val _isMarketsLoading = MutableStateFlow(false)
    val isMarketsLoading: StateFlow<Boolean> = _isMarketsLoading.asStateFlow()
    private val _marketBrief = MutableStateFlow("")
    val marketBrief: StateFlow<String> = _marketBrief.asStateFlow()

    // Terminal
    private val _terminalLines = MutableStateFlow(
        listOf(
            "ARFIN Android Local Shell v2.0",
            "Type 'help' for safe commands or use Dev Toolbox below."
        )
    )
    val terminalLines: StateFlow<List<String>> = _terminalLines.asStateFlow()

    // Journal & Photos & Games AI
    private val _isJournalBusy = MutableStateFlow(false)
    val isJournalBusy: StateFlow<Boolean> = _isJournalBusy.asStateFlow()
    private val _photoAnalyzingId = MutableStateFlow<Long?>(null)
    val photoAnalyzingId: StateFlow<Long?> = _photoAnalyzingId.asStateFlow()
    private val _gameAiOutput = MutableStateFlow("")
    val gameAiOutput: StateFlow<String> = _gameAiOutput.asStateFlow()
    private val _isGameAiBusy = MutableStateFlow(false)
    val isGameAiBusy: StateFlow<Boolean> = _isGameAiBusy.asStateFlow()

    init {
        refreshDocuments()
        refreshInstalledApps()
        refreshMarkets()
    }

    fun clearDeviceToast() {
        _deviceStatusToast.value = null
    }

    // Coding Studio
    fun setCodingLanguage(lang: String) {
        _codingLanguage.value = lang
    }

    fun generateCode(prompt: String, taskMode: String = "Generate") {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _isCodingBusy.value = true
            _codingStatusMessage.value = null
            try {
                val lang = _codingLanguage.value
                val fullPrompt = when (taskMode) {
                    "Debug" -> "Debug and fix errors in this $lang code/issue, explaining each fix clearly and providing corrected code:\n$prompt"
                    "Explain" -> "Explain step-by-step how this $lang code works:\n$prompt"
                    else -> if (lang == "HTML/CSS/JS") {
                        "Build a complete, responsive, self-contained single-file HTML5 website (with embedded <style> CSS and <script> JS) for: $prompt. Return valid HTML inside a ```html block plus brief architecture notes."
                    } else {
                        "Write clean, production-quality $lang code for: $prompt. Include explanations and usage instructions."
                    }
                }
                val sb = StringBuilder()
                aiEngine.streamChat(fullPrompt, emptyList(), settings.value, emptyList()).collect {
                    sb.clear()
                    sb.append(it)
                    _generatedCodeOutput.value = it
                }
                val finalOut = sb.toString()
                if (lang == "HTML/CSS/JS") {
                    val htmlMatch = Regex("```html\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE).find(finalOut)
                    val extracted = htmlMatch?.groupValues?.getOrNull(1)?.trim()
                        ?: if (finalOut.contains("<html", ignoreCase = true)) finalOut else ""
                    if (extracted.isNotBlank()) _generatedHtml.value = extracted
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val formatted = formatAiErrorMessage(e)
                Log.e(TAG, "Code generation failed: $formatted", e)
                _codingStatusMessage.value = formatted
            } finally {
                _isCodingBusy.value = false
            }
        }
    }

    fun loadGitHubRepos() {
        viewModelScope.launch {
            _isCodingBusy.value = true
            _codingStatusMessage.value = null
            runCatching {
                val token = credentialStore.getSecret(SecureCredentialStore.KEY_GITHUB_TOKEN)
                codingBridge.fetchUserRepos(token)
            }.onSuccess {
                _githubRepos.value = it
                _codingStatusMessage.value = "Loaded ${it.size} GitHub repositories."
            }.onFailure {
                _codingStatusMessage.value = it.message
            }
            _isCodingBusy.value = false
        }
    }

    fun pushToGitHub(repoFullName: String, filePath: String) {
        viewModelScope.launch {
            _isCodingBusy.value = true
            runCatching {
                val token = credentialStore.getSecret(SecureCredentialStore.KEY_GITHUB_TOKEN)
                val content = if (_codingLanguage.value == "HTML/CSS/JS") _generatedHtml.value else _generatedCodeOutput.value
                codingBridge.pushFileToGitHub(token, repoFullName, filePath, content)
            }.onSuccess { url ->
                _codingStatusMessage.value = "Pushed to GitHub: $url"
            }.onFailure {
                _codingStatusMessage.value = it.message
            }
            _isCodingBusy.value = false
        }
    }

    fun deployToVercel(projectName: String) {
        viewModelScope.launch {
            _isCodingBusy.value = true
            runCatching {
                val token = credentialStore.getSecret(SecureCredentialStore.KEY_VERCEL_TOKEN)
                codingBridge.deployHtmlToVercel(token, projectName, _generatedHtml.value)
            }.onSuccess { res ->
                _vercelResult.value = res
                _codingStatusMessage.value = "Vercel deployment ${res.state}: ${res.url}"
            }.onFailure {
                _codingStatusMessage.value = it.message
            }
            _isCodingBusy.value = false
        }
    }

    fun exportCodingProjectZip(projectName: String) {
        viewModelScope.launch {
            val files = mutableMapOf<String, String>()
            if (_codingLanguage.value == "HTML/CSS/JS") {
                files["index.html"] = _generatedHtml.value
            } else {
                val ext = when (_codingLanguage.value) {
                    "Python" -> "main.py"
                    "Kotlin / Android" -> "ArfinFeature.kt"
                    else -> "output.txt"
                }
                files[ext] = _generatedCodeOutput.value.ifBlank { "// Generated by ARFIN AI" }
            }
            files["README.md"] = "# $projectName\nGenerated by ARFIN AI Coding Lab."
            val item = documentEngine.createZipBundle(projectName.ifBlank { "arfin_project" }, files)
            refreshDocuments()
            documentEngine.shareFile(File(item.path), "application/zip")
            _codingStatusMessage.value = "Exported ${item.name}"
        }
    }

    // Documents
    fun setDocSearchQuery(q: String) {
        _docSearchQuery.value = q
        refreshDocuments()
    }

    fun refreshDocuments() {
        viewModelScope.launch {
            _documents.value = documentEngine.listDocuments(_docSearchQuery.value)
        }
    }

    fun createDocument(format: String, title: String, content: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            _docStatus.value = "Creating $format..."
            runCatching {
                when (format) {
                    "PDF" -> documentEngine.createPdf(title, content)
                    "DOCX" -> documentEngine.createDocx(title, content)
                    "XLSX" -> {
                        val rows = content.lines().filter { it.isNotBlank() }.map { line ->
                            line.split(",", "|", "\t").map { it.trim() }
                        }.ifEmpty { listOf(listOf("Item", "Notes"), listOf(title, content)) }
                        documentEngine.createXlsx(title, rows)
                    }
                    "PPTX" -> {
                        val slides = content.split("\n\n").mapIndexed { idx, block ->
                            val lines = block.lines()
                            (lines.firstOrNull() ?: "Slide ${idx + 1}") to lines.drop(1).joinToString("\n").ifBlank { block }
                        }
                        documentEngine.createPptx(title, slides)
                    }
                    else -> documentEngine.createPdf(title, content)
                }
            }.onSuccess { item ->
                _docStatus.value = "Created ${item.name} (${item.sizeBytes} bytes)"
                refreshDocuments()
            }.onFailure {
                _docStatus.value = "Failed: ${it.localizedMessage}"
            }
        }
    }

    fun analyzeDocumentUri(uri: Uri) {
        viewModelScope.launch {
            _docStatus.value = "Analyzing document with ARFIN AI..."
            try {
                val mime = getApplication<Application>().contentResolver.getType(uri).orEmpty()
                val summary = if (mime.contains("pdf")) {
                    val bmp = documentEngine.renderPdfFirstPage(uri)
                        ?: throw IllegalStateException("Unable to render PDF page.")
                    aiEngine.analyzeImage(bmp, "Extract the key text and provide a clear summary of this PDF page.", settings.value, emptyList())
                } else {
                    val text = documentEngine.readUriText(uri).take(12000)
                    if (text.isBlank()) throw IllegalStateException("Document has no readable UTF-8 text.")
                    val sb = StringBuilder()
                    aiEngine.streamChat("Summarize and extract action items from this document:\n\n$text", emptyList(), settings.value, emptyList())
                        .collect { sb.clear(); sb.append(it) }
                    sb.toString()
                }
                _docStatus.value = summary
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val formatted = formatAiErrorMessage(e)
                Log.e(TAG, "Document analysis failed: $formatted", e)
                _docStatus.value = "Analysis failed: $formatted"
            }
        }
    }

    fun deleteDocument(item: LocalDocumentItem) {
        documentEngine.deleteDocument(item.path)
        refreshDocuments()
    }

    // Study Mode & Whiteboard
    fun generateStudyLesson(topic: String) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _studyUiState.value = StudyUiState.Loading
            try {
                val lesson = aiEngine.generateStudyLesson(topic, settings.value)
                _studyUiState.value = StudyUiState.Success(lesson)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val formatted = formatAiErrorMessage(e)
                Log.e(TAG, "Study lesson generation failed: $formatted", e)
                _studyUiState.value = StudyUiState.Error(formatted)
            }
        }
    }

    // Agent Mode
    fun createAndPlanAgentTask(goal: String) {
        if (goal.isBlank()) return
        viewModelScope.launch {
            val taskId = repository.insertAgentTask(
                AgentTaskEntity(goal = goal, status = "Planning", stepsDelimited = "", progressPercent = 10)
            )
            try {
                val plan = aiEngine.planAgentTask(goal, settings.value)
                val formattedSteps = plan.steps.joinToString("\n") { "[${it.tool}] ${it.title}: ${it.detail}" }
                val needsApproval = settings.value.agentRequireApproval
                val initialStatus = if (needsApproval) "Awaiting Approval" else "Running"
                val task = AgentTaskEntity(
                    id = taskId,
                    goal = goal,
                    status = initialStatus,
                    stepsDelimited = formattedSteps,
                    progressPercent = 20,
                    logOutput = "Plan summary: ${plan.summary}"
                )
                repository.updateAgentTask(task)
                if (!needsApproval) {
                    executeAgentTask(task)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val formatted = formatAiErrorMessage(e)
                Log.e(TAG, "Agent planning failed: $formatted", e)
                repository.updateAgentTask(
                    AgentTaskEntity(
                        id = taskId,
                        goal = goal,
                        status = "Failed",
                        stepsDelimited = "",
                        progressPercent = 0,
                        logOutput = formatted
                    )
                )
            }
        }
    }

    fun executeAgentTask(task: AgentTaskEntity) {
        activeAgentJob?.cancel()
        activeAgentJob = viewModelScope.launch {
            val app = getApplication<Application>()
            val steps = task.stepsDelimited.lines().filter { it.isNotBlank() }
            val log = StringBuilder(task.logOutput)
            try {
                if (settings.value.agentBackgroundTasks) {
                    ArfinAgentService.updateProgress(app, task.goal, 25)
                }
                steps.forEachIndexed { index, stepLine ->
                    val pct = 25 + (((index + 1) * 70) / steps.size.coerceAtLeast(1))
                    repository.updateAgentTask(
                        task.copy(status = "Running", currentStep = index + 1, progressPercent = pct, logOutput = log.toString())
                    )
                    if (settings.value.agentBackgroundTasks) {
                        ArfinAgentService.updateProgress(app, stepLine.take(40), pct)
                    }
                    val stepResult = when {
                        stepLine.contains("[WEB_RESEARCH]") -> {
                            val res = researchEngine.searchMultiSource(task.goal, deepMode = false)
                            "Fetched ${res.sources.size} live sources."
                        }
                        stepLine.contains("[MEMORY_SAVE]") -> {
                            repository.saveMemory(MemoryFactEntity(category = "Context", title = "Agent Goal", content = task.goal, source = "Agent Mode"))
                            "Saved goal context to local memory."
                        }
                        stepLine.contains("[DOCUMENT_CREATE]") -> {
                            val doc = documentEngine.createPdf(task.goal.take(28), "Agent Report\n\n${log}\n\nGoal: ${task.goal}")
                            refreshDocuments()
                            "Created ${doc.name}"
                        }
                        stepLine.contains("[REMINDER]") -> {
                            repository.saveProductivityItem(ReminderTaskEntity(title = task.goal, kind = "Task", timeLabel = "Agent Task"))
                            "Added task to Productivity list."
                        }
                        else -> {
                            val sb = StringBuilder()
                            aiEngine.streamChat("Execute step concisely for goal '${task.goal}': $stepLine", emptyList(), settings.value, emptyList())
                                .collect { sb.clear(); sb.append(it) }
                            sb.toString().take(320)
                        }
                    }
                    log.appendLine("\n✓ Step ${index + 1}: $stepResult")
                }
                repository.updateAgentTask(
                    task.copy(
                        status = "Completed",
                        currentStep = steps.size,
                        progressPercent = 100,
                        logOutput = log.toString(),
                        completedAt = System.currentTimeMillis()
                    )
                )
            } catch (e: CancellationException) {
                repository.updateAgentTask(task.copy(status = "Cancelled", logOutput = "$log\n✖ Cancelled by user"))
                throw e
            } catch (e: Exception) {
                val formatted = formatAiErrorMessage(e)
                Log.e(TAG, "Agent execution failed: $formatted", e)
                repository.updateAgentTask(task.copy(status = "Failed", logOutput = "$log\n⚠ Error: $formatted"))
            } finally {
                ArfinAgentService.stop(app)
            }
        }
    }

    fun cancelActiveAgentTask(task: AgentTaskEntity) {
        activeAgentJob?.cancel()
        viewModelScope.launch {
            repository.updateAgentTask(task.copy(status = "Cancelled"))
        }
    }

    // Macros
    fun saveMacro(existingId: Long = 0L, name: String, trigger: String, desc: String, steps: String, schedule: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val entity = MacroEntity(
                id = existingId,
                name = name.trim(),
                voiceTrigger = trigger.trim(),
                description = desc.trim(),
                stepsDelimited = steps.trim(),
                scheduleLabel = schedule.ifBlank { "Manual / Voice" }
            )
            if (existingId == 0L) repository.saveMacro(entity) else repository.updateMacro(entity)
        }
    }

    fun deleteMacro(id: Long) = viewModelScope.launch { repository.deleteMacro(id) }

    fun runMacro(macro: MacroEntity) {
        viewModelScope.launch {
            if (macro.name.contains("Study", ignoreCase = true)) {
                settingsStore.updateSettings { it.copy(personalityMode = "Calm") }
            }
            repository.recordMacroRun(macro, "Completed", "Executed ${macro.stepsDelimited.lines().count { it.isNotBlank() }} routine steps.")
            _deviceStatusToast.value = "Macro \"${macro.name}\" completed."
        }
    }

    // Memory
    fun setMemoryQuery(q: String) { _memoryQuery.value = q }
    fun saveMemory(id: Long = 0L, category: String, title: String, content: String, pinned: Boolean = false) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            val fact = MemoryFactEntity(id = id, category = category, title = title, content = content, isPinned = pinned)
            if (id == 0L) repository.saveMemory(fact) else repository.updateMemory(fact)
        }
    }
    fun deleteMemory(id: Long) = viewModelScope.launch { repository.deleteMemory(id) }
    fun clearAllMemories() = viewModelScope.launch { repository.clearAllMemories() }

    // Phone & Contacts
    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = phoneControl.listInstalledApps()
        }
    }

    fun searchContacts(query: String) {
        viewModelScope.launch {
            _contacts.value = phoneControl.searchContacts(query)
        }
    }

    fun replyToNotification(key: String, reply: String) {
        val ok = ArfinNotificationListenerService.instance?.sendApprovedReply(key, reply) ?: false
        _deviceStatusToast.value = if (ok) "Approved reply sent." else "Reply unavailable or listener disconnected."
    }

    // Smart Home
    fun addSmartDevice(name: String, type: String, room: String, onUrl: String, offUrl: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveSmartDevice(
                SmartDeviceEntity(
                    name = name.trim(),
                    deviceType = type,
                    room = room.ifBlank { "Living Room" },
                    webhookOnUrl = onUrl.trim(),
                    webhookOffUrl = offUrl.trim(),
                    isLocalWebhookConfigured = onUrl.isNotBlank()
                )
            )
        }
    }

    fun toggleSmartDevice(device: SmartDeviceEntity) {
        viewModelScope.launch {
            val nextState = !device.isOn
            if (device.webhookOnUrl.isNotBlank() || device.webhookOffUrl.isNotBlank()) {
                val token = credentialStore.getSecret(SecureCredentialStore.KEY_SMART_HOME_TOKEN)
                val res = deviceBridge.triggerSmartDeviceWebhook(device, nextState, token)
                _deviceStatusToast.value = res.getOrElse { it.message }
                if (res.isSuccess) {
                    repository.updateSmartDevice(device.copy(isOn = nextState))
                }
            } else {
                repository.updateSmartDevice(device.copy(isOn = nextState))
                _deviceStatusToast.value = "${device.name} toggled ${if (nextState) "ON" else "OFF"} (local device state — add webhook URL for hardware hub)"
            }
        }
    }

    fun updateSmartDeviceLevel(device: SmartDeviceEntity, level: Int) {
        viewModelScope.launch {
            repository.updateSmartDevice(device.copy(levelPercent = level))
        }
    }

    fun deleteSmartDevice(device: SmartDeviceEntity) = viewModelScope.launch { repository.deleteSmartDevice(device) }

    // PC Link
    fun pairPcDevice(name: String, host: String, port: Int, code: String) {
        if (name.isBlank() || host.isBlank()) return
        viewModelScope.launch {
            val device = PcDeviceEntity(deviceName = name.trim(), hostAddress = host.trim(), port = port, pairingCode = code.trim())
            val id = repository.savePcDevice(device)
            pingPcDevice(device.copy(id = id))
        }
    }

    fun pingPcDevice(device: PcDeviceEntity) {
        viewModelScope.launch {
            val token = credentialStore.getSecret(SecureCredentialStore.KEY_CUSTOM_BRIDGE_TOKEN)
            val res = deviceBridge.pingPcDevice(device, token)
            repository.updatePcDevice(
                device.copy(
                    isConnected = res.isSuccess,
                    lastSeenAt = System.currentTimeMillis(),
                    lastTaskStatus = res.getOrElse { "Offline: ${it.message}" }
                )
            )
            _deviceStatusToast.value = res.getOrElse { "PC Link unreachable: ${it.message}" }
        }
    }

    fun sendTaskToPc(device: PcDeviceEntity, command: String) {
        if (command.isBlank()) return
        viewModelScope.launch {
            val token = credentialStore.getSecret(SecureCredentialStore.KEY_CUSTOM_BRIDGE_TOKEN)
            val res = deviceBridge.sendTaskToPc(device, command, token)
            repository.updatePcDevice(
                device.copy(
                    isConnected = res.isSuccess,
                    lastTaskStatus = res.getOrElse { "Error: ${it.message}" }
                )
            )
            _deviceStatusToast.value = res.getOrElse { it.message }
        }
    }

    fun disconnectPcDevice(device: PcDeviceEntity) {
        viewModelScope.launch {
            repository.updatePcDevice(device.copy(isConnected = false, lastTaskStatus = "Disconnected"))
        }
    }

    fun deletePcDevice(id: Long) = viewModelScope.launch { repository.deletePcDevice(id) }

    // Productivity
    fun addProductivityItem(title: String, kind: String, timeLabel: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveProductivityItem(ReminderTaskEntity(title = title.trim(), kind = kind, timeLabel = timeLabel))
        }
    }

    fun toggleProductivityDone(item: ReminderTaskEntity) = viewModelScope.launch {
        repository.updateProductivityItem(item.copy(isCompleted = !item.isCompleted))
    }

    fun deleteProductivityItem(id: Long) = viewModelScope.launch { repository.deleteProductivityItem(id) }

    // Voice Guardian & Settings
    fun enrollVoiceProfile(name: String, phrase: String, energyDb: Float) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertVoiceProfile(
                VoiceProfileEntity(name = name.trim(), enrollmentPhrase = phrase, pitchMeanHz = 145f, energyDb = energyDb)
            )
            settingsStore.updateSettings { it.copy(voiceRecognitionEnabled = true) }
        }
    }

    fun deleteVoiceProfile(id: Long) = viewModelScope.launch { repository.deleteVoiceProfile(id) }

    fun clearAllHistoryAndLogs() = viewModelScope.launch {
        repository.clearAllConversations()
        repository.clearLogs()
        _deviceStatusToast.value = "Local conversation history & logs cleared."
    }

    fun exportAllDataAndShare() {
        viewModelScope.launch {
            val json = repository.exportAllDataJson()
            val doc = documentEngine.createZipBundle("arfin_backup", mapOf("arfin_export.json" to json))
            refreshDocuments()
            documentEngine.shareFile(File(doc.path), "application/zip")
        }
    }

    // 360+ Tools Runner & Direct Hardware Quick Actions
    fun clearToolOutput() {
        toolJob?.cancel()
        _toolOutput.value = ""
        _toolError.value = null
        _isToolBusy.value = false
    }

    fun runCatalogTool(tool: ArfinToolItem, userInput: String, targetLanguage: String = "Auto") {
        val cleaned = userInput.trim()
        if (cleaned.isBlank()) {
            _toolError.value = "Please enter a topic or details first."
            return
        }
        toolJob?.cancel()
        toolJob = viewModelScope.launch {
            _isToolBusy.value = true
            _toolError.value = null
            _toolOutput.value = ""
            try {
                var webContext = ""
                if (tool.requiresWebSearch) {
                    val fetch = researchEngine.searchMultiSource(cleaned, deepMode = false)
                    if (fetch.weatherSummary != null || fetch.sources.isNotEmpty()) {
                        webContext = buildString {
                            appendLine("Verified Live Web Context:")
                            fetch.weatherSummary?.let { appendLine(it) }
                            fetch.sources.take(3).forEachIndexed { idx, s ->
                                appendLine("[${idx + 1}] ${s.title} (${s.url}): ${s.snippet}")
                            }
                        }
                    }
                }
                val langDirective = when (targetLanguage) {
                    "Bengali" -> "Respond in natural, fluent Bengali (বাংলা)."
                    "Hindi" -> "Respond in natural, fluent Hindi (हिन्दी)."
                    "English" -> "Respond in clear English."
                    else -> "Reply in the user's input language (English, বাংলা, or हिन्दी)."
                }
                val baseInstruction = tool.promptTemplate.replace("{input}", cleaned)
                val fullPrompt = buildString {
                    appendLine("Tool: ${tool.title}")
                    appendLine("Language rule: $langDirective")
                    if (webContext.isNotBlank()) {
                        appendLine()
                        appendLine(webContext)
                    }
                    appendLine()
                    appendLine(baseInstruction)
                }
                val memories = repository.getTopMemories(6)
                aiEngine.streamChat(fullPrompt, emptyList(), settings.value, memories).collect { text ->
                    _toolOutput.value = text
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val formatted = formatAiErrorMessage(e)
                Log.e(TAG, "Tool execution failed (${tool.id}): $formatted", e)
                _toolError.value = formatted
            } finally {
                _isToolBusy.value = false
            }
        }
    }

    fun executeHardwareQuickAction(actionKey: String): String {
        val msg = when (actionKey) {
            "torch_on" -> phoneControl.toggleFlashlight(true).fold({ "Flashlight turned ON" }, { "Flashlight error: ${it.message}" })
            "torch_off" -> phoneControl.toggleFlashlight(false).fold({ "Flashlight turned OFF" }, { "Flashlight error: ${it.message}" })
            "vol_up" -> {
                val cur = phoneControl.getMediaVolumePercent()
                val next = (cur + 15).coerceAtMost(100)
                phoneControl.setMediaVolumePercent(next)
                "Media volume set to $next%"
            }
            "vol_down" -> {
                val cur = phoneControl.getMediaVolumePercent()
                val next = (cur - 15).coerceAtLeast(0)
                phoneControl.setMediaVolumePercent(next)
                "Media volume set to $next%"
            }
            "vol_mute" -> {
                phoneControl.setMediaVolumePercent(0)
                "Media volume muted"
            }
            "media_play_pause" -> { phoneControl.sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); "Sent Play/Pause command" }
            "media_next" -> { phoneControl.sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT); "Skipped to Next track" }
            "media_prev" -> { phoneControl.sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS); "Returned to Previous track" }
            "open_wifi" -> { phoneControl.openAndroidSettings(android.provider.Settings.ACTION_WIFI_SETTINGS); "Opened Wi-Fi settings" }
            "open_bluetooth" -> { phoneControl.openAndroidSettings(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS); "Opened Bluetooth settings" }
            "open_sound" -> { phoneControl.openAndroidSettings(android.provider.Settings.ACTION_SOUND_SETTINGS); "Opened Sound settings" }
            "open_display" -> { phoneControl.openAndroidSettings(android.provider.Settings.ACTION_DISPLAY_SETTINGS); "Opened Display settings" }
            "open_battery" -> { phoneControl.openAndroidSettings(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS); "Opened Battery settings" }
            "open_location" -> { phoneControl.openAndroidSettings(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS); "Opened Location settings" }
            "open_accessibility" -> { phoneControl.openAccessibilitySettings(); "Opened Accessibility settings" }
            "open_notif_listener" -> { phoneControl.openNotificationListenerSettings(); "Opened Notification Access" }
            "open_write_settings" -> { phoneControl.openWriteSettingsPermission(); "Opened Modify System Settings" }
            "open_dev" -> { phoneControl.openAndroidSettings(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS); "Opened Developer Options" }
            "live_wallpaper" -> { phoneControl.openLiveWallpaperPicker(); "Opened ARFIN Live Wallpaper picker" }
            "a11y_read" -> ArfinAccessibilityService.instance?.captureActiveScreenText()?.take(400)?.ifBlank { "No text captured." }
                ?: "Enable ARFIN Accessibility Service first in Settings."
            "a11y_scroll_down" -> if (ArfinAccessibilityService.instance?.performScrollDown() == true) "Scrolled down." else "Enable ARFIN Accessibility Service first."
            "a11y_scroll_up" -> if (ArfinAccessibilityService.instance?.performScrollUp() == true) "Scrolled up." else "Enable ARFIN Accessibility Service first."
            "a11y_home" -> if (ArfinAccessibilityService.instance?.navigateHome() == true) "Navigated Home." else "Enable ARFIN Accessibility Service first."
            "a11y_back" -> if (ArfinAccessibilityService.instance?.navigateBack() == true) "Navigated Back." else "Enable ARFIN Accessibility Service first."
            "a11y_notifs" -> if (ArfinAccessibilityService.instance?.openNotificationsShade() == true) "Opened Notifications." else "Enable ARFIN Accessibility Service first."
            else -> "Executed $actionKey"
        }
        _deviceStatusToast.value = msg
        return msg
    }

    // Markets Studio
    fun refreshMarkets() {
        viewModelScope.launch {
            _isMarketsLoading.value = true
            _marketSnapshot.value = marketAndTerminalEngine.fetchLiveMarkets()
            _isMarketsLoading.value = false
        }
    }

    fun generateMarketBrief(topic: String) {
        val clean = topic.trim().ifBlank { "USD to BDT, Bitcoin, and global tech equities" }
        viewModelScope.launch {
            _isMarketsLoading.value = true
            try {
                val fetch = researchEngine.searchMultiSource(clean, deepMode = false)
                val snap = _marketSnapshot.value
                val contextBlock = buildString {
                    if (snap != null && snap.cryptoTickers.isNotEmpty()) {
                        appendLine("Live Crypto Feed:")
                        snap.cryptoTickers.forEach { appendLine("- ${it.name} (${it.symbol}): $${it.priceUsd} (24h: ${String.format("%.2f", it.change24hPct)}%)") }
                    }
                    if (snap != null && snap.fxRates.isNotEmpty()) {
                        appendLine("Live USD FX Rates: BDT=${snap.fxRates["BDT"]}, INR=${snap.fxRates["INR"]}, EUR=${snap.fxRates["EUR"]}, GBP=${snap.fxRates["GBP"]}")
                    }
                    fetch.sources.take(3).forEach { appendLine("Web Source: ${it.title} (${it.url}): ${it.snippet}") }
                }
                val prompt = """
                    Provide an objective, data-grounded financial & market summary on: "$clean".
                    Include a short disclaimer that this is informational analysis, not financial advice.
                    $contextBlock
                """.trimIndent()
                aiEngine.streamChat(prompt, emptyList(), settings.value, emptyList()).collect {
                    _marketBrief.value = it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _marketBrief.value = "Market brief unavailable: ${formatAiErrorMessage(e)}"
            } finally {
                _isMarketsLoading.value = false
            }
        }
    }

    // Terminal Studio
    fun runTerminalCommand(cmd: String) {
        val clean = cmd.trim()
        if (clean.isBlank()) return
        if (clean.equals("clear", ignoreCase = true)) {
            _terminalLines.value = listOf("Terminal cleared.")
            return
        }
        viewModelScope.launch {
            val out = marketAndTerminalEngine.runSafeShellCommand(clean, getApplication<Application>().filesDir)
            _terminalLines.value = (_terminalLines.value + "$ $clean" + out.lines()).takeLast(160)
        }
    }

    fun clearTerminal() {
        _terminalLines.value = listOf("ARFIN Terminal ready. Type 'help'.")
    }

    // Meri Photos Smart Gallery (uses Play-compliant Android Photo Picker URIs copied to private gallery)
    fun importPickedPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val dir = File(app.filesDir, "arfin_photos").apply { mkdirs() }
            withContext(Dispatchers.IO) {
                uris.forEachIndexed { idx, uri ->
                    runCatching {
                        val file = File(dir, "photo_${System.currentTimeMillis()}_$idx.jpg")
                        app.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(file).use { output -> input.copyTo(output) }
                        }
                        if (file.exists() && file.length() > 0) {
                            repository.savePhoto(
                                SavedPhotoEntity(
                                    filePath = file.absolutePath,
                                    label = "Photo ${idx + 1}",
                                    aiAnalysis = ""
                                )
                            )
                        }
                    }
                }
            }
            _deviceStatusToast.value = "Added ${uris.size} photo(s) to Meri Photos."
        }
    }

    fun analyzeSavedPhoto(photo: SavedPhotoEntity, question: String) {
        viewModelScope.launch {
            _photoAnalyzingId.value = photo.id
            try {
                val bmp = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(photo.filePath) }
                    ?: throw IllegalStateException("Could not decode image file.")
                val prompt = question.ifBlank {
                    "Analyze this photo clearly: describe subjects, extract any visible text (OCR), and suggest 3 creative captions."
                }
                val result = aiEngine.analyzeImage(bmp, prompt, settings.value, emptyList())
                repository.updatePhoto(photo.copy(aiAnalysis = result))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _deviceStatusToast.value = "Vision analysis failed: ${formatAiErrorMessage(e)}"
            } finally {
                _photoAnalyzingId.value = null
            }
        }
    }

    fun deleteSavedPhoto(photo: SavedPhotoEntity) {
        viewModelScope.launch {
            runCatching { File(photo.filePath).delete() }
            repository.deletePhoto(photo.id)
        }
    }

    // Journal & Mood Tracker
    fun saveJournalEntry(mood: String, title: String, content: String, withAiReflection: Boolean) {
        if (content.isBlank()) return
        viewModelScope.launch {
            _isJournalBusy.value = true
            val cleanTitle = title.trim().ifBlank { "$mood Reflection" }
            val entryId = repository.saveJournalEntry(
                JournalEntryEntity(
                    mood = mood,
                    title = cleanTitle,
                    content = content.trim(),
                    aiReflection = if (withAiReflection) "Generating reflection..." else ""
                )
            )
            if (withAiReflection) {
                try {
                    val prompt = """
                        The user wrote a private daily journal entry feeling "$mood".
                        Title: $cleanTitle
                        Entry: ${content.trim()}
                        Respond warmly in the same language as their entry with empathetic reflection, 2 encouraging insights, and 1 gentle prompt for tomorrow.
                    """.trimIndent()
                    val sb = StringBuilder()
                    aiEngine.streamChat(prompt, emptyList(), settings.value, emptyList()).collect {
                        sb.clear()
                        sb.append(it)
                    }
                    repository.updateJournalEntry(
                        JournalEntryEntity(
                            id = entryId,
                            mood = mood,
                            title = cleanTitle,
                            content = content.trim(),
                            aiReflection = sb.toString()
                        )
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    repository.updateJournalEntry(
                        JournalEntryEntity(
                            id = entryId,
                            mood = mood,
                            title = cleanTitle,
                            content = content.trim(),
                            aiReflection = "Reflection unavailable offline: ${formatAiErrorMessage(e)}"
                        )
                    )
                }
            }
            _isJournalBusy.value = false
        }
    }

    fun deleteJournalEntry(id: Long) = viewModelScope.launch { repository.deleteJournalEntry(id) }

    // Games AI Arena
    fun runGameAiPrompt(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _isGameAiBusy.value = true
            try {
                aiEngine.streamChat(prompt, emptyList(), settings.value, emptyList()).collect {
                    _gameAiOutput.value = it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _gameAiOutput.value = "Game AI error: ${formatAiErrorMessage(e)}"
            } finally {
                _isGameAiBusy.value = false
            }
        }
    }
}
