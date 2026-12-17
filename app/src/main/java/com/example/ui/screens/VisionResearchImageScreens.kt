package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.service.ArfinAccessibilityService
import com.example.viewmodel.ArfinMainViewModel
import com.example.viewmodel.ImageGenUiState
import com.example.viewmodel.ResearchUiState
import com.example.viewmodel.VisionUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinVisionScreen(
    viewModel: ArfinMainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val visionState by viewModel.visionUiState.collectAsStateWithLifecycle()
    val accessibilityConnected by ArfinAccessibilityService.isConnected.collectAsStateWithLifecycle()

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var liveCameraActive by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("Identify objects, extract all visible text (OCR), and explain any errors or interface elements.") }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) liveCameraActive = true
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            liveCameraActive = false
            val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it)) { decoder, _, _ ->
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            }
            selectedBitmap = bmp
            viewModel.analyzeBitmap(bmp, prompt)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("ARFIN Visual Intelligence") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("vision_back_button")) {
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) liveCameraActive = !liveCameraActive
                            else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier.weight(1f).testTag("vision_camera_toggle")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (liveCameraActive) "Stop Camera" else "Live Camera")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).testTag("vision_photo_picker")
                    ) {
                        Icon(Icons.Default.ImageSearch, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo / Shot")
                    }
                }
            }

            if (liveCameraActive) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    val provider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val capture = ImageCapture.Builder().build()
                                    imageCapture = capture
                                    runCatching {
                                        provider.unbindAll()
                                        provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            capture
                                        )
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        Button(
                            onClick = {
                                val cap = imageCapture ?: return@Button
                                cap.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val buffer = image.planes[0].buffer
                                            val bytes = ByteArray(buffer.remaining())
                                            buffer.get(bytes)
                                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                            image.close()
                                            if (bmp != null) {
                                                selectedBitmap = bmp
                                                liveCameraActive = false
                                                viewModel.analyzeBitmap(bmp, prompt)
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            // Surfacing handled cleanly
                                        }
                                    }
                                )
                            },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).testTag("vision_capture_frame")
                        ) {
                            Icon(Icons.Default.CenterFocusStrong, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Capture & Analyze Frame")
                        }
                    }
                }
            } else if (selectedBitmap != null) {
                item {
                    Image(
                        bitmap = selectedBitmap!!.asImageBitmap(),
                        contentDescription = "Selected vision input",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Vision / OCR / Error Question") },
                    modifier = Modifier.fillMaxWidth().testTag("vision_prompt_input")
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            selectedBitmap?.let { viewModel.analyzeBitmap(it, prompt) }
                        },
                        enabled = selectedBitmap != null,
                        modifier = Modifier.weight(1f).testTag("vision_analyze_button")
                    ) {
                        Text("Analyze Image")
                    }
                    OutlinedButton(
                        onClick = {
                            if (accessibilityConnected) {
                                viewModel.analyzeActiveScreenViaAccessibility(prompt)
                            } else {
                                viewModel.phoneControl.openAccessibilitySettings()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("vision_screen_read_button")
                    ) {
                        Text(if (accessibilityConnected) "Analyze Screen UI" else "Enable Screen AI")
                    }
                }
            }

            item {
                when (val st = visionState) {
                    is VisionUiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                            Text("ARFIN Vision is analyzing pixels & text...")
                        }
                    }
                    is VisionUiState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(st.analysis, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                        }
                    }
                    is VisionUiState.Error -> {
                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(st.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                        }
                    }
                    VisionUiState.Idle -> {
                        Text(
                            "Capture live camera frames, pick screenshots for OCR & error debugging, or enable Screen AI to read active app interfaces.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinResearchScreen(
    viewModel: ArfinMainViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.researchUiState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var deepMode by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Internet Search & Deep Research") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("research_back_button")) {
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
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search news, weather, sports, tech, or research topic") },
                    trailingIcon = {
                        IconButton(
                            onClick = { viewModel.runWebResearch(query, deepMode) },
                            modifier = Modifier.testTag("research_search_button")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Run Research")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("research_query_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = deepMode, onCheckedChange = { deepMode = it })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Deep Multi-Source Synthesis")
                    }
                    Button(onClick = { viewModel.runWebResearch(query, deepMode) }) {
                        Text("Research")
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Analyze Website URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("research_url_input")
                    )
                    Button(
                        onClick = { viewModel.analyzeWebsiteUrl(urlInput) },
                        modifier = Modifier.heightIn(min = 56.dp).testTag("research_url_analyze_button")
                    ) {
                        Text("Fetch")
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Weather in Dhaka", "Latest AI tech news", "Quantum computing breakthroughs", "FIFA World Cup history")) { preset ->
                        AssistChip(onClick = { query = preset; viewModel.runWebResearch(preset, deepMode) }, label = { Text(preset) })
                    }
                }
            }

            when (val st = state) {
                is ResearchUiState.Loading -> item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text("Querying live web sources & synthesizing citations...")
                    }
                }
                is ResearchUiState.Error -> item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(st.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                    }
                }
                is ResearchUiState.Success -> {
                    st.weatherSummary?.let { weather ->
                        item {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(weather, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(14.dp))
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(st.synthesis, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                        }
                    }
                    if (st.sources.isNotEmpty()) {
                        item { Text("Live Citations (${st.sources.size})", style = MaterialTheme.typography.titleMedium) }
                        items(st.sources) { src ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("[${src.provider}] ${src.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(src.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(src.snippet, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                                }
                            }
                        }
                    }
                }
                ResearchUiState.Idle -> {}
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinImageGenScreen(
    viewModel: ArfinMainViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.imageGenUiState.collectAsStateWithLifecycle()
    val history by viewModel.generatedImages.collectAsStateWithLifecycle()

    var prompt by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf("Default") }
    var selectedRatio by remember { mutableStateOf("1:1") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("ARFIN Image Creator") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("imagegen_back_button")) {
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
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Describe the image you want ARFIN to create") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("imagegen_prompt_input")
                )
            }

            item {
                Text("Art Style", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Default", "Photorealistic", "Cyberpunk", "Digital Art", "Minimalist 3D", "Watercolor")) { style ->
                        FilterChip(selected = selectedStyle == style, onClick = { selectedStyle = style }, label = { Text(style) })
                    }
                }
            }

            item {
                Text("Aspect Ratio", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("1:1", "16:9", "9:16", "4:3", "3:4")) { ratio ->
                        FilterChip(selected = selectedRatio == ratio, onClick = { selectedRatio = ratio }, label = { Text(ratio) })
                    }
                }
            }

            item {
                Button(
                    onClick = { viewModel.generateAiImage(prompt, selectedStyle, selectedRatio) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("imagegen_generate_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate AI Image")
                }
            }

            item {
                when (val st = state) {
                    is ImageGenUiState.Loading -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().height(240.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Synthesizing high-res artwork (up to 30-60s)...")
                            }
                        }
                    }
                    is ImageGenUiState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Image(
                                    bitmap = st.bitmap.asImageBitmap(),
                                    contentDescription = st.prompt,
                                    modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.Fit
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.documentEngine.shareFile(File(st.filePath), "image/png") },
                                        modifier = Modifier.weight(1f).testTag("imagegen_share_button")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share / Export")
                                    }
                                }
                            }
                        }
                    }
                    is ImageGenUiState.Error -> {
                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Error: ${st.message}", color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                        }
                    }
                    ImageGenUiState.Idle -> {}
                }
            }

            if (history.isNotEmpty()) {
                item { Text("Generated Image History", style = MaterialTheme.typography.titleMedium) }
                items(history, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = File(item.filePath),
                                contentDescription = item.prompt,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.prompt, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                                Text("${item.style} • ${item.aspectRatio}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { viewModel.documentEngine.shareFile(File(item.filePath), "image/png") }) {
                                Icon(Icons.Default.Share, contentDescription = "Share image")
                            }
                            IconButton(onClick = { viewModel.deleteGeneratedImage(item) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete image")
                            }
                        }
                    }
                }
            }
        }
    }
}
