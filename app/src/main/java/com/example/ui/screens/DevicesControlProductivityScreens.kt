package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.KeyEvent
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.ArfinCloudViewModel
import com.example.firebase.CloudTask
import com.example.firebase.CloudUiState
import com.example.service.ArfinAccessibilityService
import com.example.viewmodel.ArfinWorkspaceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinPhoneControlScreen(
    viewModel: ArfinWorkspaceViewModel,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val notifConnected by viewModel.isNotificationListenerConnected.collectAsStateWithLifecycle()
    val accConnected by ArfinAccessibilityService.isConnected.collectAsStateWithLifecycle()
    val toast by viewModel.deviceStatusToast.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) } // 0=Controls & Apps, 1=Calls/SMS/WA, 2=Media & Notifs
    var torchOn by remember { mutableStateOf(viewModel.phoneControl.isTorchOn) }
    var mediaVol by remember { mutableIntStateOf(viewModel.phoneControl.getMediaVolumePercent()) }
    var brightness by remember { mutableIntStateOf(viewModel.phoneControl.getBrightnessPercent()) }
    var appFilter by remember { mutableStateOf("") }

    var contactQuery by remember { mutableStateOf("") }
    var targetNumber by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }
    var ytQuery by remember { mutableStateOf("") }
    var replyTextMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val contactsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.searchContacts(contactQuery)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Phone Control, Calls & Media") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("phone_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        TabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Controls") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Calls & WA") })
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Media & Notifs") })
        }

        toast?.let { msg ->
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(msg, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.clearDeviceToast() }) { Text("OK") }
                }
            }
        }

        when (activeTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val res = viewModel.phoneControl.toggleFlashlight()
                                res.onSuccess { torchOn = it }
                            },
                            modifier = Modifier.weight(1f).testTag("phone_flashlight_toggle")
                        ) {
                            Icon(if (torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (torchOn) "Flash ON" else "Flash OFF")
                        }
                        OutlinedButton(
                            onClick = { viewModel.phoneControl.openAndroidSettings() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.SettingsApplications, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Android Settings")
                        }
                    }
                }
                item {
                    Text("Media Volume: $mediaVol%", style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = mediaVol.toFloat(),
                        onValueChange = {
                            mediaVol = it.toInt()
                            viewModel.phoneControl.setMediaVolumePercent(mediaVol)
                        },
                        valueRange = 0f..100f
                    )
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Screen Brightness: $brightness%", style = MaterialTheme.typography.titleMedium)
                        if (!viewModel.phoneControl.canWriteSystemSettings()) {
                            TextButton(onClick = { viewModel.phoneControl.openWriteSettingsPermission() }) {
                                Text("Grant Write Settings")
                            }
                        }
                    }
                    Slider(
                        value = brightness.toFloat(),
                        onValueChange = {
                            brightness = it.toInt()
                            viewModel.phoneControl.setBrightnessPercent(brightness)
                        },
                        valueRange = 5f..100f
                    )
                }
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Accessibility Screen Control: ${if (accConnected) "Connected" else "Off"}", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { viewModel.phoneControl.openAccessibilitySettings() }) { Text("Configure") }
                            }
                            if (accConnected) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { ArfinAccessibilityService.instance?.performScrollDown() }, modifier = Modifier.weight(1f)) { Text("Scroll Down") }
                                    OutlinedButton(onClick = { ArfinAccessibilityService.instance?.navigateHome() }, modifier = Modifier.weight(1f)) { Text("Home") }
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = appFilter,
                        onValueChange = { appFilter = it },
                        label = { Text("Launch Installed App (${apps.size} available)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("phone_app_search")
                    )
                }
                val filteredApps = apps.filter { appFilter.isBlank() || it.appName.contains(appFilter, ignoreCase = true) }.take(24)
                items(filteredApps, key = { it.packageName }) { app ->
                    Surface(
                        onClick = { viewModel.phoneControl.launchAppByNameOrPackage(app.packageName) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(app.appName, style = MaterialTheme.typography.titleMedium)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Default.Launch, contentDescription = "Launch ${app.appName}")
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = contactQuery,
                            onValueChange = { contactQuery = it },
                            label = { Text("Search Contacts") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("contacts_search_input")
                        )
                        Button(
                            onClick = {
                                val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                                if (ok) viewModel.searchContacts(contactQuery)
                                else contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                            },
                            modifier = Modifier.heightIn(min = 56.dp).testTag("contacts_search_button")
                        ) {
                            Text("Search")
                        }
                    }
                }
                items(contacts) { c ->
                    Surface(
                        onClick = { targetNumber = c.phoneNumber },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(c.name, style = MaterialTheme.typography.titleMedium)
                                Text(c.phoneNumber, style = MaterialTheme.typography.labelSmall)
                            }
                            Text("Select", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = targetNumber,
                        onValueChange = { targetNumber = it },
                        label = { Text("Phone Number (e.g. +8801...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("phone_target_number_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = messageBody,
                        onValueChange = { messageBody = it },
                        label = { Text("SMS / WhatsApp Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("phone_message_body_input")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { if (targetNumber.isNotBlank()) viewModel.phoneControl.initiatePhoneCall(targetNumber) },
                            modifier = Modifier.weight(1f).testTag("phone_dial_button")
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call")
                        }
                        OutlinedButton(
                            onClick = { if (targetNumber.isNotBlank()) viewModel.phoneControl.prepareSms(targetNumber, messageBody) },
                            modifier = Modifier.weight(1f).testTag("phone_sms_button")
                        ) {
                            Icon(Icons.Default.Sms, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Prepare SMS")
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.phoneControl.openWhatsAppMessage(targetNumber, messageBody, business = false) },
                            modifier = Modifier.weight(1f).testTag("phone_whatsapp_button")
                        ) {
                            Text("WhatsApp")
                        }
                        OutlinedButton(
                            onClick = { viewModel.phoneControl.openWhatsAppMessage(targetNumber, messageBody, business = true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("WA Business")
                        }
                    }
                }
            }

            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Media & YouTube Controls", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.phoneControl.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
                        }
                        Button(onClick = { viewModel.phoneControl.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play/Pause")
                        }
                        OutlinedButton(onClick = { viewModel.phoneControl.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next")
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ytQuery,
                            onValueChange = { ytQuery = it },
                            label = { Text("Search YouTube / Music") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { if (ytQuery.isNotBlank()) viewModel.phoneControl.searchYouTube(ytQuery) }, modifier = Modifier.heightIn(min = 56.dp)) {
                            Text("YouTube")
                        }
                    }
                }
                item {
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications (${notifications.size})", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { viewModel.phoneControl.openNotificationListenerSettings() }) {
                            Text(if (notifConnected) "Listener Active" else "Enable Access")
                        }
                    }
                }
                items(notifications, key = { it.key }) { notif ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${notif.appName} • ${notif.title}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onSpeakText("${notif.appName} notification from ${notif.title}: ${notif.text}") }) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = "Read notification aloud")
                                }
                            }
                            Text(notif.text, style = MaterialTheme.typography.bodyMedium)
                            if (notif.canReply) {
                                val draft = replyTextMap[notif.key].orEmpty()
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { replyTextMap = replyTextMap + (notif.key to it) },
                                        label = { Text("Approved reply...") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = { viewModel.replyToNotification(notif.key, draft) }) {
                                        Text("Send")
                                    }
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
fun ArfinDevicesHubScreen(
    viewModel: ArfinWorkspaceViewModel,
    onBack: () -> Unit
) {
    val pcDevices by viewModel.pcDevices.collectAsStateWithLifecycle()
    val smartDevices by viewModel.smartDevices.collectAsStateWithLifecycle()
    val toast by viewModel.deviceStatusToast.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) } // 0=PC Link, 1=Smart Home
    var pcName by remember { mutableStateOf("My Workstation") }
    var pcHost by remember { mutableStateOf("192.168.1.100") }
    var pcPort by remember { mutableStateOf("8765") }
    var pcCode by remember { mutableStateOf("ARFIN-4821") }
    var pcTaskCmd by remember { mutableStateOf("") }

    var smartName by remember { mutableStateOf("") }
    var smartType by remember { mutableStateOf("light") }
    var smartRoom by remember { mutableStateOf("Living Room") }
    var smartOnUrl by remember { mutableStateOf("") }
    var smartOffUrl by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("PC Link & Smart Home") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("devices_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        TabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("PC Link") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Smart Home") })
        }

        toast?.let { msg ->
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(msg, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.clearDeviceToast() }) { Text("OK") }
                }
            }
        }

        when (activeTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Pair Android to PC Companion (LAN HTTP Bridge)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = pcName, onValueChange = { pcName = it }, label = { Text("PC Name") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pcHost, onValueChange = { pcHost = it }, label = { Text("PC IP / Host") }, modifier = Modifier.weight(2f))
                        OutlinedTextField(value = pcPort, onValueChange = { pcPort = it }, label = { Text("Port") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = pcCode, onValueChange = { pcCode = it }, label = { Text("Pairing Code") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.pairPcDevice(pcName, pcHost, pcPort.toIntOrNull() ?: 8765, pcCode) },
                        modifier = Modifier.fillMaxWidth().testTag("pclink_pair_button")
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pair & Ping PC")
                    }
                }

                items(pcDevices, key = { it.id }) { pc ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${pc.deviceName} (${pc.hostAddress}:${pc.port})", style = MaterialTheme.typography.titleMedium)
                                Text(if (pc.isConnected) "Online" else "Offline", color = if (pc.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            }
                            Text("Status: ${pc.lastTaskStatus}", style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = pcTaskCmd, onValueChange = { pcTaskCmd = it }, label = { Text("Send task to PC") }, singleLine = true, modifier = Modifier.weight(1f))
                                Button(onClick = { viewModel.sendTaskToPc(pc, pcTaskCmd) }, modifier = Modifier.heightIn(min = 56.dp)) { Text("Send") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.pingPcDevice(pc) }, modifier = Modifier.weight(1f)) { Text("Ping") }
                                OutlinedButton(onClick = { viewModel.disconnectPcDevice(pc) }, modifier = Modifier.weight(1f)) { Text("Disconnect") }
                                IconButton(onClick = { viewModel.deletePcDevice(pc.id) }) { Icon(Icons.Default.DeleteOutline, contentDescription = "Remove PC") }
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Add Smart Light, Fan, or Plug", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("light", "fan", "plug")) { t ->
                            FilterChip(selected = smartType == t, onClick = { smartType = t }, label = { Text(t.uppercase()) })
                        }
                    }
                    OutlinedTextField(value = smartName, onValueChange = { smartName = it }, label = { Text("Device Name (e.g. Desk Lamp)") }, modifier = Modifier.fillMaxWidth().testTag("smarthome_name_input"))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = smartRoom, onValueChange = { smartRoom = it }, label = { Text("Room") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = smartOnUrl, onValueChange = { smartOnUrl = it }, label = { Text("Webhook ON URL (optional Home Assistant / ESPHome)") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = smartOffUrl, onValueChange = { smartOffUrl = it }, label = { Text("Webhook OFF URL (optional)") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            viewModel.addSmartDevice(smartName, smartType, smartRoom, smartOnUrl, smartOffUrl)
                            smartName = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("smarthome_add_button")
                    ) {
                        Text("Add Smart Device")
                    }
                }

                items(smartDevices, key = { it.id }) { dev ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${dev.name} (${dev.deviceType})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${dev.room} • ${if (dev.isLocalWebhookConfigured) "Webhook Connected" else "Local State"}", style = MaterialTheme.typography.labelSmall)
                                }
                                Switch(checked = dev.isOn, onCheckedChange = { viewModel.toggleSmartDevice(dev) })
                            }
                            Text("Level: ${dev.levelPercent}%", style = MaterialTheme.typography.bodyMedium)
                            Slider(value = dev.levelPercent.toFloat(), onValueChange = { viewModel.updateSmartDeviceLevel(dev, it.toInt()) }, valueRange = 0f..100f)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinProductivityScreen(
    viewModel: ArfinWorkspaceViewModel,
    cloudViewModel: ArfinCloudViewModel? = null,
    onBack: () -> Unit
) {
    val items by viewModel.productivityItems.collectAsStateWithLifecycle()
    val cloudState by (cloudViewModel?.tasksState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<CloudUiState<List<CloudTask>>>(CloudUiState.Success(emptyList())) })
    val cloudNotice by (cloudViewModel?.cloudNotice?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<String?>(null) })
    var title by remember { mutableStateOf("") }
    var timeLabel by remember { mutableStateOf("08:00") }
    var selectedKind by remember { mutableStateOf("Task") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Productivity, Alarms & Calendar") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("productivity_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            cloudNotice?.let { notice ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.phoneControl.setSystemAlarm(8, 0, title.ifBlank { "ARFIN Alarm" }) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Alarm, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("System Alarm")
                    }
                    Button(onClick = { viewModel.phoneControl.setSystemTimer(1500, title.ifBlank { "ARFIN Focus Timer" }) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Timer, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("25m Timer")
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        viewModel.phoneControl.addCalendarEvent(
                            title.ifBlank { "ARFIN Focus Session" },
                            "Scheduled via ARFIN AI Planner",
                            System.currentTimeMillis() + 3_600_000L
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create Android Calendar Event")
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Task", "Reminder", "Schedule")) { k ->
                        FilterChip(selected = selectedKind == k, onClick = { selectedKind = k }, label = { Text(k) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task / Reminder Title") }, modifier = Modifier.fillMaxWidth().testTag("productivity_title_input"))
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("Time / Due") }, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            val cleanTitle = title.trim()
                            viewModel.addProductivityItem(title, selectedKind, timeLabel)
                            if (cleanTitle.isNotEmpty()) {
                                cloudViewModel?.addTask(cleanTitle, selectedKind, timeLabel)
                            }
                            title = ""
                        },
                        modifier = Modifier.heightIn(min = 56.dp).testTag("productivity_add_button")
                    ) { Text("Add") }
                }
            }

            items(items, key = { it.id }) { item ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = item.isCompleted, onCheckedChange = { viewModel.toggleProductivityDone(item) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text("${item.kind} • ${item.timeLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { viewModel.deleteProductivityItem(item.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete item")
                        }
                    }
                }
            }

            if (cloudViewModel != null) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Firebase Cloud Tasks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                when (val st = cloudState) {
                    is CloudUiState.Loading -> item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Syncing tasks with Firebase...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is CloudUiState.Error -> item {
                        Text(st.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                    is CloudUiState.Success -> {
                        if (st.data.isEmpty()) {
                            item {
                                Text(
                                    "No cloud tasks synced yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(st.data, key = { "cloud_task_${it.id}" }) { task ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth().testTag("cloud_task_card_${task.id}")
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = task.completed, onCheckedChange = { cloudViewModel.toggleTask(task) })
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(task.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${task.kind}${if (task.timeLabel.isNotBlank()) " • ${task.timeLabel}" else ""} • Cloud",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { cloudViewModel.deleteTask(task.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete cloud task")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
