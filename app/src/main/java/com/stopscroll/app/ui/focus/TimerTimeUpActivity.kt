package com.stopscroll.app.ui.focus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopscroll.app.ui.MainActivity
import com.stopscroll.app.ui.theme.StopScrollTheme
import kotlin.math.cos
import kotlin.math.sin

class TimerTimeUpActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionTitle = intent.getStringExtra(EXTRA_SESSION_TITLE) ?: "Deep Focus"
        val durationLabel = intent.getStringExtra(EXTRA_DURATION_LABEL) ?: "25m"
        val isBreakMode = intent.getBooleanExtra(EXTRA_IS_BREAK_MODE, false)

        setContent {
            StopScrollTheme(darkTheme = true) {
                TimerTimeUpScreen(
                    sessionTitle = sessionTitle,
                    durationLabel = durationLabel,
                    isBreakMode = isBreakMode,
                    onDone = {
                        val mainIntent = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        startActivity(mainIntent)
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_SESSION_TITLE = "EXTRA_SESSION_TITLE"
        const val EXTRA_DURATION_LABEL = "EXTRA_DURATION_LABEL"
        const val EXTRA_IS_BREAK_MODE = "EXTRA_IS_BREAK_MODE"
    }
}

@Composable
fun TimerTimeUpScreen(
    sessionTitle: String,
    durationLabel: String,
    isBreakMode: Boolean,
    onDone: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "timeup_fx")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkAmoledBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val topWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.22f)
                cubicTo(
                    w * 0.65f + sin(wavePhase) * 35f, h * 0.14f,
                    w * 0.3f, h * 0.26f + cos(wavePhase) * 35f,
                    0f, h * 0.18f
                )
                close()
            }
            drawPath(
                path = topWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyanAccent.copy(alpha = 0.28f),
                        PurpleAccent.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, 0f),
                    radius = w * 0.9f
                )
            )

            val bottomWave = Path().apply {
                moveTo(0f, h)
                lineTo(w, h)
                lineTo(w, h * 0.78f)
                cubicTo(
                    w * 0.6f + cos(wavePhase) * 35f, h * 0.88f,
                    w * 0.25f, h * 0.76f + sin(wavePhase) * 30f,
                    0f, h * 0.86f
                )
                close()
            }
            drawPath(
                path = bottomWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        PurpleAccent.copy(alpha = 0.22f),
                        CyanAccent.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h),
                    radius = w * 0.9f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top badge
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(CyanAccent.copy(alpha = 0.14f))
                    .border(1.dp, CyanAccent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isBreakMode) Icons.Rounded.SelfImprovement else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = sessionTitle.uppercase() + " COMPLETE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = CyanAccent
                )
            }

            // Centerpiece
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .scale(pulseScale)
                        .shadow(
                            elevation = 32.dp,
                            shape = CircleShape,
                            spotColor = CyanAccent.copy(alpha = 0.65f),
                            ambientColor = PurpleAccent
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(CyanAccent.copy(alpha = 0.25f), Color(0xFF0B1020))
                            )
                        )
                        .border(3.dp, FocusSweepGradient, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlarmOn,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(72.dp)
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White)) { append("Time's ") }
                        withStyle(SpanStyle(brush = FocusGradient)) { append("Up!") }
                    },
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (isBreakMode) {
                        "Your $durationLabel $sessionTitle is finished.\nReturn to your day with clarity and intention."
                    } else {
                        "Awesome work! You completed your $durationLabel $sessionTitle session distraction-free."
                    },
                    fontSize = 15.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            }

            // Action Button
            Button(
                onClick = onDone,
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
                        .background(FocusGradient, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Continue",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}
