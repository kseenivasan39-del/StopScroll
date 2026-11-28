package com.stopscroll.app.ui.focus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopscroll.app.ui.apps.ReusableAppHeader
import com.stopscroll.app.utils.AppUtils
import kotlin.math.cos
import kotlin.math.sin

// Precise color palette from reference
val DarkAmoledBg = Color(0xFF050611)
val SecondaryBg = Color(0xFF0B1020)
val CyanAccent = Color(0xFF00E5E5)
val BlueAccent = Color(0xFF278DFF)
val PurpleAccent = Color(0xFF9146FF)
val DeepViolet = Color(0xFF7000FF)
val CardBg = Color(0xBF14192D) // rgba(20, 25, 45, 0.75)
val CardBorder = Color(0x3300E5E5)
val TextMuted = Color(0xFFA5A9C4)

val FocusGradient = Brush.horizontalGradient(
    listOf(CyanAccent, BlueAccent, PurpleAccent)
)

val FocusSweepGradient = Brush.sweepGradient(
    listOf(CyanAccent, BlueAccent, PurpleAccent, CyanAccent)
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusScreen(
    viewModel: FocusViewModel,
    onNavigateToBreak: () -> Unit
) {
    val isFocusActive by viewModel.isFocusActive.collectAsState()
    val remainingSeconds by viewModel.remainingSeconds.collectAsState()
    val plannedDuration by viewModel.plannedDurationMinutes.collectAsState()
    val completedSessionMinutes by viewModel.completedSessionMinutes.collectAsState()
    val presets by viewModel.focusPresets.collectAsState()

    var selectedDurationPreset by remember { mutableIntStateOf(25) }
    var showEndConfirmationDialog by remember { mutableStateOf(false) }
    var showCustomPresetDialog by remember { mutableStateOf(false) }
    var presetToDelete by remember { mutableStateOf<Int?>(null) }

    // Infinite Transitions for Fluid AMOLED Wave Motion & Timer Glow
    val infiniteTransition = rememberInfiniteTransition(label = "focus_screen_fx")

    // Ambient top & bottom flowing wave phase
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_wave"
    )

    // Inner timer wave phase
    val innerWavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_wave"
    )

    // Rotating glowing beacon dot around the ring
    val beaconRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beacon_rotation"
    )

    // Subtle breathing glow for the circle
    val breathingGlow by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing_glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkAmoledBg)
    ) {
        // Layer 1: Corner Cyan and Purple Aurora Waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Top flowing gradient wave
            val topWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(width * 0.95f, 0f)
                cubicTo(
                    width * 0.7f + sin(wavePhase) * 35f, height * 0.08f,
                    width * 0.25f, height * 0.16f + cos(wavePhase) * 45f,
                    0f, height * 0.22f
                )
                close()
            }
            drawPath(
                path = topWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyanAccent.copy(alpha = 0.22f),
                        BlueAccent.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.4f, 0f),
                    radius = width * 0.8f
                )
            )

            // Bottom flowing purple aurora wave
            val bottomWave = Path().apply {
                moveTo(width, height)
                lineTo(0f, height)
                lineTo(0f, height * 0.82f)
                cubicTo(
                    width * 0.35f + cos(wavePhase) * 40f, height * 0.75f,
                    width * 0.75f, height * 0.88f + sin(wavePhase) * 35f,
                    width, height * 0.72f
                )
                close()
            }
            drawPath(
                path = bottomWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        DeepViolet.copy(alpha = 0.3f),
                        CyanAccent.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.8f, height),
                    radius = width * 0.9f
                )
            )
        }

        // Layer 2: Main Screen Scrollable Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // 1. Top Header: Unified StopScroll Logo + Brand Title + Bell
            ReusableAppHeader()

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Deep Focus Timer Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco, // Cyan Leaf / Focus icon
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 26.sp)) {
                                append("Deep Focus ")
                            }
                            withStyle(SpanStyle(brush = FocusGradient, fontWeight = FontWeight.Bold, fontSize = 26.sp)) {
                                append("Timer")
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Intentional sessions with monitored apps silenced.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Main Circular Focus Timer (Faithful recreation from image)
            val totalSeconds = if (isFocusActive) (plannedDuration * 60L) else (selectedDurationPreset * 60L)
            val currentRemaining = if (isFocusActive) remainingSeconds else totalSeconds
            val progress = if (totalSeconds > 0) (currentRemaining.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 1f

            val formattedTime = if (isFocusActive) {
                val mins = currentRemaining / 60
                val secs = currentRemaining % 60
                String.format("%02d:%02d", mins, secs)
            } else {
                "${selectedDurationPreset}:00"
            }

            Box(
                modifier = Modifier
                    .size(260.dp)
                    .shadow(
                        elevation = 28.dp,
                        shape = CircleShape,
                        spotColor = CyanAccent.copy(alpha = breathingGlow * 0.7f),
                        ambientColor = PurpleAccent
                    )
                    .clip(CircleShape)
                    .background(Color(0xFF090D1C))
                    .border(
                        width = 4.dp,
                        brush = FocusSweepGradient,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Internal Animated Elements: Glowing Ring Indicator & Bottom Wave
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val diameter = size.minDimension
                    val radius = diameter / 2f
                    val strokeW = 4.dp.toPx()

                    // If active, draw unelapsed progress arc
                    if (isFocusActive) {
                        drawArc(
                            brush = FocusSweepGradient,
                            startAngle = -90f,
                            sweepAngle = progress * 360f,
                            useCenter = false,
                            topLeft = Offset(strokeW, strokeW),
                            size = Size(diameter - strokeW * 2, diameter - strokeW * 2),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Rotating Glowing Indicator Dot on Ring
                    val angleRad = Math.toRadians((if (isFocusActive) (progress * 360.0 - 90.0) else (beaconRotation.toDouble() - 90.0)))
                    val dotRadius = radius - strokeW
                    val dotX = (radius + dotRadius * cos(angleRad)).toFloat()
                    val dotY = (radius + dotRadius * sin(angleRad)).toFloat()

                    drawCircle(
                        color = Color.White,
                        radius = 6.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )
                    drawCircle(
                        color = CyanAccent.copy(alpha = 0.6f),
                        radius = 12.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )

                    // Small animated wave effect near the bottom inside the circle
                    val waveY = diameter * 0.74f
                    val wavePath = Path().apply {
                        moveTo(0f, waveY)
                        for (x in 0..diameter.toInt() step 10) {
                            val y = waveY + sin(innerWavePhase + (x / 40f)) * 12f
                            lineTo(x.toFloat(), y)
                        }
                        lineTo(diameter, diameter)
                        lineTo(0f, diameter)
                        close()
                    }
                    drawPath(
                        path = wavePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                BlueAccent.copy(alpha = 0.28f),
                                PurpleAccent.copy(alpha = 0.15f),
                                Color.Transparent
                            ),
                            startY = waveY - 20f,
                            endY = diameter
                        )
                    )
                }

                // Center Information Layout
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Small leaf icon container in cyan glass
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CyanAccent.copy(alpha = 0.15f))
                            .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Large Digital Countdown
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1).sp
                        ),
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Status Label (e.g. READY TO FOCUS or SESSION ACTIVE)
                    Text(
                        text = if (isFocusActive) "SESSION ACTIVE" else "READY TO FOCUS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = CyanAccent
                    )

                    if (isFocusActive) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Chime on completion",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 4. Duration Selection: Saved Presets + Custom
            if (!isFocusActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    presets.forEach { minutes ->
                        val isSelected = selectedDurationPreset == minutes
                        Box(
                            modifier = Modifier
                                .widthIn(min = 66.dp)
                                .height(50.dp)
                                .then(
                                    if (isSelected) Modifier.shadow(
                                        elevation = 14.dp,
                                        shape = RoundedCornerShape(16.dp),
                                        spotColor = CyanAccent,
                                        ambientColor = PurpleAccent
                                    ) else Modifier
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) FocusGradient else Brush.linearGradient(listOf(CardBg, CardBg))
                                )
                                .border(
                                    width = 1.dp,
                                    brush = if (isSelected) Brush.horizontalGradient(listOf(Color.White, CyanAccent)) else Brush.linearGradient(listOf(CardBorder, CardBorder)),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .combinedClickable(
                                    onClick = { selectedDurationPreset = minutes },
                                    onLongClick = {
                                        if (presets.size > 1) {
                                            presetToDelete = minutes
                                        }
                                    }
                                )
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${minutes}m",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = if (isSelected) Color.White else TextMuted
                            )
                        }
                    }

                    // + Custom Preset Pill
                    Box(
                        modifier = Modifier
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CardBg)
                            .border(1.dp, CyanAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable { showCustomPresetDialog = true }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Custom timer",
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Custom",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = CyanAccent
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 5. Begin Focus Session Button
            if (isFocusActive) {
                Button(
                    onClick = { showEndConfirmationDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .shadow(16.dp, RoundedCornerShape(20.dp), spotColor = Color(0xFFF43F5E)),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E))
                ) {
                    Icon(imageVector = Icons.Rounded.Stop, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "End Focus Session",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            } else {
                Button(
                    onClick = { viewModel.startFocus(selectedDurationPreset) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .shadow(16.dp, RoundedCornerShape(20.dp), spotColor = CyanAccent, ambientColor = PurpleAccent),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(FocusGradient, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Begin Focus Session",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Mindful Break Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardBg)
                    .border(1.dp, CardBorder, RoundedCornerShape(22.dp))
                    .clickable { onNavigateToBreak() }
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left meditation icon container
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CyanAccent.copy(alpha = 0.15f))
                            .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Take a Mindful Break",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "2-min guided breathing & mental reset",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = TextMuted
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(130.dp)) // Ample clearance above floating bottom navigation bar
        }
    }

    // Confirmation dialog before ending active focus
    if (showEndConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showEndConfirmationDialog = false },
            title = { Text("End session early?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Ending this focus session early will save partial progress.", color = TextMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.stopFocus()
                        showEndConfirmationDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E))
                ) {
                    Text("End Session", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirmationDialog = false }) {
                    Text("Keep Focusing", color = Color.White)
                }
            },
            containerColor = SecondaryBg,
            shape = RoundedCornerShape(22.dp)
        )
    }

    // Celebratory modal when Deep Focus timer finishes naturally
    completedSessionMinutes?.let { finishedMinutes ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissCompletionDialog() },
            icon = {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(CyanAccent.copy(alpha = 0.3f), SecondaryBg)
                            )
                        )
                        .border(2.dp, CyanAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Deep Focus Complete!",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp
                )
            },
            text = {
                Text(
                    text = "Awesome work! You stayed distraction-free for $finishedMinutes minutes and reclaimed your focus.",
                    color = TextMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissCompletionDialog() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(FocusGradient, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Awesome!",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            },
            containerColor = SecondaryBg,
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Custom Focus Duration & Preset Dialog
    if (showCustomPresetDialog) {
        var customMinutes by remember { mutableIntStateOf(selectedDurationPreset.coerceIn(1, 180)) }
        var saveAsPreset by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCustomPresetDialog = false },
            title = {
                Text(
                    text = "Custom Focus Timer",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$customMinutes min",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CyanAccent
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = customMinutes.toFloat(),
                        onValueChange = { customMinutes = it.toInt().coerceIn(1, 180) },
                        valueRange = 1f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyanAccent,
                            activeTrackColor = PurpleAccent,
                            inactiveTrackColor = Color(0xFF1E2540)
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(-5, -1, 1, 5).forEach { delta ->
                            OutlinedButton(
                                onClick = { customMinutes = (customMinutes + delta).coerceIn(1, 180) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                            ) {
                                Text(
                                    text = if (delta > 0) "+${delta}m" else "${delta}m",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0F20))
                            .clickable { saveAsPreset = !saveAsPreset }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Save as quick preset",
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                        Switch(
                            checked = saveAsPreset,
                            onCheckedChange = { saveAsPreset = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CyanAccent
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedDurationPreset = customMinutes
                        if (saveAsPreset) {
                            viewModel.addCustomPreset(customMinutes)
                        }
                        showCustomPresetDialog = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .background(FocusGradient, RoundedCornerShape(14.dp))
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Apply", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomPresetDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            },
            containerColor = SecondaryBg,
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Long-press Preset Removal Dialog
    presetToDelete?.let { targetMinutes ->
        AlertDialog(
            onDismissRequest = { presetToDelete = null },
            title = { Text("Remove ${targetMinutes}m preset?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("You can always add it back anytime via Custom.", color = TextMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeCustomPreset(targetMinutes)
                        if (selectedDurationPreset == targetMinutes) {
                            selectedDurationPreset = presets.firstOrNull { it != targetMinutes } ?: 25
                        }
                        presetToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E))
                ) {
                    Text("Remove", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { presetToDelete = null }) {
                    Text("Keep", color = Color.White)
                }
            },
            containerColor = SecondaryBg,
            shape = RoundedCornerShape(22.dp)
        )
    }
}
