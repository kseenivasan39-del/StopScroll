package com.stopscroll.app.ui.intervention

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopscroll.app.domain.blocking.BlockingPolicyEngine
import com.stopscroll.app.domain.models.InterventionAction
import com.stopscroll.app.services.accessibility.AppBlockerAccessibilityService
import com.stopscroll.app.ui.MainActivity
import com.stopscroll.app.ui.apps.AppIconView
import com.stopscroll.app.ui.theme.StopScrollTheme
import com.stopscroll.app.utils.AppUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.cos
import kotlin.math.sin

private val InterventionBg = Color(0xFF050611)
private val InterventionCardBg = Color(0xCC10162B)
private val InterventionCyan = Color(0xFF00E5E5)
private val InterventionPurple = Color(0xFF9146FF)
private val InterventionWarning = Color(0xFFFF3B70)
private val InterventionMuted = Color(0xFFA5AEC8)

@AndroidEntryPoint
class InterventionActivity : ComponentActivity() {

    @Inject
    lateinit var blockingPolicyEngine: BlockingPolicyEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: ""
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "Distracting App"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "Limit Exceeded"
        val usedSeconds = intent.getLongExtra(EXTRA_USED_SECONDS, 0L)
        val dailyLimitMinutes = intent.getIntExtra(EXTRA_DAILY_LIMIT_MINUTES, 30)
        val allowOverride = intent.getBooleanExtra(EXTRA_ALLOW_OVERRIDE, true)

        val appIcon: Drawable? = try {
            if (packageName.isNotBlank()) packageManager.getApplicationIcon(packageName) else null
        } catch (_: Exception) {
            null
        }

        setContent {
            StopScrollTheme(darkTheme = true) {
                InterventionScreen(
                    appName = appName,
                    appIcon = appIcon,
                    reason = reason,
                    usedSeconds = usedSeconds,
                    dailyLimitMinutes = dailyLimitMinutes,
                    allowOverride = allowOverride,
                    onAutoClose = {
                        closeTargetAppAndFinish(packageName, appName, reason)
                    },
                    onIntentionalAccess = {
                        blockingPolicyEngine.grantIntentionalPass(packageName, 5)
                        recordAndFinish(packageName, appName, reason, InterventionAction.INTENTIONAL_OVERRIDE)
                    },
                    onStartFocus = {
                        CoroutineScope(Dispatchers.IO).launch {
                            blockingPolicyEngine.recordIntervention(
                                packageName, appName, reason, InterventionAction.START_FOCUS
                            )
                        }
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

    private fun closeTargetAppAndFinish(
        packageName: String,
        appName: String,
        reason: String
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            blockingPolicyEngine.recordIntervention(
                packageName, appName, reason, InterventionAction.RETURN_HOME
            )
        }
        // Trigger Accessibility GLOBAL_ACTION_HOME to cleanly close the overused app
        AppBlockerAccessibilityService.instance?.performGlobalAction(
            AccessibilityService.GLOBAL_ACTION_HOME
        )
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    private fun recordAndFinish(
        packageName: String,
        appName: String,
        reason: String,
        action: InterventionAction
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            blockingPolicyEngine.recordIntervention(packageName, appName, reason, action)
        }
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "EXTRA_PACKAGE_NAME"
        const val EXTRA_APP_NAME = "EXTRA_APP_NAME"
        const val EXTRA_REASON = "EXTRA_REASON"
        const val EXTRA_USED_SECONDS = "EXTRA_USED_SECONDS"
        const val EXTRA_DAILY_LIMIT_MINUTES = "EXTRA_DAILY_LIMIT_MINUTES"
        const val EXTRA_ALLOW_OVERRIDE = "EXTRA_ALLOW_OVERRIDE"
    }
}

@Composable
fun InterventionScreen(
    appName: String,
    appIcon: Drawable?,
    reason: String,
    usedSeconds: Long,
    dailyLimitMinutes: Int,
    allowOverride: Boolean,
    onAutoClose: () -> Unit,
    onIntentionalAccess: () -> Unit,
    onStartFocus: () -> Unit
) {
    val view = LocalView.current
    val isFocusBlock = dailyLimitMinutes <= 0
    var autoCloseSeconds by remember { mutableIntStateOf(3) }
    var isClosingCancelled by remember { mutableStateOf(false) }

    val progressAnim = remember { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "intervention_fx")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )

    // 3 -> 2 -> 1 automatic app-closing countdown
    LaunchedEffect(isClosingCancelled) {
        if (!isClosingCancelled) {
            progressAnim.snapTo(1f)
            launch {
                progressAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 3000, easing = LinearEasing)
                )
            }
            for (sec in 3 downTo 1) {
                autoCloseSeconds = sec
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                delay(1000L)
                if (isClosingCancelled) return@LaunchedEffect
            }
            autoCloseSeconds = 0
            onAutoClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InterventionBg)
    ) {
        // Ambient AMOLED aurora waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val topWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.24f)
                cubicTo(
                    w * 0.65f + sin(wavePhase) * 35f, h * 0.16f,
                    w * 0.3f, h * 0.28f + cos(wavePhase) * 35f,
                    0f, h * 0.18f
                )
                close()
            }
            drawPath(
                path = topWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        InterventionWarning.copy(alpha = 0.28f),
                        InterventionPurple.copy(alpha = 0.16f),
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
                        InterventionCyan.copy(alpha = 0.18f),
                        InterventionPurple.copy(alpha = 0.18f),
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
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Status Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(InterventionWarning.copy(alpha = 0.14f))
                    .border(1.dp, InterventionWarning.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isFocusBlock) Icons.Rounded.Lock else Icons.Rounded.HourglassBottom,
                    contentDescription = null,
                    tint = InterventionWarning,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isFocusBlock) "DEEP FOCUS SHIELD" else "TIME LIMIT EXCEEDED",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = InterventionWarning
                )
            }

            // Centerpiece: App Icon + 3-2-1 Animated Countdown Ring + Headline
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated 3..2..1 Countdown Ring
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .shadow(
                            elevation = 28.dp,
                            shape = CircleShape,
                            spotColor = InterventionWarning.copy(alpha = 0.6f),
                            ambientColor = InterventionPurple
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 8.dp.toPx()
                        // Track
                        drawArc(
                            color = Color(0x26FFFFFF),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(strokeW / 2, strokeW / 2),
                            size = Size(size.width - strokeW, size.height - strokeW),
                            style = Stroke(width = strokeW)
                        )
                        // Animated countdown arc
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(InterventionWarning, InterventionPurple, InterventionCyan, InterventionWarning)
                            ),
                            startAngle = -90f,
                            sweepAngle = progressAnim.value * 360f,
                            useCenter = false,
                            topLeft = Offset(strokeW / 2, strokeW / 2),
                            size = Size(size.width - strokeW, size.height - strokeW),
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AppIconView(icon = appIcon, appName = appName)
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedContent(
                            targetState = autoCloseSeconds,
                            transitionSpec = {
                                (scaleIn(initialScale = 1.4f) + fadeIn()) togetherWith fadeOut()
                            },
                            label = "countdown_pop"
                        ) { sec ->
                            Text(
                                text = "$sec",
                                fontSize = 52.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "CLOSING IN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            color = InterventionWarning
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = buildAnnotatedString {
                        if (isFocusBlock) {
                            withStyle(SpanStyle(color = Color.White)) { append("Stay in ") }
                            withStyle(SpanStyle(color = InterventionCyan)) { append("Deep Focus") }
                        } else {
                            withStyle(SpanStyle(color = Color.White)) { append("You've used ") }
                            withStyle(SpanStyle(color = InterventionWarning)) { append(appName) }
                            withStyle(SpanStyle(color = Color.White)) { append(" a lot") }
                        }
                    },
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 33.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isFocusBlock) {
                        "$appName is silenced during your focus session.\nClosing automatically in $autoCloseSeconds s..."
                    } else {
                        "You crossed your ${dailyLimitMinutes}m daily limit.\nClosing $appName automatically in $autoCloseSeconds s..."
                    },
                    fontSize = 15.sp,
                    color = InterventionMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )

                if (!isFocusBlock) {
                    Spacer(modifier = Modifier.height(22.dp))

                    // Usage vs Limit Glass Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(InterventionCardBg)
                            .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(20.dp))
                            .padding(vertical = 16.dp, horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "TODAY'S USAGE",
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold,
                                color = InterventionMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = AppUtils.formatDurationCompact(usedSeconds),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = InterventionWarning
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .width(1.dp)
                                .background(Color(0x26FFFFFF))
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "DAILY LIMIT",
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold,
                                color = InterventionMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${dailyLimitMinutes}m",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = InterventionCyan
                            )
                        }
                    }
                }
            }

            // Bottom Action Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        isClosingCancelled = true
                        onAutoClose()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(14.dp, RoundedCornerShape(18.dp), spotColor = InterventionCyan),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(listOf(InterventionCyan, InterventionPurple)),
                                RoundedCornerShape(18.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Close $appName Now",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        isClosingCancelled = true
                        onStartFocus()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = InterventionCardBg
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = InterventionCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start a Focus Session",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }

                if (allowOverride) {
                    TextButton(
                        onClick = {
                            isClosingCancelled = true
                            onIntentionalAccess()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "I need 5 more mins intentionally",
                            color = InterventionMuted,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Strict mode active • Auto-closing",
                            color = InterventionWarning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
