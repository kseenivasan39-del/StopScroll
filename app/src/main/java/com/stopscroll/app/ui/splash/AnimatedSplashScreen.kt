package com.stopscroll.app.ui.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

val DarkAmoledBg = Color(0xFF050611)
val CyanAccent = Color(0xFF00E5FF)
val PurpleAccent = Color(0xFFA855F7)
val DeepPurple = Color(0xFF7E22CE)
val MintCyan = Color(0xFF00F5D4)

@OptIn(ExperimentalTextApi::class)
@Composable
fun AnimatedSplashScreen(
    onInitializationComplete: () -> Unit
) {
    // Stage Animators
    val bgAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.4f) }
    val ringSweep = remember { Animatable(0f) }
    val pauseBarsScale = remember { Animatable(0f) }
    val rippleScale = remember { Animatable(0.8f) }
    val rippleAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(30f) }
    val textAlpha = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val loadingProgress = remember { Animatable(0f) }

    // Infinite transitions for continuous fluid breathing & wave motion
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_motion")
    
    // Continuous rotation of the outer gradient ring
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )

    // Pulsing glow around the pause bars
    val pauseGlow by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pause_glow"
    )

    // Floating ambient wave phase
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    // Coordinated Timeline Sequence
    LaunchedEffect(Unit) {
        // 0.0 - 0.5s: Dark background & waves fade in
        bgAlpha.animateTo(1f, animationSpec = tween(500, easing = FastOutSlowInEasing))

        // 0.5 - 1.2s: Circular logo scales up & ring draws itself
        launch {
            logoScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow))
        }
        launch {
            ringSweep.animateTo(360f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        }

        // 1.2 - 1.8s: Pause bars scale in + expanding ripple begins
        delay(600)
        launch {
            pauseBarsScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
        }
        launch {
            rippleScale.animateTo(1.6f, animationSpec = tween(1200, easing = EaseOutQuad))
        }
        launch {
            rippleAlpha.animateTo(0.4f, animationSpec = tween(400))
            rippleAlpha.animateTo(0f, animationSpec = tween(800, easing = EaseOutQuad))
        }

        // 1.8 - 2.5s: StopScroll brand title slides up and fades in
        delay(500)
        launch {
            textOffsetY.animateTo(0f, animationSpec = tween(600, easing = EaseOutCubic))
            textAlpha.animateTo(1f, animationSpec = tween(600))
        }
        delay(200)
        launch {
            taglineAlpha.animateTo(1f, animationSpec = tween(500))
        }

        // 2.5s onward: Loading progress smoothly animates to 100%
        delay(400)
        loadingProgress.animateTo(1f, animationSpec = tween(1400, easing = FastOutSlowInEasing))

        // Completion callback
        delay(300)
        onInitializationComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkAmoledBg)
            .alpha(bgAlpha.value)
    ) {
        // Layer 1: Ambient Corner Gradient Aurora Waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Top-left flowing cyan/purple wave
            val pathTop = Path().apply {
                moveTo(0f, 0f)
                lineTo(width * 0.85f, 0f)
                cubicTo(
                    width * 0.6f + sin(wavePhase) * 40f, height * 0.12f,
                    width * 0.2f, height * 0.22f + cos(wavePhase) * 50f,
                    0f, height * 0.35f
                )
                close()
            }
            drawPath(
                path = pathTop,
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyanAccent.copy(alpha = 0.28f),
                        PurpleAccent.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.1f, height * 0.05f),
                    radius = width * 0.85f
                )
            )

            // Bottom-right flowing purple/cyan wave
            val pathBottom = Path().apply {
                moveTo(width, height)
                lineTo(width * 0.15f, height)
                cubicTo(
                    width * 0.4f + cos(wavePhase) * 50f, height * 0.88f,
                    width * 0.8f, height * 0.78f + sin(wavePhase) * 40f,
                    width, height * 0.65f
                )
                close()
            }
            drawPath(
                path = pathBottom,
                brush = Brush.radialGradient(
                    colors = listOf(
                        DeepPurple.copy(alpha = 0.35f),
                        CyanAccent.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.9f, height * 0.95f),
                    radius = width * 0.9f
                )
            )

            // Subtle background dust particles
            for (i in 0..18) {
                val px = (width * ((i * 37) % 100) / 100f)
                val py = (height * ((i * 61) % 100) / 100f) + sin(wavePhase + i) * 15f
                drawCircle(
                    color = if (i % 2 == 0) CyanAccent.copy(alpha = 0.12f) else PurpleAccent.copy(alpha = 0.12f),
                    radius = (2f + (i % 3)),
                    center = Offset(px, py)
                )
            }
        }

        // Layer 2: Main Centered Brand Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Centered Logo with Ripple & Glowing Rotating Ring
            Box(
                modifier = Modifier
                    .size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                // Expanding Soft Ripple Ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (rippleAlpha.value > 0f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(CyanAccent.copy(alpha = rippleAlpha.value), Color.Transparent),
                                radius = size.minDimension / 2f
                            ),
                            radius = (size.minDimension / 2f) * rippleScale.value
                        )
                    }
                }

                // Rotating Glowing Gradient Ring & Pause Bars
                Canvas(
                    modifier = Modifier
                        .size(130.dp)
                ) {
                    val strokeWidth = 8.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val arcSize = Size(diameter, diameter)
                    val arcOffset = Offset(strokeWidth / 2f, strokeWidth / 2f)

                    // Draw Rotating Gradient Arc Ring
                    rotate(degrees = ringRotation) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    CyanAccent,
                                    PurpleAccent,
                                    DeepPurple,
                                    CyanAccent
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = ringSweep.value,
                            useCenter = false,
                            topLeft = arcOffset,
                            size = arcSize,
                            style = Stroke(
                                width = strokeWidth,
                                cap = StrokeCap.Round
                            )
                        )
                    }

                    // Draw Two Centered Pause Bars
                    val barWidth = 9.dp.toPx() * pauseBarsScale.value
                    val barHeight = 44.dp.toPx() * pauseBarsScale.value
                    val barSpacing = 11.dp.toPx()
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                    // Left Bar (Glowing Mint Cyan)
                    drawRoundRect(
                        color = MintCyan.copy(alpha = pauseGlow),
                        topLeft = Offset(centerX - barSpacing - barWidth, centerY - (barHeight / 2f)),
                        size = Size(barWidth, barHeight),
                        cornerRadius = cornerRadius
                    )

                    // Right Bar (Glowing Mint Cyan)
                    drawRoundRect(
                        color = MintCyan.copy(alpha = pauseGlow),
                        topLeft = Offset(centerX + barSpacing, centerY - (barHeight / 2f)),
                        size = Size(barWidth, barHeight),
                        cornerRadius = cornerRadius
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Brand Typography: "Stop" (White) + "Scroll" (Cyan-Purple Gradient)
            val brandText = buildAnnotatedString {
                withStyle(
                    style = SpanStyle(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp,
                        letterSpacing = (-0.5).sp
                    )
                ) {
                    append("Stop")
                }
                withStyle(
                    style = SpanStyle(
                        brush = Brush.horizontalGradient(
                            listOf(CyanAccent, PurpleAccent)
                        ),
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp,
                        letterSpacing = (-0.5).sp
                    )
                ) {
                    append("Scroll")
                }
            }

            Text(
                text = brandText,
                modifier = Modifier
                    .offset(y = textOffsetY.value.dp)
                    .alpha(textAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tagline: "Break the endless scroll"
            Text(
                text = "Break the endless scroll",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp
                ),
                color = Color(0xFF94A3B8),
                modifier = Modifier.alpha(taglineAlpha.value)
            )

            Spacer(modifier = Modifier.height(56.dp))

            // Minimalist Glowing Loading Bar with Shimmer & Percentage Counter
            val progressPercent = (loadingProgress.value * 100).toInt()

            Row(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .alpha(taglineAlpha.value),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Sleek Gradient Progress Track
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1E1F30))
                ) {
                    // Animated Fill Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(loadingProgress.value)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(CyanAccent, PurpleAccent)
                                )
                            )
                    )
                }

                // Percentage Text Counter
                Text(
                    text = "$progressPercent%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}
