package com.stopscroll.app.ui.breakmode

import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopscroll.app.services.focus.FocusForegroundService
import com.stopscroll.app.ui.focus.BlueAccent
import com.stopscroll.app.ui.focus.CyanAccent
import com.stopscroll.app.ui.focus.DarkAmoledBg
import com.stopscroll.app.ui.focus.FocusGradient
import com.stopscroll.app.ui.focus.FocusSweepGradient
import com.stopscroll.app.ui.focus.PurpleAccent
import kotlinx.coroutines.delay

private val BreakCardBg = Color(0xBF14192D)
private val BreakCardBorder = Color(0x2600E5E5)
private val BreakTextMuted = Color(0xFFA5A9C4)

@Composable
fun BreakModeScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var breakType by remember { mutableIntStateOf(0) } // 0: 2m Breathing, 1: 5m Mindful, 2: 10m Walk, 3: Custom
    var secondsRemaining by remember { mutableIntStateOf(120) }
    var customBreakSeconds by remember { mutableIntStateOf(180) }
    var customBreakTitle by remember { mutableStateOf("Custom Break") }
    var showCustomBreakDialog by remember { mutableStateOf(false) }
    var isRunning by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }

    fun startBreakService(durationSec: Int) {
        val label = when (breakType) {
            0 -> "2m Breathing"
            1 -> "5m Reset"
            2 -> "10m Walk"
            else -> customBreakTitle
        }
        val intent = Intent(context, FocusForegroundService::class.java).apply {
            action = FocusForegroundService.ACTION_START
            putExtra(FocusForegroundService.EXTRA_START_TIME, System.currentTimeMillis())
            putExtra(FocusForegroundService.EXTRA_DURATION_MINUTES, (durationSec / 60).coerceAtLeast(1))
            putExtra(FocusForegroundService.EXTRA_DURATION_SECONDS, durationSec)
            putExtra(FocusForegroundService.EXTRA_IS_BREAK_MODE, true)
            putExtra(FocusForegroundService.EXTRA_SESSION_TITLE, label)
        }
        context.startForegroundService(intent)
    }

    fun stopBreakService() {
        val intent = Intent(context, FocusForegroundService::class.java).apply {
            action = FocusForegroundService.ACTION_STOP
        }
        context.startService(intent)
    }

    // Breathing guidance animation
    val infiniteTransition = rememberInfiniteTransition(label = "guided_breathing")
    val breathingScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val breathingGlow by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val breathingText = if (breathingScale > 1.05f) "Exhale gently..." else "Inhale deeply..."

    LaunchedEffect(isRunning, secondsRemaining) {
        if (isRunning && secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining -= 1
        } else if (isRunning && secondsRemaining == 0) {
            isRunning = false
            isCompleted = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkAmoledBg)
    ) {
        // Layer 1: Atmospheric Cyan & Purple Gradient Waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Top-right glowing wave
            val topWave = Path().apply {
                moveTo(width, 0f)
                lineTo(width * 0.15f, 0f)
                cubicTo(
                    width * 0.45f, height * 0.08f,
                    width * 0.75f, height * 0.16f,
                    width, height * 0.22f
                )
                close()
            }
            drawPath(
                path = topWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        PurpleAccent.copy(alpha = 0.22f),
                        CyanAccent.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.8f, 0f),
                    radius = width * 0.8f
                )
            )

            // Bottom-left glowing wave
            val bottomWave = Path().apply {
                moveTo(0f, height)
                lineTo(width * 0.85f, height)
                cubicTo(
                    width * 0.55f, height * 0.88f,
                    width * 0.25f, height * 0.78f,
                    0f, height * 0.82f
                )
                close()
            }
            drawPath(
                path = bottomWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyanAccent.copy(alpha = 0.20f),
                        PurpleAccent.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.2f, height),
                    radius = width * 0.8f
                )
            )
        }

        // Layer 2: Main Screen Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(BreakCardBg)
                        .border(1.dp, BreakCardBorder, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = buildAnnotatedString {
                        append("Mindful ")
                        withStyle(
                            SpanStyle(
                                brush = FocusGradient,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("Break")
                        }
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    ),
                    color = Color.White
                )
            }

            if (isCompleted) {
                // Completed State
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .shadow(24.dp, CircleShape, spotColor = CyanAccent, ambientColor = PurpleAccent)
                        .clip(CircleShape)
                        .background(BreakCardBg)
                        .border(2.dp, FocusSweepGradient, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Mind Reset Complete",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "You broke the infinite dopamine loop. Return to your day with intention and clarity.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 22.sp
                        ),
                        color = BreakTextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }

                Button(
                    onClick = onBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(16.dp, RoundedCornerShape(20.dp), spotColor = CyanAccent),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(FocusGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Return to Focus",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(30.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))

                // Exercise selection tabs (2m Breathing, 5m Reset, 10m Walk, Custom)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val customTabLabel = if (breakType == 3) {
                        if (customBreakSeconds < 60) "${customBreakSeconds}s Custom" else "${customBreakSeconds / 60}m Custom"
                    } else {
                        "Custom"
                    }
                    listOf("2m Breathing", "5m Reset", "10m Walk", customTabLabel).forEachIndexed { index, title ->
                        val isSelected = breakType == index
                        Box(
                            modifier = Modifier
                                .height(46.dp)
                                .then(
                                    if (isSelected) Modifier.shadow(
                                        elevation = 12.dp,
                                        shape = RoundedCornerShape(14.dp),
                                        spotColor = CyanAccent
                                    ) else Modifier
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) FocusGradient else Brush.linearGradient(listOf(BreakCardBg, BreakCardBg))
                                )
                                .border(
                                    width = 1.dp,
                                    brush = if (isSelected) Brush.horizontalGradient(listOf(Color.White, CyanAccent)) else Brush.linearGradient(listOf(BreakCardBorder, BreakCardBorder)),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (index == 3) {
                                        showCustomBreakDialog = true
                                    } else {
                                        if (isRunning) stopBreakService()
                                        breakType = index
                                        secondsRemaining = when (index) {
                                            0 -> 120
                                            1 -> 300
                                            else -> 600
                                        }
                                        isRunning = false
                                    }
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                                color = if (isSelected) Color.White else BreakTextMuted,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Breathing Sphere
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(230.dp)
                            .scale(if (isRunning) breathingScale else 1f)
                            .shadow(
                                elevation = 30.dp,
                                shape = CircleShape,
                                spotColor = CyanAccent.copy(alpha = if (isRunning) breathingGlow else 0.4f),
                                ambientColor = PurpleAccent
                            )
                            .clip(CircleShape)
                            .background(Color(0xFF090D1C))
                            .border(4.dp, FocusSweepGradient, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CyanAccent.copy(alpha = 0.15f))
                                    .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelfImprovement,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val mins = secondsRemaining / 60
                            val secs = secondsRemaining % 60
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-1).sp
                                ),
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (isRunning) "MINDFUL RESET" else "READY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 2.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = CyanAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(34.dp))

                    Text(
                        text = if (isRunning) breathingText else "Press start to begin mindful breathing.",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = if (isRunning) CyanAccent else BreakTextMuted,
                        textAlign = TextAlign.Center
                    )
                }

                // Start / Pause Controls
                Button(
                    onClick = {
                        if (isRunning) {
                            isRunning = false
                            stopBreakService()
                        } else {
                            isRunning = true
                            startBreakService(secondsRemaining)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(16.dp, RoundedCornerShape(20.dp), spotColor = CyanAccent, ambientColor = PurpleAccent),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(FocusGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isRunning) "Pause Exercise" else "Start Exercise",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    // Custom Break Duration Dialog
    if (showCustomBreakDialog) {
        var customMinutes by remember { mutableIntStateOf((customBreakSeconds / 60).coerceIn(1, 30)) }
        var useQuick30s by remember { mutableStateOf(customBreakSeconds < 60) }

        AlertDialog(
            onDismissRequest = { showCustomBreakDialog = false },
            title = {
                Text(
                    text = "Custom Mindful Break",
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
                        text = if (useQuick30s) "30 sec" else "$customMinutes min",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CyanAccent
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = customMinutes.toFloat(),
                        onValueChange = {
                            useQuick30s = false
                            customMinutes = it.toInt().coerceIn(1, 30)
                        },
                        valueRange = 1f..30f,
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
                        OutlinedButton(
                            onClick = { useQuick30s = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (useQuick30s) CyanAccent else BreakCardBorder
                            )
                        ) {
                            Text("30s", color = if (useQuick30s) CyanAccent else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        listOf(-1, 1, 5).forEach { delta ->
                            OutlinedButton(
                                onClick = {
                                    useQuick30s = false
                                    customMinutes = (customMinutes + delta).coerceIn(1, 30)
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, BreakCardBorder)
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
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isRunning) stopBreakService()
                        val newSec = if (useQuick30s) 30 else customMinutes * 60
                        customBreakSeconds = newSec
                        customBreakTitle = if (useQuick30s) "30s Quick Reset" else "${customMinutes}m Custom Break"
                        breakType = 3
                        secondsRemaining = newSec
                        isRunning = false
                        isCompleted = false
                        showCustomBreakDialog = false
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
                        Text("Set Break", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomBreakDialog = false }) {
                    Text("Cancel", color = BreakTextMuted)
                }
            },
            containerColor = Color(0xFF0B1020),
            shape = RoundedCornerShape(24.dp)
        )
    }
}
