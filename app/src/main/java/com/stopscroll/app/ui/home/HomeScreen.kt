package com.stopscroll.app.ui.home

import android.graphics.drawable.Drawable
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.stopscroll.app.domain.models.InstalledApp
import com.stopscroll.app.ui.apps.AppIconView
import com.stopscroll.app.ui.apps.ReusableAppHeader
import com.stopscroll.app.utils.AppUtils
import kotlin.math.cos
import kotlin.math.sin

// Precise design system colors matching 2026 futuristic AMOLED UI
val HomeMainBg = Color(0xFF050611)
val HomeCardBg = Color(0xBF10172B) // rgba(16, 23, 43, 0.75)
val HomeCardSecondaryBg = Color(0xFF11172B)
val HomeCyan = Color(0xFF00E5E5)
val HomeBlue = Color(0xFF278DFF)
val HomePurple = Color(0xFF9146FF)
val HomePink = Color(0xFFE83DFF)
val HomeWarningRed = Color(0xFFFF3B70)
val HomeSuccessGreen = Color(0xFF00DCA5)
val HomeTextMuted = Color(0xFFA5AEC8)
val HomeCardBorder = Color(0x3300E5E5) // subtle glowing cyan border

val HomeHeaderGradient = Brush.horizontalGradient(
    listOf(HomeCyan, HomeBlue, HomePurple)
)

val HomeButtonGradient = Brush.horizontalGradient(
    listOf(HomeCyan, HomeBlue, HomePurple)
)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToFocus: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val dailyStats by viewModel.dailyStats.collectAsState()
    val monitoredApps by viewModel.monitoredApps.collectAsState()
    val isFocusActive by viewModel.isFocusActive.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshData()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeMainBg)
    ) {
        // Ambient Hardware-accelerated static corner glow waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Top-right glowing gradient wave
            val topWave = Path().apply {
                moveTo(width, 0f)
                lineTo(width * 0.15f, 0f)
                cubicTo(
                    width * 0.45f, height * 0.07f,
                    width * 0.75f, height * 0.16f,
                    width, height * 0.20f
                )
                close()
            }
            drawPath(
                path = topWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        HomePurple.copy(alpha = 0.22f),
                        HomeCyan.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.80f, 0f),
                    radius = width * 0.75f
                )
            )

            // Bottom-left glowing gradient wave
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
                        HomeCyan.copy(alpha = 0.20f),
                        HomePurple.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.2f, height),
                    radius = width * 0.8f
                )
            )
        }

        // Main Dashboard Content
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 130.dp)
        ) {
            item { Spacer(modifier = Modifier.height(10.dp)) }

            // 1. Top Brand Header (StopScroll Logo + Bell)
            item {
                ReusableAppHeader()
            }

            // 2. Hero Section: "Time to Unwind" / "Reclaim Your Focus" + Settings Gear
            item {
                HomeHeroSection(onNavigateToSettings = onNavigateToSettings)
            }

            // 3. Monitored Social Usage Card (Holographic Card with Target pill, Gradient bar, % Used)
            item {
                val monitoredSeconds = dailyStats?.monitoredAppTimeSeconds ?: 0L
                val allowedMinutes = (dailyStats?.allowedDailyLimitMinutes ?: 60).coerceAtLeast(1)
                val allowedSeconds = allowedMinutes * 60L
                val usagePercentage = ((monitoredSeconds.toFloat() / allowedSeconds.toFloat()) * 100f).toInt()
                val isExceeded = usagePercentage > 100
                val remainingSeconds = (allowedSeconds - monitoredSeconds).coerceAtLeast(0L)

                MonitoredSocialUsageCard(
                    monitoredSeconds = monitoredSeconds,
                    targetMinutes = allowedMinutes,
                    remainingSeconds = remainingSeconds,
                    percentage = usagePercentage,
                    isExceeded = isExceeded
                )
            }

            // 4. Four Wellness Statistic Cards (2x2 Grid)
            item {
                WellnessStatsGrid(
                    appOpens = dailyStats?.appOpenCount ?: 0,
                    timeSavedMinutes = dailyStats?.timeReclaimedMinutes ?: 0,
                    interventions = dailyStats?.interventionsTriggered ?: 0,
                    focusStreakDays = dailyStats?.streakDays ?: 1
                )
            }

            // 5. Start Deep Focus Button (Full-width Gradient Button)
            item {
                StartDeepFocusButton(
                    isFocusActive = isFocusActive,
                    onClick = onNavigateToFocus
                )
            }

            // 6. Monitored Apps Section (Header with Manage -> and Horizontal Scrollable App Cards)
            item {
                MonitoredAppsSection(
                    monitoredApps = monitoredApps,
                    onNavigateToApps = onNavigateToApps
                )
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------
// 2. HERO SECTION
// ---------------------------------------------------------------------------
@Composable
fun HomeHeroSection(
    onNavigateToSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            // Cyan Leaf Icon
            Icon(
                imageVector = Icons.Rounded.Eco,
                contentDescription = null,
                tint = HomeCyan,
                modifier = Modifier.size(28.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                    text = "Time to Unwind",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    ),
                    color = HomeCyan
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildAnnotatedString {
                        append("Reclaim Your ")
                        withStyle(
                            SpanStyle(
                                brush = Brush.horizontalGradient(listOf(HomeCyan, HomePurple, HomePink)),
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("Focus")
                        }
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = Color.White
                )
            }
        }

        // Glowing Gear Shortcut to Settings/Profile
        Box(
            modifier = Modifier
                .size(42.dp)
                .shadow(12.dp, CircleShape, spotColor = HomeCyan, ambientColor = HomePurple)
                .clip(CircleShape)
                .background(Color(0xFF0F1E36))
                .border(1.dp, HomeCyan.copy(alpha = 0.5f), CircleShape)
                .clickable(onClick = onNavigateToSettings),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = HomeCyan,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 3. MONITORED SOCIAL USAGE CARD
// ---------------------------------------------------------------------------
@Composable
fun MonitoredSocialUsageCard(
    monitoredSeconds: Long,
    targetMinutes: Int,
    remainingSeconds: Long,
    percentage: Int,
    isExceeded: Boolean
) {
    val cardBorder = if (isExceeded) {
        HomeWarningRed.copy(alpha = 0.5f)
    } else {
        HomeCardBorder
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(HomeCardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Row: Bar chart icon + MONITORED SOCIAL USAGE
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = HomeCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "MONITORED SOCIAL USAGE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = HomeTextMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main Stat Row: "1h 44m" + Pill Target badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Large Gradient Usage Duration
                Text(
                    text = AppUtils.formatDurationCompact(monitoredSeconds),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (isExceeded) HomeWarningRed else Color.White
                )

                // Pill Target Badge: Target: 115m
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF0F1E36))
                        .border(1.dp, HomeCyan.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.TrackChanges,
                            contentDescription = null,
                            tint = HomeCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Target: ${targetMinutes}m",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HomeCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Progress Bar (Pink to Purple to Cyan gradient)
            val visualProgress = (percentage / 100f).coerceIn(0f, 1f)
            val progressBrush = if (isExceeded) {
                Brush.horizontalGradient(listOf(HomePurple, HomeWarningRed))
            } else {
                Brush.horizontalGradient(listOf(HomePink, HomePurple, HomeCyan))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF141A30))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(visualProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(progressBrush)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Subtext: Remaining / Exceeded + % Used
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hourglass icon + Remaining/Exceeded text
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassEmpty,
                        contentDescription = null,
                        tint = HomeTextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isExceeded) {
                            val exceededMins = ((monitoredSeconds - (targetMinutes * 60L)) / 60L).coerceAtLeast(1)
                            "${exceededMins}m exceeded today"
                        } else {
                            "${AppUtils.formatDurationCompact(remainingSeconds)} remaining today"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = if (isExceeded) HomeWarningRed else HomeTextMuted
                    )
                }

                // % Used tag
                Text(
                    text = "$percentage% used",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = if (isExceeded) HomeWarningRed else if (percentage >= 80) HomePink else HomeCyan
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. FOUR WELLNESS STATISTIC CARDS (2x2 Grid)
// ---------------------------------------------------------------------------
@Composable
fun WellnessStatsGrid(
    appOpens: Int,
    timeSavedMinutes: Int,
    interventions: Int,
    focusStreakDays: Int
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: App Opens & Time Saved
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: App Opens
            WellnessStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Smartphone,
                iconTint = HomeCyan,
                iconBg = Color(0xFF0E2538),
                value = "$appOpens",
                label = "App Opens",
                trend = "-18%",
                isPositiveTrend = true
            )

            // Card 2: Time Saved
            WellnessStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Layers,
                iconTint = HomeCyan,
                iconBg = Color(0xFF0E2538),
                value = "${timeSavedMinutes}m",
                label = "Time Saved",
                showUpArrow = true
            )
        }

        // Row 2: Interventions & Focus Streak
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 3: Interventions
            WellnessStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.PanTool,
                iconTint = Color(0xFFFF9800), // Amber/Orange
                iconBg = Color(0xFF38260E),
                value = "$interventions",
                label = "Interventions",
                trend = "-",
                isNeutral = true
            )

            // Card 4: Focus Streak
            WellnessStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.LocalFireDepartment,
                iconTint = HomePurple,
                iconBg = Color(0xFF2B1446),
                value = "$focusStreakDays Days",
                label = "Focus Streak",
                showUpArrow = true,
                badgeColor = HomePurple
            )
        }
    }
}

@Composable
fun WellnessStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    value: String,
    label: String,
    trend: String? = null,
    isPositiveTrend: Boolean = false,
    isNeutral: Boolean = false,
    showUpArrow: Boolean = false,
    badgeColor: Color = HomeSuccessGreen
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(HomeCardBg)
            .border(1.dp, HomeCardBorder, RoundedCornerShape(20.dp))
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Row: Icon + Right badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Icon in rounded square container
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg)
                        .border(1.dp, iconTint.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Right-side indicator (e.g. green pill badge "-18%", or circle arrow)
                if (trend != null) {
                    if (isNeutral) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF161F35)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "-",
                                color = HomeTextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(HomeSuccessGreen.copy(alpha = 0.15f))
                                .border(1.dp, HomeSuccessGreen.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = HomeSuccessGreen,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = trend,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HomeSuccessGreen
                                )
                            }
                        }
                    }
                } else if (showUpArrow) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.2f))
                            .border(1.dp, badgeColor.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom: Label + Large Value underneath
            Text(
                text = label,
                fontSize = 12.sp,
                color = HomeTextMuted,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 5. START DEEP FOCUS BUTTON
// ---------------------------------------------------------------------------
@Composable
fun StartDeepFocusButton(
    isFocusActive: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(16.dp, RoundedCornerShape(28.dp), spotColor = HomeCyan, ambientColor = HomePurple)
            .clip(RoundedCornerShape(28.dp))
            .background(HomeButtonGradient)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isFocusActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isFocusActive) "Focus Session In Progress" else "Start Deep Focus",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 6. MONITORED APPS SECTION
// ---------------------------------------------------------------------------
@Composable
fun MonitoredAppsSection(
    monitoredApps: List<InstalledApp>,
    onNavigateToApps: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Section Title: Grid icon + "Monitored Apps" + "Manage ->"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = HomeCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Monitored Apps",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onNavigateToApps)
            ) {
                Text(
                    text = "Manage",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeCyan
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = "Manage",
                    tint = HomeCyan,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Horizontal Scrollable Row of App Cards + "Add App" card
        val scrollState = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            monitoredApps.forEach { app ->
                MonitoredAppHomeCard(
                    app = app,
                    onClick = onNavigateToApps
                )
            }

            // "Add App" Card with Plus Icon
            AddAppHomeCard(onClick = onNavigateToApps)
        }
    }
}

@Composable
fun MonitoredAppHomeCard(
    app: InstalledApp,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(82.dp)
            .clickable(onClick = onClick)
    ) {
        // App Icon Container
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(HomeCardBg)
                .border(1.dp, HomeCardBorder, RoundedCornerShape(20.dp))
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            AppIconView(icon = app.icon, appName = app.appName)
        }

        Spacer(modifier = Modifier.height(6.dp))

        // App Name
        Text(
            text = app.appName,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(2.dp))

        // App Limit (e.g. "30m limit")
        Text(
            text = "${app.dailyLimitMinutes}m limit",
            fontSize = 11.sp,
            color = HomeTextMuted,
            maxLines = 1
        )
    }
}

@Composable
fun AddAppHomeCard(onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(82.dp)
            .clickable(onClick = onClick)
    ) {
        // Plus Container
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(HomeCardBg)
                .border(1.dp, HomeCardBorder, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add App",
                tint = HomeTextMuted,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Add App",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = HomeTextMuted,
            maxLines = 1
        )
    }
}
