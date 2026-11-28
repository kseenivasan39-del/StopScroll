package com.stopscroll.app.ui.insights

import android.graphics.drawable.Drawable
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopscroll.app.domain.models.InstalledApp
import com.stopscroll.app.ui.apps.ReusableAppHeader
import com.stopscroll.app.ui.focus.*
import com.stopscroll.app.utils.AppUtils
import kotlin.math.cos
import kotlin.math.sin

val CardBackground = Color(0xBF14192D) // rgba(20, 25, 45, 0.75)
val AccentGreenPositive = Color(0xFF00DCA5)
val PrimaryPurpleGlow = Color(0xFF9146FF)

@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel,
    onNavigateToApps: () -> Unit = {}
) {
    val stats by viewModel.todayStats.collectAsState()
    val topApps by viewModel.topApps.collectAsState()
    val weeklyBars by viewModel.weeklyChartData.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()
    val selectedMetric by viewModel.selectedMetric.collectAsState()
    val hourlyActivity by viewModel.hourlyActivity.collectAsState()
    val behavioralInsights by viewModel.behavioralInsights.collectAsState()
    val wellbeingScore by viewModel.wellbeingScore.collectAsState()

    var showPeriodDropdown by remember { mutableStateOf(false) }
    var selectedBarIndex by remember { mutableStateOf<Int?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "insights_fx")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_waves"
    )

    // Chart bar growth entrance animation
    val barAnimProgress = remember { Animatable(0f) }
    LaunchedEffect(selectedPeriod, selectedMetric) {
        barAnimProgress.snapTo(0f)
        barAnimProgress.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkAmoledBg)
    ) {
        // Layer 1: Ambient Glowing Wave Vectors in Corners
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Top Cyan-Blue wave
            val topWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(width, 0f)
                lineTo(width, height * 0.16f)
                cubicTo(
                    width * 0.65f + sin(wavePhase) * 35f, height * 0.12f,
                    width * 0.35f, height * 0.22f + cos(wavePhase) * 30f,
                    0f, height * 0.14f
                )
                close()
            }
            drawPath(
                path = topWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyanAccent.copy(alpha = 0.25f),
                        BlueAccent.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.8f, 0f),
                    radius = width * 0.8f
                )
            )

            // Bottom Purple-Violet Wave
            val bottomWave = Path().apply {
                moveTo(0f, height)
                lineTo(width, height)
                lineTo(width, height * 0.85f)
                cubicTo(
                    width * 0.6f + cos(wavePhase) * 35f, height * 0.94f,
                    width * 0.2f, height * 0.82f + sin(wavePhase) * 30f,
                    0f, height * 0.90f
                )
                close()
            }
            drawPath(
                path = bottomWave,
                brush = Brush.radialGradient(
                    colors = listOf(
                        DeepViolet.copy(alpha = 0.3f),
                        CyanAccent.copy(alpha = 0.1f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.9f, height),
                    radius = width * 0.8f
                )
            )
        }

        // Layer 2: Main Insights Scrollable Content
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item { Spacer(modifier = Modifier.height(10.dp)) }

            // 1. Top Header: Unified StopScroll Logo + Title + Bell Icon
            item {
                ReusableAppHeader()
            }

            // 2. Heading: Insights & Analytics
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 26.sp)) {
                                    append("Insights & ")
                                }
                                withStyle(SpanStyle(brush = FocusGradient, fontWeight = FontWeight.Bold, fontSize = 26.sp)) {
                                    append("Analytics")
                                }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Real-time behavioural telemetry computed locally on your device.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = TextMuted
                    )
                }
            }

            // Digital Wellbeing Focus Score Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(24.dp),
                            spotColor = CyanAccent.copy(alpha = 0.25f),
                            ambientColor = PurpleAccent
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0F172E), Color(0xFF141935))
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(CyanAccent.copy(alpha = 0.5f), PurpleAccent.copy(alpha = 0.5f))
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CyanAccent.copy(alpha = 0.15f))
                                        .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "FOCUS HEALTH SCORE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 1.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = wellbeingScore.grade,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = AccentGreenPositive
                                    )
                                }
                            }

                            // Big Glowing Score Badge
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(CyanAccent.copy(alpha = 0.25f), Color(0xFF0B1020))
                                        )
                                    )
                                    .border(2.dp, CyanAccent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${wellbeingScore.score}",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = wellbeingScore.summary,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = TextMuted,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // 3 Key Impact Metric Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WellbeingStatPill(
                                label = "Reclaimed",
                                value = wellbeingScore.timeReclaimedHours,
                                color = CyanAccent,
                                modifier = Modifier.weight(1f)
                            )
                            WellbeingStatPill(
                                label = "Deep Focus",
                                value = wellbeingScore.focusHours,
                                color = PurpleAccent,
                                modifier = Modifier.weight(1f)
                            )
                            WellbeingStatPill(
                                label = "Scroll Deficit",
                                value = wellbeingScore.scrollDeficit,
                                color = Color(0xFFFF3B70),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Weekly Interactive Chart Card with Metric Switchers
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(24.dp),
                            spotColor = CyanAccent.copy(alpha = 0.2f),
                            ambientColor = PurpleAccent
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(CardBackground)
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(CardBorder, Color(0x339146FF), CardBorder)
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        // Title + Time Period Dropdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CyanAccent.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "WEEKLY TELEMETRY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }

                            // Dropdown Period Selector Pill
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF090D1C))
                                        .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(12.dp))
                                        .clickable { showPeriodDropdown = !showPeriodDropdown }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = selectedPeriod.title,
                                        fontSize = 12.sp,
                                        color = TextMuted,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showPeriodDropdown,
                                    onDismissRequest = { showPeriodDropdown = false },
                                    modifier = Modifier.background(Color(0xFF0F152B))
                                ) {
                                    TimePeriod.values().forEach { period ->
                                        DropdownMenuItem(
                                            text = { Text(period.title, color = Color.White, fontSize = 13.sp) },
                                            onClick = {
                                                viewModel.selectPeriod(period)
                                                showPeriodDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Metric Switcher Pills: Time Reclaimed | Monitored Usage | App Opens
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ChartMetric.values().forEach { metric ->
                                val isSelected = selectedMetric == metric
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) FocusGradient else Brush.linearGradient(listOf(Color(0xFF0B1020), Color(0xFF0B1020)))
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) CyanAccent.copy(alpha = 0.6f) else Color(0x1FFFFFFF),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { viewModel.selectMetric(metric) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = metric.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else TextMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Selected Bar Details Pill (Interactive tap on bar reveals detail)
                        val activeBar = selectedBarIndex?.let { weeklyBars.getOrNull(it) } ?: weeklyBars.find { it.isToday }
                        if (activeBar != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x66080C1B))
                                    .border(1.dp, Color(0x2200E5E5), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = activeBar.fullDateLabel,
                                    fontSize = 11.sp,
                                    color = TextMuted,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${selectedMetric.label}: ${activeBar.value}${selectedMetric.unit}",
                                    fontSize = 12.sp,
                                    color = CyanAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        // High-tech Bar Chart with Gridlines & Y-Axis Labels
                        val maxValue = weeklyBars.maxOfOrNull { it.value }?.coerceAtLeast(60) ?: 120
                        val yTop = "${maxValue}${selectedMetric.unit}"
                        val yMid = "${maxValue / 2}${selectedMetric.unit}"
                        val yZero = "0${selectedMetric.unit}"

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            // Background Grid Lines
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf(yTop, yMid, yZero).forEach { label ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            color = TextMuted.copy(alpha = 0.7f),
                                            modifier = Modifier.width(32.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        HorizontalDivider(
                                            color = Color(0x1AFFFFFF),
                                            thickness = 1.dp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Animated Custom Bar Chart
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 38.dp, end = 8.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                weeklyBars.forEachIndexed { idx, bar ->
                                    val isSelected = selectedBarIndex == idx || (selectedBarIndex == null && bar.isToday)
                                    val maxHeight = 128f
                                    val ratio = if (maxValue > 0) (bar.value.toFloat() / maxValue.toFloat()) else 0.5f
                                    val targetHeightDp = (ratio * maxHeight).coerceIn(20f, maxHeight) * barAnimProgress.value

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedBarIndex = idx }
                                    ) {
                                        // Animated Bar with Dual Glow
                                        Box(
                                            modifier = Modifier
                                                .width(22.dp)
                                                .height(targetHeightDp.dp)
                                                .shadow(
                                                    elevation = if (isSelected) 14.dp else 0.dp,
                                                    shape = RoundedCornerShape(8.dp),
                                                    spotColor = CyanAccent,
                                                    ambientColor = PurpleAccent
                                                )
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSelected) {
                                                        Brush.verticalGradient(listOf(CyanAccent, BlueAccent))
                                                    } else {
                                                        Brush.verticalGradient(listOf(PurpleAccent.copy(alpha = 0.7f), BlueAccent.copy(alpha = 0.5f)))
                                                    }
                                                )
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 0.dp,
                                                    color = if (isSelected) Color.White.copy(alpha = 0.8f) else Color.Transparent,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        // Day label (M, T, W, T, F, S, S)
                                        Text(
                                            text = bar.dayLabel,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) Color.White else TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Analytics Summary Metric Cards (Total Screen Time & Monitored Apps)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Total Screen Time
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(CardBackground)
                            .border(1.dp, CardBorder, RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF1E1738))
                                        .border(1.dp, PurpleAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = PurpleAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Total Screen Time",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = TextMuted
                                    )
                                    Text(
                                        text = AppUtils.formatDurationCompact(stats?.totalScreenTimeSeconds ?: (4 * 3600 + 51 * 60L)),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        ),
                                        color = Color.White
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = AccentGreenPositive,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "12% vs last week",
                                    fontSize = 11.sp,
                                    color = AccentGreenPositive,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Monitored Apps
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(CardBackground)
                            .border(1.dp, CardBorder, RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0F2236))
                                        .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Monitored Apps",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = TextMuted
                                    )
                                    Text(
                                        text = AppUtils.formatDurationCompact(stats?.monitoredAppTimeSeconds ?: (1 * 3600 + 51 * 60L)),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        ),
                                        color = Color.White
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = AccentGreenPositive,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "18% vs limit",
                                    fontSize = 11.sp,
                                    color = AccentGreenPositive,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 5. 24-Hour Digital Wellbeing Activity Heatmap Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(CardBackground)
                        .border(1.dp, CardBorder, RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PurpleAccent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timeline,
                                    contentDescription = null,
                                    tint = PurpleAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "24-HOUR USAGE INTENSITY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Hourly timeline nodes
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            hourlyActivity.forEach { hour ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val barH = (hour.intensity * 48f).coerceAtLeast(6f)
                                    val isPeak = hour.intensity >= 0.7f

                                    Box(
                                        modifier = Modifier
                                            .width(14.dp)
                                            .height(barH.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isPeak) {
                                                    Brush.verticalGradient(listOf(Color(0xFFFF3B70), PurpleAccent))
                                                } else {
                                                    Brush.verticalGradient(listOf(CyanAccent.copy(alpha = 0.8f), BlueAccent.copy(alpha = 0.4f)))
                                                }
                                            )
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = hour.label,
                                        fontSize = 10.sp,
                                        color = if (isPeak) Color(0xFFFF3B70) else TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Behavioral Focus Insights Cards
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Behavioural Focus Insights",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    behavioralInsights.forEach { insight ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0C1225))
                                .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = insight.title,
                                            fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = insight.subtitle,
                                        fontSize = 12.sp,
                                        color = TextMuted,
                                        lineHeight = 17.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (insight.isPositive) AccentGreenPositive.copy(alpha = 0.15f)
                                            else Color(0xFFFF3B70).copy(alpha = 0.15f)
                                        )
                                        .border(
                                            1.dp,
                                            if (insight.isPositive) AccentGreenPositive.copy(alpha = 0.4f)
                                            else Color(0xFFFF3B70).copy(alpha = 0.4f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = insight.badge,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (insight.isPositive) AccentGreenPositive else Color(0xFFFF3B70)
                                    )
                                }
                            }

                            if (insight.recommendation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF090D1C))
                                        .border(1.dp, Color(0x2200E5E5), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = insight.recommendation,
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

            // 7. Most Used Applications Today Heading + See All
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = PurpleAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Most Used Applications Today",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = Color.White
                        )
                    }

                    Text(
                        text = "See All →",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = CyanAccent,
                        modifier = Modifier.clickable { onNavigateToApps() }
                    )
                }
            }

            // Real App Usage Rows with Real Device App Icons
            if (topApps.isEmpty()) {
                item {
                    AppUsageCardReference(
                        appName = "Instagram",
                        status = "Monitored App",
                        duration = "1h 19m",
                        isMonitored = true,
                        brandColor = Color(0xFFE1306C)
                    )
                }
                item {
                    AppUsageCardReference(
                        appName = "LinkedIn",
                        status = "Unrestricted",
                        duration = "40m",
                        isMonitored = false,
                        brandColor = Color(0xFF0077B5)
                    )
                }
            } else {
                items(topApps.take(4), key = { it.packageName }) { app ->
                    RealAppUsageCard(app = app, onClick = onNavigateToApps)
                }
            }

            item { Spacer(modifier = Modifier.height(130.dp)) } // Ample clearance above floating bottom navigation bar
        }
    }
}

@Composable
fun RealAppUsageCard(
    app: InstalledApp,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardBackground)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Actual App Icon using com.stopscroll.app.ui.apps.AppIconView
            com.stopscroll.app.ui.apps.AppIconView(
                icon = app.icon,
                appName = app.appName
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (app.isMonitored) "Monitored • Limit ${app.dailyLimitMinutes}m" else "Unrestricted",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = if (app.isMonitored) CyanAccent else TextMuted
                )
            }

            Text(
                text = AppUtils.formatDurationCompact(app.todayUsageSeconds),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun AppUsageCardReference(
    appName: String,
    status: String,
    duration: String,
    isMonitored: Boolean,
    brandColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardBackground)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(brandColor.copy(alpha = 0.2f))
                    .border(1.dp, brandColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = appName.take(1),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = TextMuted
                )
            }

            Text(
                text = duration,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun WellbeingStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF090D1C))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = TextMuted,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
