package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.ArfinEmotionEngine
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.displayArfinModelName
import com.example.data.local.displayMayaVoiceName
import com.example.service.ArfinAccessibilityService
import com.example.service.ArfinOverlayService
import com.example.ui.components.ArfinAnimatedOrb
import com.example.ui.components.NeumorphicCircleButton
import com.example.ui.components.NeumorphicSurface
import com.example.ui.components.VoiceWaveformBars
import com.example.ui.theme.ArfinAmber
import com.example.ui.theme.ArfinEmerald
import com.example.ui.theme.MayaBannerBg
import com.example.ui.theme.MayaIceBottom
import com.example.ui.theme.MayaIceMid
import com.example.ui.theme.MayaIceTop
import com.example.ui.theme.MayaOrbRose
import com.example.ui.theme.MayaPinkDot
import com.example.ui.theme.MayaRecessedBg
import com.example.ui.theme.MayaShadowDark
import com.example.ui.theme.MayaSkyBlue
import com.example.viewmodel.ArfinMainViewModel
import com.example.viewmodel.ChatUiState
import com.example.voice.VoiceState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class QuickModuleShortcut(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

val arfinModules = listOf(
    QuickModuleShortcut("tools_hub", "360+ Tools", "All 12 AI categories", Icons.Default.Apps),
    QuickModuleShortcut("markets", "Markets", "FX, Crypto & EMI", Icons.Default.TrendingUp),
    QuickModuleShortcut("marketing", "Marketing", "SEO, Ads & Reels", Icons.Default.Campaign),
    QuickModuleShortcut("photos", "Meri Photos", "Gallery & Vision", Icons.Default.PhotoLibrary),
    QuickModuleShortcut("terminal", "Terminal", "Shell & Dev Lab", Icons.Default.Terminal),
    QuickModuleShortcut("games", "Games", "2048, TTT & RPG", Icons.Default.SportsEsports),
    QuickModuleShortcut("music", "Gaane & Focus", "Ambient & Lyrics", Icons.Default.MusicNote),
    QuickModuleShortcut("journal", "Journal", "Mood & Diary AI", Icons.Default.EditNote),
    QuickModuleShortcut("voice", "Voice Live", "Two-way speech", Icons.Default.GraphicEq),
    QuickModuleShortcut("voice_clone", "Voice Add", "ভয়েস স্টুডিও", Icons.Default.RecordVoiceOver),
    QuickModuleShortcut("chat", "AI Chat", "Multilingual brain", Icons.AutoMirrored.Filled.Chat),
    QuickModuleShortcut("vision", "AI Vision", "Camera & Screen", Icons.Default.Visibility),
    QuickModuleShortcut("research", "Research", "Web & citations", Icons.Default.Public),
    QuickModuleShortcut("image_gen", "Image Art", "AI Art & Wallpaper", Icons.Default.AutoAwesome),
    QuickModuleShortcut("coding", "Code Lab", "Web, GitHub, Vercel", Icons.Default.Code),
    QuickModuleShortcut("agent", "Agent Mode", "Multi-step tasks", Icons.Default.SmartToy),
    QuickModuleShortcut("macros", "Macros", "Voice routines", Icons.Default.Bolt),
    QuickModuleShortcut("study", "Study Board", "Tutor & Canvas", Icons.Default.School),
    QuickModuleShortcut("files", "Documents", "PDF, DOCX, XLSX", Icons.Default.Description),
    QuickModuleShortcut("memory", "Memory Vault", "Long-term facts", Icons.Default.Psychology),
    QuickModuleShortcut("phone_control", "Phone Hub", "Apps, Calls, WA", Icons.Default.PhoneAndroid),
    QuickModuleShortcut("devices", "PC & Home", "Link & Smart IoT", Icons.Default.DevicesOther),
    QuickModuleShortcut("productivity", "Planner", "Alarms & Tasks", Icons.Default.EventNote),
    QuickModuleShortcut("security", "Security HUD", "Guardian & SOS", Icons.Default.Shield),
    QuickModuleShortcut("settings", "Settings", "All preferences", Icons.Default.Settings)
)

private fun readBatteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return 100
    return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf { it in 0..100 } ?: 100
}

private fun isDeviceOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val net = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

private fun dynamicGreeting(isBengali: Boolean = true): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return if (isBengali) {
        when (hour) {
            in 5..11 -> "শুভ সকাল,"
            in 12..16 -> "শুভ দুপুর,"
            in 17..20 -> "শুভ সন্ধ্যা,"
            else -> "শুভ রাত্রি,"
        }
    } else {
        when (hour) {
            in 5..11 -> "Good morning,"
            in 12..16 -> "Good afternoon,"
            in 17..21 -> "Good evening,"
            else -> "Good night,"
        }
    }
}

@Composable
fun ArfinHomeScreen(
    viewModel: ArfinMainViewModel,
    onNavigate: (String) -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceRmsLevel.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val voiceBanner by viewModel.voiceBannerMessage.collectAsStateWithLifecycle()
    val isBgServiceRunning by viewModel.isVoiceServiceRunning.collectAsStateWithLifecycle()
    val activeClonedVoice by viewModel.activeClonedVoice.collectAsStateWithLifecycle()
    val activeSpeechLabel by viewModel.activeSpeechEngineLabel.collectAsStateWithLifecycle()
    val isFallbackRecording by viewModel.isFallbackRecording.collectAsStateWithLifecycle()
    val handsFreeActive by viewModel.handsFreeEnabled.collectAsStateWithLifecycle()
    val accConnected by ArfinAccessibilityService.isConnected.collectAsStateWithLifecycle()
    val weather by viewModel.weatherSnapshot.collectAsStateWithLifecycle()

    val liveEmotion = remember(settings.emotionMood, settings.emotionScore, settings.emotionReason) {
        ArfinEmotionEngine.profileForMood(settings.emotionMood, settings.emotionScore, settings.emotionReason)
    }

    var quickPrompt by remember { mutableStateOf("") }
    var micRationale by remember { mutableStateOf<String?>(null) }
    var showAlertsDialog by remember { mutableStateOf(false) }
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micGranted = remember(resumeTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    val overlayGranted = remember(resumeTick) { Settings.canDrawOverlays(context) }

    val batteryPct = remember { readBatteryPercent(context) }
    val onlineNow = remember { isDeviceOnline(context) }
    val isLightMode = settings.themeMode != "Dark"
    val todayDay = remember { SimpleDateFormat("d", Locale.getDefault()).format(Date()) }
    val todayLabel = remember { SimpleDateFormat("EEE, MMM", Locale.getDefault()).format(Date()) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        resumeTick++
        if (granted) {
            micRationale = null
            if (settings.autoListening) viewModel.ensureHandsFreeActive()
            else viewModel.startVoiceInteraction()
        } else {
            micRationale = "Microphone permission is needed for live voice interaction."
        }
    }

    // Auto-detect speech immediately without needing to click the Voice Orb
    LaunchedEffect(settings.autoListening, micGranted, settings.onboardingCompleted) {
        if (settings.onboardingCompleted && settings.autoListening && micGranted) {
            viewModel.ensureHandsFreeActive()
        }
    }

    val triggerMic = {
        viewModel.stopVoiceInteraction()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isLightMode) {
                    Brush.verticalGradient(listOf(MayaIceTop, MayaIceMid, MayaIceBottom))
                } else {
                    Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface))
                }
            )
    ) {
        // Subtle HUD wireframe geometry backdrop behind Orb (Screenshot 1 signature)
        val lineTint = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = lineTint,
                radius = w * 0.62f,
                center = Offset(w * 0.52f, h * 0.44f),
                style = Stroke(width = 2f)
            )
            val pulsePath = Path().apply {
                moveTo(0f, h * 0.48f)
                lineTo(w * 0.22f, h * 0.44f)
                lineTo(w * 0.36f, h * 0.50f)
                lineTo(w * 0.72f, h * 0.42f)
                lineTo(w * 0.86f, h * 0.35f)
                lineTo(w, h * 0.41f)
            }
            drawPath(pulsePath, color = lineTint, style = Stroke(width = 2.2f))
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 104.dp)
        ) {
            // 1. Top Bar: Neumorphic Menu + Brand + Bell with Pink Dot
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        NeumorphicCircleButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("home_drawer_button")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Open Menu", tint = MaterialTheme.colorScheme.onBackground)
                        }
                        Text(
                            text = settings.assistantName,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Box {
                        NeumorphicCircleButton(
                            onClick = { showAlertsDialog = true },
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                Icons.Default.NotificationsNone,
                                contentDescription = "System Status & Alerts",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-2).dp, y = 2.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MayaPinkDot)
                        )
                    }
                }
            }

            // 2. Greeting + Raised Power/Energy Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = dynamicGreeting(settings.appLanguage == "Bengali"),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (settings.appLanguage == "Bengali") "বন্ধু" else "Friend",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    NeumorphicSurface(
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onNavigate("settings") },
                        modifier = Modifier.testTag("home_energy_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = ArfinAmber, modifier = Modifier.size(18.dp))
                            Column {
                                Text("$batteryPct%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Power", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 4. Centerpiece Golden Neural Constellation Orb
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ArfinAnimatedOrb(
                        voiceState = voiceState,
                        rmsLevel = rmsLevel,
                        avatarStyle = settings.avatarStyle,
                        animationsEnabled = settings.orbAnimationsEnabled,
                        size = 228.dp,
                        onClick = triggerMic
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING) {
                        VoiceWaveformBars(voiceState = voiceState, rmsLevel = rmsLevel)
                    }
                    val statusText = when {
                        isFallbackRecording -> "শুনছি... কথা বললে অটো পাঠাবে"
                        voiceState == VoiceState.LISTENING -> "অটো শুনছি... ক্লিক ছাড়াই সরাসরি কথা বলো"
                        voiceState == VoiceState.PROCESSING -> "${settings.assistantName} কাজ করছে ও উত্তর তৈরি করছে..."
                        voiceState == VoiceState.SPEAKING -> "কথা বলছি... শেষ হলে আবার শুনবো"
                        voiceState == VoiceState.SLEEPING -> "ঘুমাচ্ছি • জাগাতে বলো \"${settings.wakeWord}\""
                        micRationale != null -> micRationale!!
                        !micGranted -> "অটো কথা বলার জন্য Microphone Allow করো"
                        handsFreeActive -> "Auto Voice চালু — যেকোনো সময় কথা বলো"
                        else -> voiceBanner ?: "অটো ভয়েস চালু করতে Auto Mic অন করো বা Orb চাপো"
                    }
                    if (statusText.isNotBlank()) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            color = if (micRationale != null || voiceBanner?.contains("এরর") == true || voiceBanner?.contains("পাওয়া যায়নি") == true) {
                                MaterialTheme.colorScheme.error
                            } else MayaSkyBlue
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = overlayGranted && settings.overlayOnExitEnabled,
                                onClick = {
                                    if (!overlayGranted) {
                                        viewModel.phoneControl.openOverlayPermissionSettings()
                                    } else {
                                        ArfinOverlayService.show(context)
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(
                                        if (!overlayGranted) "ওভারলে Allow করো"
                                        else "ভাসমান ওভারলে চালু"
                                    )
                                },
                                modifier = Modifier.testTag("home_overlay_chip")
                            )
                        }
                        if (!accConnected) {
                            item {
                                AssistChip(
                                    onClick = { viewModel.phoneControl.openAccessibilitySettings() },
                                    leadingIcon = {
                                        Icon(Icons.Default.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("স্ক্রিন কন্ট্রোল Allow") },
                                    modifier = Modifier.testTag("home_accessibility_chip")
                                )
                            }
                        }
                    }
                }
            }

            // 5. Three Raised White Action Pills (Gaane, Study, Journal)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeActionPill(
                        label = "Gaane",
                        icon = Icons.Default.MusicNote,
                        onClick = { onNavigate("music") },
                        modifier = Modifier.weight(1f).testTag("home_pill_music")
                    )
                    HomeActionPill(
                        label = "Study",
                        icon = Icons.Default.MenuBook,
                        onClick = { onNavigate("study") },
                        modifier = Modifier.weight(1f).testTag("home_pill_study")
                    )
                    HomeActionPill(
                        label = "Journal",
                        icon = Icons.Default.Edit,
                        onClick = { onNavigate("journal") },
                        modifier = Modifier.weight(1f).testTag("home_pill_journal")
                    )
                }
            }

            // 6. Three Square Soft Neumorphic Info Cards (Weather, Today, Mood)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Weather Card (Live Open-Meteo)
                    NeumorphicSurface(
                        shape = RoundedCornerShape(22.dp),
                        onClick = {
                            viewModel.refreshLiveWeather()
                            onNavigate("research")
                        },
                        modifier = Modifier.weight(1f).height(126.dp).testTag("home_card_weather")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Weather", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column {
                                Text(
                                    text = weather?.let { "${it.temperatureC}°" } ?: if (onlineNow) "..." else "--°",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = weather?.condition ?: if (onlineNow) "Syncing" else "Offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(12.dp), tint = MayaSkyBlue)
                                Text(
                                    text = weather?.let { "${it.humidityPercent}%" } ?: "Live",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Today Calendar Card
                    NeumorphicSurface(
                        shape = RoundedCornerShape(22.dp),
                        onClick = { onNavigate("productivity") },
                        modifier = Modifier.weight(1f).height(126.dp).testTag("home_card_today")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Today", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column {
                                Text(
                                    text = todayDay,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = todayLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Planner",
                                style = MaterialTheme.typography.labelSmall,
                                color = MayaSkyBlue
                            )
                        }
                    }

                    // Live Dynamic Mood / Feeling Card
                    NeumorphicSurface(
                        shape = RoundedCornerShape(22.dp),
                        onClick = { viewModel.cyclePersonalityMode() },
                        modifier = Modifier.weight(1f).height(126.dp).testTag("home_card_mood")
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                            Icon(
                                Icons.Default.Favorite,
                                contentDescription = null,
                                tint = MayaOrbRose.copy(alpha = 0.25f),
                                modifier = Modifier.size(54.dp).align(Alignment.Center)
                            )
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Mood", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column {
                                    Text(
                                        text = "${liveEmotion.emoji} ${liveEmotion.bengaliLabel}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${liveEmotion.mood} (${liveEmotion.score})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Tap to change",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MayaSkyBlue
                                )
                            }
                        }
                    }
                }
            }

            // 7. Recessed Pill Ask Bar (Exact Screenshot 1 Composer)
            item {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = if (isLightMode) MayaRecessedBg else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MayaShadowDark.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("home_quick_prompt_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onNavigate("files") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = "Documents & Attach", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Box(
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (quickPrompt.isEmpty()) {
                                Text(
                                    text = if (settings.appLanguage == "Bengali") {
                                        "আরফিনকে যা খুশি বলো..."
                                    } else {
                                        "Ask ${settings.assistantName} anything..."
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = quickPrompt,
                                onValueChange = { quickPrompt = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MayaSkyBlue),
                                modifier = Modifier.fillMaxWidth().testTag("home_quick_prompt_input")
                            )
                        }

                        NeumorphicCircleButton(
                            onClick = {
                                if (quickPrompt.isNotBlank()) {
                                    val text = quickPrompt
                                    quickPrompt = ""
                                    viewModel.startNewConversation()
                                    viewModel.sendChatMessage(text)
                                    onNavigate("chat")
                                } else {
                                    onNavigate("chat")
                                }
                            },
                            size = 48.dp,
                            modifier = Modifier.testTag("home_quick_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to AI Chat", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            if (conversations.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Chats", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(
                            onClick = {
                                viewModel.startNewConversation()
                                onNavigate("chat")
                            },
                            modifier = Modifier.testTag("home_new_chat_button")
                        ) {
                            Text("+ New Chat", color = MayaSkyBlue)
                        }
                    }
                }
                items(conversations.take(3), key = { it.id }) { conv ->
                    ConversationSummaryCard(
                        conversation = conv,
                        onOpen = {
                            viewModel.selectConversation(conv.id)
                            onNavigate("chat")
                        },
                        onDelete = { viewModel.deleteConversation(conv.id) }
                    )
                }
            }
        }
    }

    if (showAlertsDialog) {
        AlertDialog(
            onDismissRequest = { showAlertsDialog = false },
            title = { Text("${settings.assistantName} HUD Status") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI Model: ${displayArfinModelName(settings.selectedModel)}")
                    Text("Voice Engine: $activeSpeechLabel")
                    Text("Wake Standby: ${if (isBgServiceRunning) "Active (\"${settings.wakeWord}\")" else "Off"}")
                    Text("Network: ${if (onlineNow) "Connected" else "Offline"} • Battery: $batteryPct%")
                }
            },
            confirmButton = {
                Button(onClick = {
                    showAlertsDialog = false
                    onNavigate("settings")
                }) { Text("Open Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showAlertsDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun HomeActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeumorphicSurface(
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = MayaSkyBlue, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun ConversationSummaryCard(
    conversation: ConversationEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().testTag("conversation_card_${conversation.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(conversation.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${displayArfinModelName(conversation.modelUsed)} • ${conversation.personalityMode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete conversation")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinChatScreen(
    viewModel: ArfinMainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val chatState by viewModel.chatUiState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val voiceBanner by viewModel.voiceBannerMessage.collectAsStateWithLifecycle()
    val chatEmotion = remember(settings.emotionMood, settings.emotionScore, settings.emotionReason) {
        ArfinEmotionEngine.profileForMood(settings.emotionMood, settings.emotionScore, settings.emotionReason)
    }

    var input by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.startVoiceInteraction()
    }

    LaunchedEffect(messages.size, chatState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("${settings.assistantName} AI Chat", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${chatEmotion.emoji} ${chatEmotion.bengaliLabel} • ${if (settings.autoSpeakReplies) "ভয়েস ON" else "Mute"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = { viewModel.setAutoSpeakReplies(!settings.autoSpeakReplies) },
                    modifier = Modifier.testTag("chat_autospeak_toggle")
                ) {
                    Icon(
                        if (settings.autoSpeakReplies) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = if (settings.autoSpeakReplies) "Auto-Speak ON" else "Auto-Speak OFF",
                        tint = if (settings.autoSpeakReplies) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = { showModelMenu = true }, modifier = Modifier.testTag("chat_model_switch_button")) {
                        Icon(Icons.Default.Memory, contentDescription = "Switch Model")
                    }
                    DropdownMenu(expanded = showModelMenu, onDismissRequest = { showModelMenu = false }) {
                        listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-4-argon").forEach { m ->
                            val label = displayArfinModelName(m)
                            DropdownMenuItem(
                                text = { Text(if (m == settings.selectedModel) "✓ $label" else label) },
                                onClick = {
                                    showModelMenu = false
                                    viewModel.updateSelectedModel(m)
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = { showHistorySheet = true }, modifier = Modifier.testTag("chat_history_button")) {
                    Icon(Icons.Default.History, contentDescription = "Conversation History")
                }
                IconButton(onClick = { viewModel.startNewConversation() }, modifier = Modifier.testTag("chat_new_button")) {
                    Icon(Icons.Default.AddComment, contentDescription = "New Chat")
                }
            }
        )

        // Language quick pills
        LazyRow(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("Bengali", "Auto-Detect", "English", "Hindi")) { lang ->
                FilterChip(
                    selected = settings.defaultResponseLanguage == lang,
                    onClick = { viewModel.updateResponseLanguage(lang) },
                    label = { Text(if (lang == "Bengali") "বাংলা (Bengali)" else lang) }
                )
            }
        }

        if (voiceState == VoiceState.SPEAKING || voiceState == VoiceState.PROCESSING || !voiceBanner.isNullOrBlank()) {
            Surface(
                color = if (voiceBanner != null && voiceState == VoiceState.IDLE && !voiceBanner!!.startsWith("শুনেছি")) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when (voiceState) {
                            VoiceState.SPEAKING -> "🔊 আরফিন কথা বলছে... (থামাতে চাপো)"
                            VoiceState.PROCESSING -> "🎙️ ভয়েস প্রস্তুত হচ্ছে..."
                            VoiceState.LISTENING -> "🎤 শুনছি... বাংলায় বলো"
                            else -> voiceBanner.orEmpty()
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    if (voiceState == VoiceState.SPEAKING || voiceState == VoiceState.LISTENING) {
                        TextButton(onClick = { viewModel.stopVoiceInteraction() }) {
                            Text("থামাও")
                        }
                    } else if (!voiceBanner.isNullOrBlank()) {
                        if (voiceBanner!!.contains("TTS", ignoreCase = true) || voiceBanner!!.contains("বাংলা ভয়েস")) {
                            TextButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }) {
                                Text("TTS সেটিংস")
                            }
                        } else {
                            TextButton(onClick = { viewModel.clearVoiceBanner() }) {
                                Text("OK")
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            if (messages.isEmpty() && chatState is ChatUiState.Idle) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("হ্যালো বন্ধু, আমি ${settings.assistantName}!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "যেকোনো কিছু বাংলায় জিজ্ঞেস করো বা কথা বলো — আমি পুরো ফিলিংস নিয়ে লিখে ও মুখে উত্তর দেবো।",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(onClick = { viewModel.sendChatMessage("কেমন আছো আরফিন? তুমি কী কী করতে পারো বলো।") }, label = { Text("কেমন আছো?") })
                                AssistChip(onClick = { viewModel.sendChatMessage("আমার সাথে একটু মজা করে বাংলায় কথা বলো।") }, label = { Text("কথা বলো") })
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    onSpeak = { viewModel.speakText(msg.content) }
                )
            }

            when (val st = chatState) {
                is ChatUiState.Loading -> item {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("${settings.assistantName} is thinking...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is ChatUiState.Streaming -> item {
                    ChatMessageBubble(
                        message = MessageEntity(
                            conversationId = 0,
                            role = "assistant",
                            content = st.text,
                            modelName = settings.selectedModel
                        ),
                        onSpeak = {}
                    )
                }
                is ChatUiState.Error -> item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Error: ${st.message}",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                ChatUiState.Idle -> {}
            }
        }

        // Composer
        Surface(tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        if (voiceState == VoiceState.LISTENING) viewModel.stopVoiceInteraction()
                        else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            viewModel.startVoiceInteraction()
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .testTag("chat_mic_button")
                ) {
                    Icon(
                        if (voiceState == VoiceState.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Voice Input",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Message ${settings.assistantName}...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).testTag("chat_input_field")
                )

                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            val prompt = input
                            input = ""
                            viewModel.sendChatMessage(prompt)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Conversation History", style = MaterialTheme.typography.titleLarge)
                if (conversations.isEmpty()) {
                    Text("No saved conversations yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    conversations.forEach { conv ->
                        ConversationSummaryCard(
                            conversation = conv,
                            onOpen = {
                                viewModel.selectConversation(conv.id)
                                showHistorySheet = false
                            },
                            onDelete = { viewModel.deleteConversation(conv.id) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: MessageEntity,
    onSpeak: () -> Unit
) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge
                )
                if (message.citations.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Text(
                        text = "Sources:\n${message.citations}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayArfinModelName(message.modelName),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(onClick = onSpeak) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "Read aloud", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinVoiceScreen(
    viewModel: ArfinMainViewModel,
    onNavigate: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceRmsLevel.collectAsStateWithLifecycle()
    val partial by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val voiceBanner by viewModel.voiceBannerMessage.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val isServiceRunning by viewModel.isVoiceServiceRunning.collectAsStateWithLifecycle()
    val activeClonedVoice by viewModel.activeClonedVoice.collectAsStateWithLifecycle()
    val activeSpeechLabel by viewModel.activeSpeechEngineLabel.collectAsStateWithLifecycle()
    val isFallbackRecording by viewModel.isFallbackRecording.collectAsStateWithLifecycle()
    val liveEmotion = remember(settings.emotionMood, settings.emotionScore, settings.emotionReason) {
        ArfinEmotionEngine.profileForMood(settings.emotionMood, settings.emotionScore, settings.emotionReason)
    }

    var pendingVoiceNoteMode by remember { mutableStateOf(false) }
    var quickVoiceText by remember { mutableStateOf("") }
    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (!pendingVoiceNoteMode && settings.autoListening) viewModel.ensureHandsFreeActive()
            else viewModel.startVoiceInteraction(forceVoiceNoteRecorder = pendingVoiceNoteMode)
        }
    }

    LaunchedEffect(settings.autoListening, micGranted) {
        if (settings.autoListening && micGranted) {
            viewModel.ensureHandsFreeActive()
        }
    }

    val startOrToggle = {
        pendingVoiceNoteMode = false
        if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING) {
            viewModel.stopVoiceInteraction()
        } else {
            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (ok) viewModel.startVoiceInteraction()
            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val startVoiceNote = {
        pendingVoiceNoteMode = true
        if (isFallbackRecording || voiceState == VoiceState.LISTENING) {
            viewModel.stopVoiceInteraction()
        } else {
            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (ok) viewModel.startVoiceInteraction(forceVoiceNoteRecorder = true)
            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = {
                Column {
                    Text("${settings.assistantName} Live Voice", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${liveEmotion.emoji} ${liveEmotion.bengaliLabel} • $activeSpeechLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("voice_back_button")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = { onNavigate("voice_clone") },
                    modifier = Modifier.testTag("voice_open_clone_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Voice Add")
                }
                IconButton(
                    onClick = { viewModel.previewVoice() },
                    modifier = Modifier.testTag("voice_preview_button")
                ) {
                    Icon(Icons.Default.RecordVoiceOver, contentDescription = "Voice Preview")
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language & Active Voice Add Bar
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("bn-BD" to "বাংলা", "en-US" to "English", "hi-IN" to "हिन्दी").forEach { (tag, label) ->
                        FilterChip(
                            selected = settings.voiceLanguage == tag,
                            onClick = { viewModel.updateVoiceLanguage(tag) },
                            label = { Text(label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { onNavigate("voice_clone") },
                        label = {
                            Text(
                                if (settings.clonedVoiceEnabled && activeClonedVoice != null) {
                                    "Voice: ${activeClonedVoice?.name}"
                                } else {
                                    "Voice: ${displayMayaVoiceName(settings.geminiVoiceName)}"
                                }
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("voice_live_clone_chip")
                    )
                    AssistChip(
                        onClick = { viewModel.previewVoice() },
                        label = { Text("ভয়েস টেস্ট") },
                        leadingIcon = { Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("voice_test_hello_button")
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ArfinAnimatedOrb(
                    voiceState = voiceState,
                    rmsLevel = rmsLevel,
                    avatarStyle = settings.avatarStyle,
                    animationsEnabled = settings.orbAnimationsEnabled,
                    size = 192.dp,
                    onClick = startOrToggle
                )
                Spacer(modifier = Modifier.height(10.dp))
                VoiceWaveformBars(voiceState = voiceState, rmsLevel = rmsLevel)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        partial.isNotBlank() -> partial
                        isFallbackRecording -> "ভয়েস রেকর্ড হচ্ছে... পাঠাতে Stop চাপো"
                        voiceState == VoiceState.LISTENING -> "শুনছি... বাংলায় বা ইংরেজিতে কথা বলো"
                        voiceState == VoiceState.PROCESSING -> "বুঝছি ও ফিলিংসসহ উত্তর তৈরি করছি..."
                        voiceState == VoiceState.SPEAKING -> "আরফিন কথা বলছে... থামাতে Orb চাপো"
                        voiceState == VoiceState.SLEEPING -> "ঘুমাচ্ছি • জাগাতে বলো \"${settings.wakeWord}\""
                        else -> voiceBanner ?: "মাইক চাপো অথবা নিচে লিখে দাও — আরফিন মুখে উত্তর দেবে!"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                if (!voiceBanner.isNullOrBlank() && (voiceBanner!!.contains("TTS", ignoreCase = true) || voiceBanner!!.contains("বাংলা ভয়েস"))) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                    ) {
                        Text("ফোনের বাংলা TTS সেটিংস খুলুন")
                    }
                }
            }

            // Last assistant reply snippet + replay button
            messages.lastOrNull { it.role == "assistant" }?.let { last ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = last.content,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.speakText(last.content) }) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "আবার শুনুন", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Direct Text-to-Voice Talk Input (Works even on emulators / devices without live mic hardware)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quickVoiceText,
                    onValueChange = { quickVoiceText = it },
                    placeholder = { Text("লিখে কথা বলো (মুখে উত্তর দেবে)...") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).testTag("voice_quick_talk_input")
                )
                IconButton(
                    onClick = {
                        val txt = quickVoiceText.trim()
                        if (txt.isNotEmpty()) {
                            quickVoiceText = ""
                            viewModel.sendChatMessage(txt, speakReply = true)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("voice_quick_talk_send")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send & Speak",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            // Bottom Voice Controls (Talk Auto + Guaranteed Direct Voice Note Recorder + Standby)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = startOrToggle,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("voice_main_mic_button")
                    ) {
                        Icon(
                            if (voiceState == VoiceState.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when (voiceState) {
                                VoiceState.LISTENING -> "থামাও ও পাঠাও"
                                VoiceState.SPEAKING -> "থামাও"
                                else -> "Talk Live"
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = startVoiceNote,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("voice_note_fallback_button")
                    ) {
                        Icon(
                            if (isFallbackRecording) Icons.Default.Send else Icons.Default.GraphicEq,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFallbackRecording) "অডিও পাঠাও" else "Voice Note")
                    }
                }
                OutlinedButton(
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (!isServiceRunning && !hasMic) {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            viewModel.toggleBackgroundVoiceService(!isServiceRunning)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("voice_standby_toggle_button")
                ) {
                    Icon(Icons.Default.Hearing, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isServiceRunning) "Background Standby ON" else "Background Standby OFF")
                }
            }
        }
    }
}
