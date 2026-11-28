package com.stopscroll.app.ui.apps

import android.graphics.drawable.Drawable
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.stopscroll.app.R
import com.stopscroll.app.domain.models.InstalledApp
import com.stopscroll.app.ui.focus.*
import com.stopscroll.app.utils.AppUtils
import kotlin.math.cos
import kotlin.math.sin

// Precise design system colors matching 2026 futuristic AMOLED UI
val AppMainBg = Color(0xFF050611)
val AppCardBg = Color(0xBF0C1225) // rgba(12, 18, 37, 0.75)
val AppCardSecondaryBg = Color(0xFF11172B)
val AppCyan = Color(0xFF00E5E5)
val AppBlue = Color(0xFF278DFF)
val AppPurple = Color(0xFF9146FF)
val AppWarningRed = Color(0xFFFF3B70)
val AppTextMuted = Color(0xFFA5AEC8)
val AppCardBorder = Color(0x2600E5E5) // subtle glowing cyan border

val AppHeaderGradient = Brush.horizontalGradient(
    listOf(AppCyan, AppBlue, AppPurple)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    viewModel: AppsViewModel
) {
    val appsList by viewModel.appsList.collectAsState()
    val allApps by viewModel.allInstalledApps.collectAsState()
    val overviewStats by viewModel.overviewStats.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()

    var editingApp by remember { mutableStateOf<InstalledApp?>(null) }
    var showAddAppBottomSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppMainBg)
    ) {
        // Layer 1: Ambient Cyan-Purple corner glow waves (Hardware-accelerated static radial gradients, eliminates redraw overhead & frame drops during list scrolling)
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
                        AppPurple.copy(alpha = 0.22f),
                        AppCyan.copy(alpha = 0.14f),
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
                        AppCyan.copy(alpha = 0.20f),
                        AppPurple.copy(alpha = 0.12f),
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
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // 1. Reusable Top Header (StopScroll logo + bell)
            ReusableAppHeader()

            Spacer(modifier = Modifier.height(18.dp))

            // 2. App Management Screen Title & Subtitle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Layered app management icon with cyan glow
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(12.dp, RoundedCornerShape(10.dp), spotColor = AppCyan, ambientColor = AppPurple)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(AppCyan.copy(alpha = 0.25f), AppPurple.copy(alpha = 0.25f))
                            )
                        )
                        .border(1.dp, AppCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = AppCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = buildAnnotatedString {
                        append("App ")
                        withStyle(
                            style = SpanStyle(
                                brush = Brush.horizontalGradient(listOf(AppCyan, AppPurple)),
                                fontWeight = FontWeight.ExtraBold
                            )
                        ) {
                            append("Management")
                        }
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Set daily limits and monitor apps prone to infinite scrolling.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = AppTextMuted
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. App Statistics Overview Card (Installed Apps | Monitored Apps | Total Limit)
            AppStatisticsOverviewCard(overview = overviewStats)

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Futuristic Search Bar
            AppManagementSearchBar(
                query = searchQuery,
                onQueryChange = { viewModel.updateSearchQuery(it) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Application Filters (All Apps | Monitored Only | Unrestricted)
            AppFilterPills(
                selectedFilter = selectedFilter,
                onFilterSelected = { viewModel.setFilter(it) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 6. Application Management Cards List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 130.dp)
            ) {
                if (appsList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "No applications found matching \"$searchQuery\"" else "No applications to display",
                                color = AppTextMuted,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(appsList, key = { it.packageName }) { app ->
                        AppManagementCardItem(
                            app = app,
                            onEditLimit = { editingApp = app },
                            onToggleMonitored = { viewModel.toggleMonitored(app) }
                        )
                    }
                }
            }
        }

        // Layer 3: Floating "Add App" Button (Pinned at bottom right above bottom nav)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 95.dp)
        ) {
            FloatingAddAppButton(
                onClick = { showAddAppBottomSheet = true }
            )
        }

        // Layer 4: Edit Application Limit Bottom Sheet
        editingApp?.let { app ->
            EditAppLimitBottomSheet(
                app = app,
                onDismiss = { editingApp = null },
                onSave = { newLimit ->
                    viewModel.updateDailyLimit(app, newLimit)
                    editingApp = null
                }
            )
        }

        // Layer 5: Add App Selection Bottom Sheet
        if (showAddAppBottomSheet) {
            AddAppSelectionBottomSheet(
                allApps = allApps,
                onDismiss = { showAddAppBottomSheet = false },
                onToggleMonitored = { app -> viewModel.toggleMonitored(app) }
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 1. TOP HEADER (StopScroll Pause Ring + Bell)
// ---------------------------------------------------------------------------
@Composable
fun ReusableAppHeader(
    onNotificationClick: (() -> Unit)? = null
) {
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: StopScroll Logo + Brand Text
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(AppCardBg)
                    .border(1.dp, AppCyan.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    val strokeWidth = 2.5.dp.toPx()
                    val radius = size.minDimension / 2f - strokeWidth / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Left cyan arc
                    drawArc(
                        brush = Brush.sweepGradient(listOf(AppCyan, AppBlue, AppPurple)),
                        startAngle = 100f,
                        sweepAngle = 200f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                    )

                    // Vertical pause bars
                    val barWidth = 2.dp.toPx()
                    val barHeight = 8.dp.toPx()
                    val barSpacing = 4.dp.toPx()

                    drawRoundRect(
                        color = AppCyan,
                        topLeft = Offset(center.x - barSpacing / 2f - barWidth, center.y - barHeight / 2f),
                        size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        color = AppCyan,
                        topLeft = Offset(center.x + barSpacing / 2f, center.y - barHeight / 2f),
                        size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = buildAnnotatedString {
                    append("Stop")
                    withStyle(
                        style = SpanStyle(
                            brush = Brush.horizontalGradient(listOf(AppCyan, AppPurple)),
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append("Scroll")
                    }
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = Color.White
            )
        }

        // Right: Notification Bell in glassmorphic pill (fully clickable)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(AppCardBg)
                .border(1.dp, AppCardBorder, CircleShape)
                .clickable {
                    if (onNotificationClick != null) {
                        onNotificationClick()
                    } else {
                        AppUtils.openNotificationSettings(context)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Notifications,
                contentDescription = "Notifications",
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 2. APP STATISTICS OVERVIEW CARD (Installed Apps | Monitored Apps | Total Limit)
// ---------------------------------------------------------------------------
@Composable
fun AppStatisticsOverviewCard(overview: AppManagementOverview) {
    val totalHours = overview.totalLimitMinutes / 60
    val totalMins = overview.totalLimitMinutes % 60
    val formattedTotalLimit = if (totalHours > 0) "${totalHours}h ${totalMins}m" else "${totalMins}m"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AppCardBg)
            .border(1.dp, AppCardBorder, RoundedCornerShape(20.dp))
            .padding(vertical = 12.dp, horizontal = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Section 1: Installed Apps
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0C243B))
                        .border(1.dp, AppCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = AppCyan,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "${overview.totalInstalledApps}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Installed",
                        fontSize = 10.sp,
                        color = AppTextMuted,
                        maxLines = 1
                    )
                }
            }

            // Divider 1
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(Color(0x33A5AEC8))
            )

            // Section 2: Monitored Apps
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1.1f)
                    .padding(horizontal = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0C2B36))
                        .border(1.dp, AppCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = AppCyan,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "${overview.monitoredAppsCount}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Monitored",
                        fontSize = 10.sp,
                        color = AppTextMuted,
                        maxLines = 1
                    )
                }
            }

            // Divider 2
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(Color(0x33A5AEC8))
            )

            // Section 3: Total Limit
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1.1f)
                    .padding(start = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF261845))
                        .border(1.dp, AppPurple.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = AppPurple,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = formattedTotalLimit,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Total Limit",
                        fontSize = 10.sp,
                        color = AppTextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3. SEARCH APPLICATIONS BAR
// ---------------------------------------------------------------------------
@Composable
fun AppManagementSearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(AppCardBg)
            .border(1.dp, AppCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = AppCyan,
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = "Search installed applications...",
                        color = AppTextMuted,
                        fontSize = 14.sp
                    )
                },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = AppCyan
                )
            )

            if (query.isNotBlank()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = AppTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. APPLICATION FILTERS (All Apps | Monitored Only | Unrestricted)
// ---------------------------------------------------------------------------
@Composable
fun AppFilterPills(
    selectedFilter: AppFilter,
    onFilterSelected: (AppFilter) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FilterPillItem(
            title = "All Apps",
            icon = Icons.Rounded.GridView,
            isSelected = selectedFilter == AppFilter.ALL,
            modifier = Modifier.weight(1f),
            onClick = { onFilterSelected(AppFilter.ALL) }
        )

        FilterPillItem(
            title = "Monitored Only",
            icon = Icons.Rounded.FilterAlt,
            isSelected = selectedFilter == AppFilter.MONITORED_ONLY,
            modifier = Modifier.weight(1.2f),
            onClick = { onFilterSelected(AppFilter.MONITORED_ONLY) }
        )

        FilterPillItem(
            title = "Unrestricted",
            icon = Icons.Rounded.LockOpen,
            isSelected = selectedFilter == AppFilter.UNRESTRICTED,
            modifier = Modifier.weight(1.1f),
            onClick = { onFilterSelected(AppFilter.UNRESTRICTED) }
        )
    }
}

@Composable
fun FilterPillItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val pillGradient = Brush.horizontalGradient(listOf(AppCyan, AppPurple))

    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (isSelected) pillGradient else Brush.linearGradient(listOf(AppCardBg, AppCardBg))
            )
            .border(
                width = 1.dp,
                brush = if (isSelected) Brush.horizontalGradient(listOf(Color.White, AppCyan)) else Brush.linearGradient(listOf(AppCardBorder, AppCardBorder)),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else AppCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.White else AppTextMuted,
                maxLines = 1
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 5. APPLICATION MANAGEMENT CARDS (with Real Icon, Usage vs Limit, Progress Bar, Edit & Toggle)
// ---------------------------------------------------------------------------
@Composable
fun AppManagementCardItem(
    app: InstalledApp,
    onEditLimit: () -> Unit,
    onToggleMonitored: () -> Unit
) {
    val usageMinutes = app.todayUsageSeconds / 60
    val limitMinutes = app.dailyLimitMinutes.coerceAtLeast(1)
    val percentage = ((app.todayUsageSeconds.toFloat() / (limitMinutes * 60f)) * 100f).toInt()
    val isExceeded = percentage > 100

    // Card border glow - red/pink glow if exceeded limit, cyan glow if normal
    val cardBorder = if (isExceeded) {
        AppWarningRed.copy(alpha = 0.5f)
    } else if (app.isMonitored) {
        AppCyan.copy(alpha = 0.35f)
    } else {
        AppCardBorder
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AppCardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Row: App Icon + Name + Usage + Edit + Toggle Switch
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Actual App Icon
                AppIconView(icon = app.icon, appName = app.appName)

                Spacer(modifier = Modifier.width(12.dp))

                // App Name and Usage info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildAnnotatedString {
                            append("Used: ")
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold)) {
                                append(AppUtils.formatDurationCompact(app.todayUsageSeconds))
                            }
                            append("  /  Limit: ")
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold)) {
                                append("${app.dailyLimitMinutes}m")
                            }
                        },
                        fontSize = 12.sp,
                        color = AppTextMuted
                    )
                }

                // Edit Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F1E36))
                        .border(1.dp, AppCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onEditLimit)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit",
                            tint = AppCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Edit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppCyan
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Monitoring Switch (Purple active, dark inactive)
                Switch(
                    checked = app.isMonitored,
                    onCheckedChange = { onToggleMonitored() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AppPurple,
                        checkedBorderColor = AppPurple,
                        uncheckedThumbColor = AppTextMuted,
                        uncheckedTrackColor = Color(0xFF161C30),
                        uncheckedBorderColor = Color(0x33A5AEC8)
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Row: Dynamic Usage Progress Bar + Percentage indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Usage Progress Bar
                val visualProgress = (percentage / 100f).coerceIn(0f, 1f)
                val progressBrush = if (isExceeded) {
                    Brush.horizontalGradient(listOf(AppPurple, AppWarningRed))
                } else if (percentage >= 80) {
                    Brush.horizontalGradient(listOf(AppCyan, AppBlue))
                } else {
                    Brush.horizontalGradient(listOf(AppCyan, AppCyan))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF151C32))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(visualProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(progressBrush)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Percentage indicator
                Text(
                    text = "$percentage%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isExceeded) AppWarningRed else if (percentage >= 80) AppCyan else AppTextMuted
                )
            }
        }
    }
}

@Composable
fun AppIconView(icon: Drawable?, appName: String) {
    if (icon != null) {
        val bitmap = remember(icon) {
            try {
                icon.toBitmap(96, 96).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = appName,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            return
        }
    }

    // Fallback letter icon with glowing border
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(AppPurple.copy(alpha = 0.35f), AppCardSecondaryBg)
                )
            )
            .border(1.dp, AppCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = appName.take(1).uppercase(),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp
        )
    }
}

// ---------------------------------------------------------------------------
// 6. FLOATING ADD APP BUTTON
// ---------------------------------------------------------------------------
@Composable
fun FloatingAddAppButton(onClick: () -> Unit) {
    val buttonGradient = Brush.horizontalGradient(listOf(AppCyan, AppPurple))

    Box(
        modifier = Modifier
            .shadow(16.dp, RoundedCornerShape(20.dp), spotColor = AppCyan, ambientColor = AppPurple)
            .clip(RoundedCornerShape(20.dp))
            .background(buttonGradient)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add App",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Add App",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 7. EDIT APPLICATION LIMIT BOTTOM SHEET
// ---------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAppLimitBottomSheet(
    app: InstalledApp,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(app.dailyLimitMinutes) }
    val presetLimits = listOf(15, 30, 45, 60, 120)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0B1022),
        scrimColor = Color.Black.copy(alpha = 0.7f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0x66A5AEC8))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header: App icon + App Name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppIconView(icon = app.icon, appName = app.appName)
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = app.appName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Configure daily usage limit",
                        fontSize = 13.sp,
                        color = AppTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Current Limit Highlight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppCardBg)
                    .border(1.dp, AppCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Daily Limit",
                        fontSize = 12.sp,
                        color = AppTextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${selectedMinutes}m",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Preset Durations",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Preset Duration Pills (15m, 30m, 45m, 1h, 2h)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetLimits.forEach { mins ->
                    val isSelected = selectedMinutes == mins
                    val label = if (mins >= 60) "${mins / 60}h" else "${mins}m"

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) AppHeaderGradient else Brush.linearGradient(listOf(AppCardBg, AppCardBg))
                            )
                            .border(
                                1.dp,
                                if (isSelected) Color.White else AppCardBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedMinutes = mins },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else AppTextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Slider for Custom Duration (5m to 240m)
            Text(
                text = "Custom Duration Slider",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )

            Slider(
                value = selectedMinutes.toFloat(),
                onValueChange = { selectedMinutes = it.toInt() },
                valueRange = 5f..240f,
                steps = 46,
                colors = SliderDefaults.colors(
                    thumbColor = AppCyan,
                    activeTrackColor = AppCyan,
                    inactiveTrackColor = Color(0xFF1B233C)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons: Cancel and Save Changes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppCardBorder)
                ) {
                    Text(text = "Cancel", color = AppTextMuted, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = { onSave(selectedMinutes) },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .shadow(12.dp, RoundedCornerShape(16.dp), spotColor = AppCyan),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AppHeaderGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save Changes",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 8. ADD APP SELECTION BOTTOM SHEET
// ---------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAppSelectionBottomSheet(
    allApps: List<InstalledApp>,
    onDismiss: () -> Unit,
    onToggleMonitored: (InstalledApp) -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    val filteredApps = remember(allApps, filterQuery) {
        allApps.filter {
            filterQuery.isBlank() ||
                    it.appName.contains(filterQuery, ignoreCase = true) ||
                    it.packageName.contains(filterQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0B1022),
        scrimColor = Color.Black.copy(alpha = 0.7f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0x66A5AEC8))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Select Applications to Monitor",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Toggle the apps you want StopScroll to manage.",
                fontSize = 13.sp,
                color = AppTextMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Search filter within selection bottom sheet
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter applications...", color = AppTextMuted, fontSize = 13.sp) },
                singleLine = true,
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = null, tint = AppCyan)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppCyan,
                    unfocusedBorderColor = AppCardBorder,
                    focusedContainerColor = AppCardBg,
                    unfocusedContainerColor = AppCardBg,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppCardBg)
                            .border(1.dp, AppCardBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconView(icon = app.icon, appName = app.appName)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = app.packageName,
                                fontSize = 11.sp,
                                color = AppTextMuted,
                                maxLines = 1
                            )
                        }

                        Switch(
                            checked = app.isMonitored,
                            onCheckedChange = { onToggleMonitored(app) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AppPurple,
                                checkedBorderColor = AppPurple,
                                uncheckedThumbColor = AppTextMuted,
                                uncheckedTrackColor = Color(0xFF161C30),
                                uncheckedBorderColor = Color(0x33A5AEC8)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AppHeaderGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Done",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
