package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AutoSaveState
import com.example.ui.theme.ArfinEmerald
import com.example.ui.theme.ArfinObsidian
import com.example.ui.theme.MayaOrbCoreDark
import com.example.ui.theme.MayaOrbGold
import com.example.ui.theme.MayaOrbRose
import com.example.ui.theme.MayaShadowDark
import com.example.ui.theme.MayaShadowLight
import com.example.viewmodel.PendingSensitiveAction
import com.example.voice.VoiceState
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NeumorphicSurface(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(22.dp),
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    elevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val baseMod = modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = MayaShadowDark.copy(alpha = 0.7f),
            spotColor = MayaShadowDark.copy(alpha = 0.7f)
        )
        .clip(shape)
        .background(containerColor)
        .let { m ->
            if (onClick != null) m.clickable(onClick = onClick) else m
        }

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, MayaShadowLight.copy(alpha = 0.75f)),
        modifier = baseMod
    ) {
        Box(content = content)
    }
}

@Composable
fun NeumorphicCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    NeumorphicSurface(
        modifier = modifier.size(size),
        shape = CircleShape,
        onClick = onClick,
        elevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
fun ArfinAnimatedOrb(
    voiceState: VoiceState,
    rmsLevel: Float,
    avatarStyle: String = "Hologram Core",
    animationsEnabled: Boolean = true,
    size: Dp = 230.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val haloColor = when (voiceState) {
        VoiceState.LISTENING -> ArfinEmerald
        VoiceState.PROCESSING -> primaryColor
        VoiceState.SPEAKING -> MayaOrbRose
        VoiceState.SLEEPING -> MaterialTheme.colorScheme.outline
        VoiceState.IDLE -> MayaOrbRose
    }
    val latticeColor = when (voiceState) {
        VoiceState.LISTENING -> ArfinEmerald
        VoiceState.PROCESSING -> primaryColor
        else -> MayaOrbGold
    }

    val infiniteTransition = rememberInfiniteTransition(label = "orb")
    val spinDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (voiceState == VoiceState.PROCESSING) 4800 else 12000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val effectivePulse = if (!animationsEnabled) 1f else when (voiceState) {
        VoiceState.LISTENING -> 1f + (rmsLevel * 0.18f)
        VoiceState.SPEAKING -> pulse * 1.04f
        VoiceState.SLEEPING -> 0.90f
        else -> pulse
    }

    // Deterministic 3D spherical lattice points for the neural constellation core
    val sphereNodes = remember {
        val list = mutableListOf<Triple<Float, Float, Float>>()
        val goldenAngle = 2.3999632f
        val count = 34
        for (i in 0 until count) {
            val y = 1f - (i / (count - 1f)) * 2f
            val radius = kotlin.math.sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = goldenAngle * i
            list.add(Triple(cos(theta) * radius, y, sin(theta) * radius))
        }
        list.toList()
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("arfin_animated_orb"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val maxR = this.size.minDimension / 2f
            val coreR = maxR * 0.50f * effectivePulse

            // Outer soft radial rose/cyan glow aura (Screenshot 1 look)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        haloColor.copy(alpha = if (voiceState == VoiceState.SLEEPING) 0.12f else 0.34f),
                        haloColor.copy(alpha = 0.13f),
                        primaryColor.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = maxR
                ),
                radius = maxR
            )

            // Crisp outer concentric guide rings
            drawCircle(
                color = primaryColor.copy(alpha = 0.12f),
                radius = maxR * 0.92f,
                style = Stroke(width = 1.4f)
            )
            drawCircle(
                color = haloColor.copy(alpha = 0.25f),
                radius = maxR * 0.78f,
                style = Stroke(width = 1.4f)
            )

            // 72 Radial HUD ticks around the dark core (exact Screenshot 1 signature ring)
            val tickCount = 72
            val tickInner = coreR * 1.07f
            val tickOuter = coreR * 1.24f
            val tickRot = Math.toRadians((spinDeg * 0.25f).toDouble())
            for (i in 0 until tickCount) {
                val a = tickRot + (i * Math.PI * 2.0 / tickCount)
                val boost = if (i % 6 == 0) 1.06f else 1.0f
                val sx = cx + cos(a).toFloat() * tickInner
                val sy = cy + sin(a).toFloat() * tickInner
                val ex = cx + cos(a).toFloat() * tickOuter * boost
                val ey = cy + sin(a).toFloat() * tickOuter * boost
                drawLine(
                    color = haloColor.copy(alpha = if (i % 2 == 0) 0.58f else 0.28f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = if (i % 6 == 0) 2.2f else 1.5f,
                    cap = StrokeCap.Round
                )
            }

            // Dark Obsidian Spherical Core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1F160E),
                        MayaOrbCoreDark
                    ),
                    center = Offset(cx, cy),
                    radius = coreR
                ),
                radius = coreR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = haloColor.copy(alpha = 0.45f),
                radius = coreR,
                style = Stroke(width = 2.2f)
            )

            // Rotating 3D Golden Neural Constellation Lattice inside core
            val yaw = Math.toRadians(spinDeg.toDouble()).toFloat()
            val pitch = Math.toRadians((spinDeg * 0.4f).toDouble()).toFloat()
            val cosY = cos(yaw)
            val sinY = sin(yaw)
            val cosP = cos(pitch)
            val sinP = sin(pitch)

            val projected = sphereNodes.map { (nx, ny, nz) ->
                // Rotate around Y then X
                val rx = nx * cosY + nz * sinY
                val rz1 = -nx * sinY + nz * cosY
                val ry = ny * cosP - rz1 * sinP
                val rz = ny * sinP + rz1 * cosP
                val scale = coreR * 0.80f
                Triple(cx + rx * scale, cy + ry * scale, rz)
            }

            // Constellation edges between nearby 3D nodes
            val linkThresholdSq = (coreR * 0.52f) * (coreR * 0.52f)
            for (i in projected.indices) {
                val (x1, y1, z1) = projected[i]
                for (j in i + 1 until projected.size) {
                    val (x2, y2, z2) = projected[j]
                    val dx = x1 - x2
                    val dy = y1 - y2
                    val d2 = dx * dx + dy * dy
                    if (d2 < linkThresholdSq && (z1 + z2) > -0.8f) {
                        val depthAlpha = (((z1 + z2) * 0.25f) + 0.55f).coerceIn(0.15f, 0.78f)
                        drawLine(
                            color = latticeColor.copy(alpha = depthAlpha * 0.65f),
                            start = Offset(x1, y1),
                            end = Offset(x2, y2),
                            strokeWidth = 1.2f
                        )
                    }
                }
            }

            // Inner glowing neural nodes + subtle elliptical orbits
            for (ring in 0 until 2) {
                val tilt = spinDeg * (if (ring == 0) 0.8f else -0.6f)
                val rad = Math.toRadians(tilt.toDouble())
                val path = Path()
                for (s in 0..36) {
                    val t = (s / 36f) * (Math.PI * 2.0)
                    val ex = cos(t).toFloat() * coreR * 0.84f
                    val ey = sin(t).toFloat() * coreR * 0.34f
                    val rx = ex * cos(rad).toFloat() - ey * sin(rad).toFloat()
                    val ry = ex * sin(rad).toFloat() + ey * cos(rad).toFloat()
                    if (s == 0) path.moveTo(cx + rx, cy + ry) else path.lineTo(cx + rx, cy + ry)
                }
                drawPath(
                    path = path,
                    color = latticeColor.copy(alpha = 0.24f),
                    style = Stroke(width = 1.2f)
                )
            }

            projected.forEach { (px, py, pz) ->
                val depthAlpha = ((pz + 1f) * 0.45f + 0.15f).coerceIn(0.2f, 1f)
                val nodeR = if (pz > 0f) 3.1f else 1.9f
                drawCircle(
                    color = latticeColor.copy(alpha = depthAlpha),
                    radius = nodeR,
                    center = Offset(px, py)
                )
            }
        }
    }
}

@Composable
fun VoiceWaveformBars(
    voiceState: VoiceState,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val infinite = rememberInfiniteTransition(label = "wave")
    val animPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "wavePhase"
    )

    Row(
        modifier = modifier
            .height(34.dp)
            .fillMaxWidth()
            .testTag("voice_waveform"),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val barCount = 22
        for (i in 0 until barCount) {
            val factor = when (voiceState) {
                VoiceState.LISTENING -> (0.2f + rmsLevel * 0.8f) * (0.5f + 0.5f * sin(animPhase + i * 0.6f))
                VoiceState.SPEAKING -> 0.25f + 0.65f * kotlin.math.abs(sin(animPhase * 1.4f + i * 0.45f))
                VoiceState.PROCESSING -> 0.25f + 0.25f * sin(animPhase + i * 0.5f)
                else -> 0.14f
            }.coerceIn(0.12f, 1f)

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((30f * factor).dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (i % 2 == 0) primary else secondary)
            )
        }
    }
}

@Composable
fun AutoSaveIndicatorBadge(state: AutoSaveState) {
    AnimatedVisibility(visible = state != AutoSaveState.IDLE) {
        val (icon, label, tint) = when (state) {
            AutoSaveState.SAVING -> Triple(Icons.Default.Sync, "Saving...", MaterialTheme.colorScheme.primary)
            AutoSaveState.SAVED -> Triple(Icons.Default.CheckCircle, "Saved", ArfinEmerald)
            AutoSaveState.FAILED -> Triple(Icons.Default.Error, "Save Failed", MaterialTheme.colorScheme.error)
            AutoSaveState.IDLE -> Triple(Icons.Default.CheckCircle, "", Color.Transparent)
        }
        Surface(
            color = tint.copy(alpha = 0.14f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.testTag("auto_save_badge")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
            }
        }
    }
}

@Composable
fun ArfinSplashScreen(
    assistantName: String,
    onSplashComplete: () -> Unit
) {
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1450L)
        onSplashComplete()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .clickable(onClick = onSplashComplete)
            .testTag("arfin_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_arfin_hero_bg_1797338227803),
            contentDescription = "ARFIN backdrop",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.14f
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            ArfinAnimatedOrb(
                voiceState = VoiceState.SPEAKING,
                rmsLevel = 0.45f,
                size = 204.dp,
                onClick = onSplashComplete
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "${assistantName.uppercase()} AI",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Text(
                    text = "Made by Roni",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(170.dp).clip(RoundedCornerShape(8.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )
        }
    }
}

@Composable
fun VoiceGuardianConfirmDialog(
    pending: PendingSensitiveAction,
    hasPinConfigured: Boolean,
    verifyPin: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Security, contentDescription = "Voice Guardian", tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Voice Guardian Confirmation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pending.title, style = MaterialTheme.typography.titleMedium)
                Text(pending.detail, style = MaterialTheme.typography.bodyMedium)
                Surface(
                    color = if (pending.voiceVerified) ArfinEmerald.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (pending.voiceVerified) "Authorized Voice Profile Matched • Confirm action"
                        else "Explicit confirmation required (voice is never the sole security gate)",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (hasPinConfigured) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it; pinError = null },
                        label = { Text("Guardian Security PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = pinError != null,
                        supportingText = pinError?.let { { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("guardian_pin_confirm_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (hasPinConfigured && !verifyPin(pinInput)) {
                        pinError = "Incorrect Guardian PIN"
                    } else {
                        pending.onConfirm()
                    }
                },
                modifier = Modifier.testTag("guardian_confirm_button")
            ) {
                Text("Authorize & Run")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
