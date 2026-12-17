package com.example

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.ArfinRuntimeContainer
import com.example.core.configureAppCheck
import com.example.firebase.ArfinCloudRepository
import com.example.firebase.ArfinCloudViewModel
import com.example.firebase.ArfinGoogleAuthScreen
import com.example.firebase.authStateFlow
import com.example.service.ArfinOverlayService
import com.example.ui.components.ArfinSplashScreen
import com.example.ui.components.NeumorphicSurface
import com.example.ui.screens.*
import com.example.ui.theme.ArfinAiTheme
import com.example.ui.theme.MayaIceBottom
import com.example.ui.theme.MayaIceTop
import com.example.ui.theme.MayaNavyText
import com.example.ui.theme.MayaRecessedBg
import com.example.ui.theme.MayaShadowDark
import com.example.ui.theme.MayaShadowLight
import com.example.ui.theme.MayaSkyBlue
import com.example.ui.theme.MayaSkyBlueEnd
import com.example.viewmodel.ArfinMainViewModel
import com.example.viewmodel.ArfinWorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class NavTab(val route: String, val label: String, val icon: ImageVector)
private data class DrawerSection(val heading: String, val items: List<NavTab>)

private val railTabs = listOf(
    NavTab("home", "Home", Icons.Default.Home),
    NavTab("vision", "Scan", Icons.Default.QrCodeScanner),
    NavTab("voice", "Voice", Icons.Default.Mic),
    NavTab("memory", "Memory", Icons.Default.Psychology),
    NavTab("chat", "Chat", Icons.AutoMirrored.Filled.Chat)
)

private val mayaDrawerSections = listOf(
    DrawerSection(
        "HOME",
        listOf(
            NavTab("home", "Home", Icons.Default.Home),
            NavTab("voice", "Voice Live", Icons.Default.GraphicEq),
            NavTab("voice_clone", "Voice Add", Icons.Default.RecordVoiceOver),
            NavTab("music", "Gaane & Focus Audio", Icons.Default.MusicNote),
            NavTab("journal", "Daily Journal & Mood", Icons.Default.EditNote),
            NavTab("chat", "AI Chat", Icons.AutoMirrored.Filled.Chat)
        )
    ),
    DrawerSection(
        "ARFIN TOOLBOX • 360+ TOOLS",
        listOf(
            NavTab("tools_hub", "All 360+ Tools Hub", Icons.Default.Apps),
            NavTab("markets", "Markets", Icons.Default.TrendingUp),
            NavTab("marketing", "Marketing", Icons.Default.Storefront),
            NavTab("files", "Documents", Icons.Default.Description),
            NavTab("photos", "Meri photos", Icons.Default.PhotoLibrary),
            NavTab("coding", "Website / Coding", Icons.Default.Code),
            NavTab("terminal", "Terminal", Icons.Default.Terminal),
            NavTab("games", "Games with ARFIN", Icons.Default.Castle),
            NavTab("image_gen", "Image Art", Icons.Default.AutoAwesome),
            NavTab("study", "Study Board", Icons.Default.School),
            NavTab("research", "Web Research", Icons.Default.Public),
            NavTab("agent", "Agent Mode", Icons.Default.SmartToy),
            NavTab("memory", "Memory Vault", Icons.Default.Psychology),
            NavTab("phone_control", "Phone & App Hub", Icons.Default.PhoneAndroid),
            NavTab("devices", "PC & Smart Home", Icons.Default.DevicesOther),
            NavTab("macros", "Routines & Macros", Icons.Default.Bolt),
            NavTab("productivity", "Planner & Alarms", Icons.Default.EventNote)
        )
    ),
    DrawerSection(
        "SYSTEM & SETTINGS",
        listOf(
            NavTab("permissions_setup", "Permissions Auto-Check", Icons.Default.VerifiedUser),
            NavTab("security", "Security & SOS", Icons.Default.Shield),
            NavTab("settings", "Complete Settings", Icons.Default.Settings)
        )
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val currentUser by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            var showSplash by remember { mutableStateOf(true) }

            ArfinAiTheme(
                themeMode = "Light",
                accentTheme = "Cyan"
            ) {
                if (showSplash) {
                    ArfinSplashScreen(
                        assistantName = "ARFIN",
                        onSplashComplete = { showSplash = false }
                    )
                } else {
                    val uid = Firebase.auth.currentUser?.uid ?: "local_guest_uid"
                    key(uid) {
                        val mainViewModel: ArfinMainViewModel = viewModel()
                        val workspaceViewModel: ArfinWorkspaceViewModel = viewModel()
                        val cloudViewModel: ArfinCloudViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val db = FirebaseFirestore.getInstance(
                                        applicationContext.getString(R.string.firestore_database_id)
                                    )
                                    ArfinCloudViewModel(ArfinCloudRepository(db), uid)
                                }
                            }
                        )
                        val settings by mainViewModel.settings.collectAsStateWithLifecycle()
                        val navRequest by mainViewModel.navigateRequest.collectAsStateWithLifecycle()

                        ArfinAiTheme(
                            themeMode = settings.themeMode,
                            accentTheme = settings.accentTheme
                        ) {
                            if (!settings.onboardingCompleted) {
                                ArfinOnboardingFlow(
                                    mainViewModel = mainViewModel,
                                    onFinish = { mainViewModel.completeOnboarding() }
                                )
                            } else {
                    val navController = rememberNavController()
                    val backStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = backStackEntry?.destination?.route ?: "home"
                    val drawerState = rememberDrawerState(DrawerValue.Closed)
                    val scope = rememberCoroutineScope()
                    var drawerSearch by remember { mutableStateOf("") }
                    val isLightMode = settings.themeMode != "Dark"

                    LaunchedEffect(settings.startupBehavior) {
                        when (settings.startupBehavior) {
                            "Voice Mode" -> if (currentRoute == "home") navController.navigate("voice") { launchSingleTop = true }
                            "Chat" -> if (currentRoute == "home") navController.navigate("chat") { launchSingleTop = true }
                        }
                    }

                    LaunchedEffect(navRequest) {
                        navRequest?.let { route ->
                            navController.navigate(route) { launchSingleTop = true }
                            mainViewModel.consumeNavigationRequest()
                        }
                    }

                    val navigateTo: (String) -> Unit = { route ->
                        navController.navigate(route) {
                            launchSingleTop = true
                        }
                    }

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                                drawerContainerColor = if (isLightMode) MayaIceTop else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.width(304.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .background(
                                            if (isLightMode) Brush.verticalGradient(listOf(MayaIceTop, MayaIceBottom))
                                            else Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background))
                                        )
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    // Screenshot 2 Drawer Header
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_arfin_avatar_1797338227924),
                                            contentDescription = "ARFIN AI Logo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Column {
                                            Text(
                                                text = "${settings.assistantName} AI",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            Text(
                                                text = "Made by Roni",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    // Recessed Pill Search Bar (Screenshot 2)
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = if (isLightMode) MayaRecessedBg else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MayaShadowDark.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Search,
                                                contentDescription = "Search tools",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (drawerSearch.isEmpty()) {
                                                    Text(
                                                        text = "Settings me dhundo / Search...",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                BasicTextField(
                                                    value = drawerSearch,
                                                    onValueChange = { drawerSearch = it },
                                                    singleLine = true,
                                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                                    cursorBrush = SolidColor(MayaSkyBlue),
                                                    modifier = Modifier.fillMaxWidth().testTag("drawer_search_input")
                                                )
                                            }
                                            if (drawerSearch.isNotEmpty()) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Clear search",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp).clickable { drawerSearch = "" }
                                                )
                                            }
                                        }
                                    }

                                    // Scrollable Categorized Neumorphic Pills (Screenshot 2)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val query = drawerSearch.trim().lowercase()
                                        mayaDrawerSections.forEach { section ->
                                            val visibleItems = if (query.isBlank()) section.items
                                            else section.items.filter {
                                                it.label.lowercase().contains(query) || it.route.lowercase().contains(query)
                                            }
                                            if (visibleItems.isNotEmpty()) {
                                                Text(
                                                    text = section.heading,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                                                )
                                                visibleItems.forEach { item ->
                                                    val isSelected = currentRoute == item.route
                                                    DrawerPillButton(
                                                        label = item.label,
                                                        icon = item.icon,
                                                        selected = isSelected,
                                                        onClick = {
                                                            scope.launch { drawerState.close() }
                                                            navigateTo(item.route)
                                                        },
                                                        modifier = Modifier.testTag("drawer_item_${item.route}")
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }

                                    // Footer
                                    Text(
                                        text = "v2.0 • ${settings.assistantName} Personal AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 8.dp, start = 6.dp)
                                    )
                                }
                            }
                        }
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val isExpandedScreen = maxWidth >= 700.dp
                            val showFloatingDock = !isExpandedScreen && currentRoute in listOf("home", "vision", "memory")

                            Scaffold(
                                contentWindowInsets = WindowInsets.safeDrawing
                            ) { innerPadding ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    if (isExpandedScreen && currentRoute in railTabs.map { it.route }) {
                                        NavigationRail {
                                            railTabs.forEach { tab ->
                                                NavigationRailItem(
                                                    selected = currentRoute == tab.route,
                                                    onClick = { navigateTo(tab.route) },
                                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                                    label = { Text(tab.label) }
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        NavHost(
                                            navController = navController,
                                            startDestination = "home",
                                            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize()
                                        ) {
                                            composable("home") {
                                                ArfinHomeScreen(
                                                    viewModel = mainViewModel,
                                                    onNavigate = navigateTo,
                                                    onOpenDrawer = { scope.launch { drawerState.open() } }
                                                )
                                            }
                                            composable("tools_hub") {
                                                ArfinToolsHubScreen(
                                                    viewModel = workspaceViewModel,
                                                    onNavigate = navigateTo,
                                                    onSpeakText = { text -> mainViewModel.speakText(text) },
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("markets") {
                                                ArfinMarketsScreen(
                                                    viewModel = workspaceViewModel,
                                                    onSpeakText = { text -> mainViewModel.speakText(text) },
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("marketing") {
                                                ArfinMarketingScreen(
                                                    viewModel = workspaceViewModel,
                                                    onSpeakText = { text -> mainViewModel.speakText(text) },
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("photos") {
                                                ArfinPhotosScreen(
                                                    viewModel = workspaceViewModel,
                                                    onNavigate = navigateTo,
                                                    onSpeakText = { text -> mainViewModel.speakText(text) },
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("terminal") {
                                                ArfinTerminalScreen(
                                                    viewModel = workspaceViewModel,
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("games") {
                                                ArfinGamesScreen(
                                                    viewModel = workspaceViewModel,
                                                    onSpeakText = { text -> mainViewModel.speakText(text) },
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("music") {
                                                ArfinMusicScreen(
                                                    viewModel = workspaceViewModel,
                                                    onSpeakText = { text -> mainViewModel.speakText(text) },
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("journal") {
                                                ArfinJournalScreen(
                                                    viewModel = workspaceViewModel,
                                                    onSpeakText = { text -> mainViewModel.speakText(text) },
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("chat") {
                                                ArfinChatScreen(viewModel = mainViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("voice") {
                                                ArfinVoiceScreen(
                                                    viewModel = mainViewModel,
                                                    onNavigate = navigateTo,
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("voice_clone") {
                                                ArfinVoiceCloneScreen(
                                                    mainViewModel = mainViewModel,
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("vision") {
                                                ArfinVisionScreen(viewModel = mainViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("research") {
                                                ArfinResearchScreen(viewModel = mainViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("image_gen") {
                                                ArfinImageGenScreen(viewModel = mainViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("coding") {
                                                ArfinCodingScreen(viewModel = workspaceViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("files") {
                                                ArfinFilesScreen(viewModel = workspaceViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("study") {
                                                ArfinStudyScreen(viewModel = workspaceViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("agent") {
                                                ArfinAgentScreen(viewModel = workspaceViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("macros") {
                                                ArfinMacrosScreen(viewModel = workspaceViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("memory") {
                                                ArfinMemoryScreen(
                                                    viewModel = workspaceViewModel,
                                                    cloudViewModel = cloudViewModel,
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("phone_control") {
                                                ArfinPhoneControlScreen(
                                                    viewModel = workspaceViewModel,
                                                    onSpeakText = { text -> mainViewModel.speakText(text) },
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("devices") {
                                                ArfinDevicesHubScreen(viewModel = workspaceViewModel, onBack = { navController.popBackStack() })
                                            }
                                            composable("productivity") {
                                                ArfinProductivityScreen(
                                                    viewModel = workspaceViewModel,
                                                    cloudViewModel = cloudViewModel,
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("security") {
                                                ArfinSecurityGuardianScreen(
                                                    mainViewModel = mainViewModel,
                                                    workspaceViewModel = workspaceViewModel,
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("permissions_setup") {
                                                ArfinPermissionsScreen(
                                                    mainViewModel = mainViewModel,
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                            composable("settings") {
                                                CompleteSettingsScreen(
                                                    mainViewModel = mainViewModel,
                                                    workspaceViewModel = workspaceViewModel,
                                                    cloudUserEmail = currentUser?.email,
                                                    onNavigate = navigateTo,
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                        }

                                        // Screenshot 1 Floating Bottom Pill Dock + Elevated Blue Mic Button
                                        if (showFloatingDock) {
                                            MayaFloatingBottomDock(
                                                currentRoute = currentRoute,
                                                onNavigate = { route ->
                                                    if (route == "home") {
                                                        navController.navigate("home") {
                                                            popUpTo("home") { inclusive = true }
                                                            launchSingleTop = true
                                                        }
                                                    } else {
                                                        navigateTo(route)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                            )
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
        }
    }

    override fun onStart() {
        super.onStart()
        ArfinOverlayService.hide(this)
    }

    override fun onStop() {
        super.onStop()
        val runtime = ArfinRuntimeContainer.getInstance(this)
        runtime.voiceManager.disableHandsFreeLoop("activity")
        val shouldOverlay = !isChangingConfigurations &&
            !isFinishing &&
            Firebase.auth.currentUser != null &&
            Settings.canDrawOverlays(this) &&
            runtime.latestSettings.value.overlayOnExitEnabled
        if (shouldOverlay) {
            ArfinOverlayService.show(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

@Composable
private fun DrawerPillButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    if (selected) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(8.dp, shape, ambientColor = MayaSkyBlue.copy(alpha = 0.5f), spotColor = MayaSkyBlue.copy(alpha = 0.5f))
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(MayaSkyBlue, MayaSkyBlueEnd)))
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    } else {
        NeumorphicSurface(
            shape = shape,
            onClick = onClick,
            elevation = 6.dp,
            modifier = modifier.fillMaxWidth().height(52.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(icon, contentDescription = label, tint = MayaSkyBlue, modifier = Modifier.size(20.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun MayaFloatingBottomDock(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth().widthIn(max = 520.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MayaShadowLight),
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth().height(64.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockItem(
                    label = "Home",
                    icon = Icons.Default.Home,
                    selected = currentRoute == "home",
                    onClick = { onNavigate("home") },
                    modifier = Modifier.weight(1f).testTag("nav_tab_home")
                )
                DockItem(
                    label = "Scan",
                    icon = Icons.Default.QrCodeScanner,
                    selected = currentRoute == "vision",
                    onClick = { onNavigate("vision") },
                    modifier = Modifier.weight(1f).testTag("nav_tab_vision")
                )

                // Space reserved for elevated center Mic button
                Spacer(modifier = Modifier.width(68.dp))

                DockItem(
                    label = "Memory",
                    icon = Icons.Default.Psychology,
                    selected = currentRoute == "memory",
                    onClick = { onNavigate("memory") },
                    modifier = Modifier.weight(1f).testTag("nav_tab_memory")
                )
                DockItem(
                    label = "Chat",
                    icon = Icons.AutoMirrored.Filled.Chat,
                    selected = currentRoute == "chat",
                    onClick = { onNavigate("chat") },
                    modifier = Modifier.weight(1f).testTag("nav_tab_chat")
                )
            }
        }

        // Elevated Circular Sky-Blue Center Mic Button (Screenshot 1)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-14).dp)
                .size(62.dp)
                .shadow(12.dp, CircleShape, ambientColor = MayaSkyBlue, spotColor = MayaSkyBlue)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(MayaSkyBlueEnd, MayaSkyBlue)))
                .clickable { onNavigate("voice") }
                .testTag("nav_tab_voice"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Mic,
                    contentDescription = "Voice Live",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun DockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(MayaSkyBlue.copy(alpha = 0.9f), MayaSkyBlueEnd.copy(alpha = 0.9f)))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Column(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bgBrush)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MayaNavyText else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MayaNavyText else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AppLockGateScreen(
    assistantName: String,
    verifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = "Locked",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("$assistantName Security Lock", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Enter your Guardian PIN to unlock ARFIN HUD.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(18.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it; error = null },
                label = { Text("Guardian PIN") },
                visualTransformation = PasswordVisualTransformation(),
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).testTag("app_lock_pin_input")
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    if (verifyPin(pin)) onUnlocked()
                    else error = "Incorrect PIN. Try again."
                },
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).heightIn(min = 48.dp).testTag("app_lock_unlock_button")
            ) {
                Text("Unlock ARFIN")
            }
        }
    }
}
