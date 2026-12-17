package com.example.ui.screens

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.SecureCredentialStore
import com.example.service.ArfinAccessibilityService
import com.example.service.ArfinNotificationListenerService
import com.example.ui.components.ArfinAnimatedOrb
import com.example.ui.components.NeumorphicSurface
import com.example.ui.theme.ArfinEmerald
import com.example.ui.theme.MayaIceBottom
import com.example.ui.theme.MayaIceMid
import com.example.ui.theme.MayaIceTop
import com.example.ui.theme.MayaSkyBlue
import com.example.ui.theme.MayaSkyBlueEnd
import com.example.viewmodel.ArfinMainViewModel
import com.example.voice.VoiceState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ArfinOnboardingFlow(
    mainViewModel: ArfinMainViewModel,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(0) } // 0 = Welcome, 1 = Personal AI Key, 2 = Permissions Auto-Check
    var aiApiKey by remember {
        mutableStateOf(mainViewModel.credentialStore.getSecret(SecureCredentialStore.KEY_CUSTOM_GEMINI_API_KEY))
    }
    var showKeyPlain by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MayaIceTop, MayaIceMid, MayaIceBottom)))
            .systemBarsPadding()
    ) {
        when (step) {
            0 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Step 1 of 3",
                            style = MaterialTheme.typography.labelLarge,
                            color = MayaSkyBlue,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = onFinish) {
                            Text("Skip Setup")
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ArfinAnimatedOrb(
                            voiceState = VoiceState.SPEAKING,
                            rmsLevel = 0.35f,
                            size = 180.dp,
                            onClick = { step = 1 }
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "${settings.assistantName.uppercase()} AI",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MayaSkyBlue.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Made by Roni",
                                style = MaterialTheme.typography.titleSmall,
                                color = MayaSkyBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "আপনার লিঙ্গ নির্বাচন করুন (বিপরীত লিঙ্গের সুন্দর কণ্ঠে কথা বলবে):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("Male" to "ছেলে (Male)", "Female" to "মেয়ে (Female)").forEach { (gCode, gLabel) ->
                                FilterChip(
                                    selected = settings.userGender == gCode,
                                    onClick = {
                                        scope.launch { mainViewModel.settingsStore.updateSettings { it.copy(userGender = gCode) } }
                                    },
                                    label = { Text(gLabel) }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { step = 1 },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_next_step_button")
                    ) {
                        Text("শুরু করো • Get Started", fontWeight = FontWeight.Bold)
                    }
                }
            }

            1 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { step = 0 }) {
                            Icon(Icons.Default.ArrowBackIosNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back")
                        }
                        Text(
                            text = "Step 2 of 3",
                            style = MaterialTheme.typography.labelLarge,
                            color = MayaSkyBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    NeumorphicSurface(
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(MayaSkyBlue.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = MayaSkyBlue)
                                }
                                Column {
                                    Text(
                                        text = "Personal AI API Key",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "নিজের AI API Key পেস্ট করো (অথবা Skip করো)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = aiApiKey,
                                onValueChange = { aiApiKey = it },
                                label = { Text("Paste Personal AI API Key (Optional)") },
                                singleLine = true,
                                visualTransformation = if (showKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    Row {
                                        IconButton(onClick = { showKeyPlain = !showKeyPlain }) {
                                            Icon(
                                                if (showKeyPlain) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "Toggle visibility"
                                            )
                                        }
                                        IconButton(onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                                            if (clip.isNotBlank()) aiApiKey = clip
                                        }) {
                                            Icon(Icons.Default.ContentPaste, contentDescription = "Paste Key")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_gemini_key_input")
                            )

                            Surface(
                                color = ArfinEmerald.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Key না থাকলেও সমস্যা নেই — ARFIN Built-in Cloud AI সরাসরি ফ্রিতে কাজ করবে। Key পেস্ট করলে তোমার key এনক্রিপ্ট হয়ে সেভ থাকবে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                mainViewModel.saveCustomGeminiApiKey(aiApiKey)
                                step = 2
                            },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("onboarding_save_key_button")
                        ) {
                            Text(
                                if (aiApiKey.isNotBlank()) "Save API Key & Next" else "Continue with Built-in Cloud",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                mainViewModel.saveCustomGeminiApiKey("")
                                step = 2
                            },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Skip • Use Default ARFIN AI")
                        }
                    }
                }
            }

            else -> {
                ArfinPermissionsAutoCheckContent(
                    isOnboarding = true,
                    mainViewModel = mainViewModel,
                    onBack = { step = 1 },
                    onDone = onFinish
                )
            }
        }
    }
}

private data class AutoPermissionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val granted: Boolean,
    val onTap: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinPermissionsScreen(
    mainViewModel: ArfinMainViewModel,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MayaIceTop, MayaIceMid, MayaIceBottom)))
    ) {
        TopAppBar(
            title = { Text("Permissions Auto-Check") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("permissions_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )
        ArfinPermissionsAutoCheckContent(
            isOnboarding = false,
            mainViewModel = mainViewModel,
            onBack = onBack,
            onDone = onBack
        )
    }
}

@Composable
private fun ArfinPermissionsAutoCheckContent(
    isOnboarding: Boolean,
    mainViewModel: ArfinMainViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val accConnected by ArfinAccessibilityService.isConnected.collectAsStateWithLifecycle()
    val notifConnected by ArfinNotificationListenerService.isConnected.collectAsStateWithLifecycle()

    var checkTick by remember { mutableIntStateOf(0) }

    // Automatically re-check permission status on ON_RESUME and every 650ms while visible
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                checkTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(650L)
            checkTick++
        }
    }

    val singlePermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        checkTick++
    }
    val multiPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        checkTick++
    }

    val micGranted = remember(checkTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    val camGranted = remember(checkTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val contactsGranted = remember(checkTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    }
    val callGranted = remember(checkTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
    }
    val notifPostGranted = remember(checkTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }
    val overlayGranted = remember(checkTick) {
        Settings.canDrawOverlays(context)
    }

    val items = listOf(
        AutoPermissionItem(
            id = "mic",
            title = "Microphone (ভয়েস কথা বলা)",
            subtitle = "Talk live with ARFIN & Voice Add",
            icon = Icons.Default.Mic,
            granted = micGranted,
            onTap = { singlePermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        ),
        AutoPermissionItem(
            id = "camera",
            title = "Camera (Scan & Vision)",
            subtitle = "Analyze objects, text & documents",
            icon = Icons.Default.CameraAlt,
            granted = camGranted,
            onTap = { singlePermLauncher.launch(Manifest.permission.CAMERA) }
        ),
        AutoPermissionItem(
            id = "contacts",
            title = "Contacts (নাম্বার খোঁজা)",
            subtitle = "Call or message saved contacts by voice",
            icon = Icons.Default.Contacts,
            granted = contactsGranted,
            onTap = { singlePermLauncher.launch(Manifest.permission.READ_CONTACTS) }
        ),
        AutoPermissionItem(
            id = "call",
            title = "Phone Call Control",
            subtitle = "Voice-initiated phone dialing",
            icon = Icons.Default.Call,
            granted = callGranted,
            onTap = { singlePermLauncher.launch(Manifest.permission.CALL_PHONE) }
        ),
        AutoPermissionItem(
            id = "notif_post",
            title = "Notifications",
            subtitle = "Alarms, reminders & voice standby",
            icon = Icons.Default.NotificationsActive,
            granted = notifPostGranted,
            onTap = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    singlePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        ),
        AutoPermissionItem(
            id = "overlay",
            title = "Display Overlay (ভাসমান ARFIN)",
            subtitle = "অ্যাপ থেকে বের হলে স্ক্রিনের উপর ভাসবে ও কাজ করবে",
            icon = Icons.Default.Layers,
            granted = overlayGranted,
            onTap = { mainViewModel.phoneControl.openOverlayPermissionSettings() }
        ),
        AutoPermissionItem(
            id = "accessibility",
            title = "ARFIN Phone Automation",
            subtitle = "Tap to open Accessibility & auto-verify",
            icon = Icons.Default.AccessibilityNew,
            granted = accConnected,
            onTap = { mainViewModel.phoneControl.openAccessibilitySettings() }
        ),
        AutoPermissionItem(
            id = "notif_listener",
            title = "Notification Reader",
            subtitle = "Tap to enable Notification Access",
            icon = Icons.Default.MarkChatRead,
            granted = notifConnected,
            onTap = { mainViewModel.phoneControl.openNotificationListenerSettings() }
        )
    )

    val grantedCount = items.count { it.granted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isOnboarding) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Back")
                }
                Text(
                    text = "Step 3 of 3",
                    style = MaterialTheme.typography.labelLarge,
                    color = MayaSkyBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Auto-Check Summary Card
        NeumorphicSurface(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Permissions Auto-Check",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "টিপ দিলে সাথে সাথে পারমিশন অটো-চেক হয়ে সবুজ টিক দেখাবে",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArfinEmerald.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "$grantedCount / ${items.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ArfinEmerald,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { grantedCount.toFloat() / items.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp)),
                    color = ArfinEmerald,
                    trackColor = MayaSkyBlue.copy(alpha = 0.16f)
                )

                Button(
                    onClick = {
                        val toRequest = mutableListOf<String>()
                        if (!micGranted) toRequest.add(Manifest.permission.RECORD_AUDIO)
                        if (!camGranted) toRequest.add(Manifest.permission.CAMERA)
                        if (!contactsGranted) toRequest.add(Manifest.permission.READ_CONTACTS)
                        if (!callGranted) toRequest.add(Manifest.permission.CALL_PHONE)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifPostGranted) {
                            toRequest.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        if (toRequest.isNotEmpty()) {
                            multiPermLauncher.launch(toRequest.toTypedArray())
                        } else {
                            checkTick++
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("allow_all_permissions_button")
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Allow All & Auto-Check", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Scrollable Permission Checklist
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(items, key = { it.id }) { item ->
                val pillBg by animateColorAsState(
                    targetValue = if (item.granted) ArfinEmerald.copy(alpha = 0.16f) else MayaSkyBlue.copy(alpha = 0.14f),
                    label = "permBg"
                )
                NeumorphicSurface(
                    shape = RoundedCornerShape(18.dp),
                    onClick = item.onTap,
                    modifier = Modifier.fillMaxWidth().testTag("perm_row_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (item.granted) ArfinEmerald.copy(alpha = 0.15f) else MayaSkyBlue.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (item.granted) Icons.Default.CheckCircle else item.icon,
                                contentDescription = item.title,
                                tint = if (item.granted) ArfinEmerald else MayaSkyBlue
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = pillBg
                        ) {
                            Text(
                                text = if (item.granted) "✓ Allowed" else "Allow",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (item.granted) ArfinEmerald else MayaSkyBlueEnd,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onDone,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_finish_button")
        ) {
            Text(
                if (isOnboarding) "Enter ARFIN AI" else "Done",
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
