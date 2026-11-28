package com.stopscroll.app.ui.profile

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.stopscroll.app.domain.models.BlockingIntensity
import com.stopscroll.app.ui.apps.ReusableAppHeader
import com.stopscroll.app.utils.AppUtils

// Exact Minimalist AMOLED Theme Colors matching reference image
val ProfileBg = Color(0xFF08080D)
val ProfileCardBg = Color(0xFF111117)
val ProfileCardBorder = Color(0xFF23232E)
val ProfileSelectedBg = Color(0xFF1E1733)
val ProfileSelectedBorder = Color(0xFF5A3199)

val ProfileTextPrimary = Color(0xFFF5F5F7)
val ProfileTextSecondary = Color(0xFFA1A1B2)
val ProfilePurple = Color(0xFF9146FF)
val ProfileSuccessGreen = Color(0xFF35CB83)
val ProfileDangerRed = Color(0xFFFF5265)

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onResetOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val currentIntensity by viewModel.blockingIntensity.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val hasUsage by viewModel.hasUsagePermission.collectAsState()
    val hasAccessibility by viewModel.hasAccessibilityPermission.collectAsState()
    val isDeviceAdminActive by viewModel.isDeviceAdminActive.collectAsState()
    val uninstallProtectionEnabled by viewModel.uninstallProtectionEnabled.collectAsState()
    val uninstallUnlockRequestedAt by viewModel.uninstallUnlockRequestedAt.collectAsState()
    val isFocusActive by viewModel.isFocusActive.collectAsState()

    var showClearDataDialog by remember { mutableStateOf(false) }
    var showFocusLockedToast by remember { mutableStateOf(false) }
    var showCooldownDialog by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.checkPermissions()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProfileBg)
    ) {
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

            // 2. Page Title & Subtitle
            item {
                Column {
                    Text(
                        text = "Profile & Settings",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp
                        ),
                        color = ProfileTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Control your digital wellbeing environment.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = ProfileTextSecondary
                    )
                }
            }

            // 3. Intervention Intensity Card (Gentle / Intentional / Strict)
            item {
                InterventionIntensityCard(
                    selectedIntensityName = currentIntensity,
                    onSelect = { viewModel.setIntensity(it) }
                )
            }

            // 4. System Permissions Card (Usage Access & Accessibility Service)
            item {
                SystemPermissionsCard(
                    hasUsage = hasUsage,
                    hasAccessibility = hasAccessibility,
                    onOpenUsageSettings = { AppUtils.openUsageAccessSettings(context) },
                    onOpenAccessibilitySettings = { AppUtils.openAccessibilitySettings(context) }
                )
            }

            // 4b. Uninstall Protection Card (Device Admin + 2-Day Cooldown Lock)
            item {
                val now = System.currentTimeMillis()
                val remainingCooldownMs = if (uninstallUnlockRequestedAt > 0L) {
                    (ProfileViewModel.UNINSTALL_COOLDOWN_MS - (now - uninstallUnlockRequestedAt)).coerceAtLeast(0L)
                } else {
                    -1L
                }
                val isProtected = uninstallProtectionEnabled || isDeviceAdminActive

                UninstallProtectionCard(
                    isProtected = isProtected,
                    isDeviceAdminActive = isDeviceAdminActive,
                    isFocusLocked = isFocusActive,
                    remainingCooldownMs = remainingCooldownMs,
                    onRequestAdmin = { viewModel.requestEnableDeviceAdmin(context) },
                    onToggle = { enable ->
                        if (enable) {
                            viewModel.requestEnableDeviceAdmin(context)
                        } else if (isFocusActive) {
                            showFocusLockedToast = true
                        } else if (remainingCooldownMs == 0L) {
                            // 48h cooldown finished! Allow disabling now
                            viewModel.disableUninstallProtection()
                        } else {
                            // Show 2-day cooldown request / status dialog
                            showCooldownDialog = true
                        }
                    }
                )
            }

            // 5. Daily Mindful Reminders Card
            item {
                DailyMindfulRemindersCard(
                    enabled = notificationsEnabled,
                    onToggle = { viewModel.toggleNotifications(it) }
                )
            }

            // 6. 100% Offline & Private Card
            item {
                OfflinePrivacyCard()
            }

            // 7. Clear All Local Data & Reset Button
            item {
                ClearDataResetButton(onClick = { showClearDataDialog = true })
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }

    // Confirmation Dialog before resetting local data
    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = {
                Text(
                    text = "Clear All Local Data & Reset?",
                    color = ProfileTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "This will permanently delete all local habit tracking data, monitored app configurations, and custom limits, then restore StopScroll to its initial state.\n\nSystem permissions and the app itself will remain installed.",
                    color = ProfileTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetData {
                            showClearDataDialog = false
                            onResetOnboarding()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProfileDangerRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Confirm Reset", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("Cancel", color = ProfileTextSecondary)
                }
            },
            containerColor = ProfileCardBg,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showFocusLockedToast) {
        AlertDialog(
            onDismissRequest = { showFocusLockedToast = false },
            title = {
                Text(
                    text = "Protected During Focus",
                    color = ProfileTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Uninstall Protection cannot be turned off while a Deep Focus session is active. Finish your session first!",
                    color = ProfileTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showFocusLockedToast = false }) {
                    Text("Got it", color = ProfilePurple, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = ProfileCardBg,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showCooldownDialog) {
        val now = System.currentTimeMillis()
        val remainingMs = if (uninstallUnlockRequestedAt > 0L) {
            (ProfileViewModel.UNINSTALL_COOLDOWN_MS - (now - uninstallUnlockRequestedAt)).coerceAtLeast(0L)
        } else {
            -1L
        }

        AlertDialog(
            onDismissRequest = { showCooldownDialog = false },
            title = {
                Text(
                    text = if (remainingMs > 0L) "48h Cooldown Active" else "2-Day Commitment Lock",
                    color = ProfileTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = if (remainingMs > 0L) {
                        val hours = remainingMs / (1000 * 60 * 60)
                        val mins = (remainingMs / (1000 * 60)) % 60
                        "Unlock has been requested. Uninstall Protection will unlock in ${hours}h ${mins}m.\n\nThis 2-day waiting period protects you from impulsive decisions during scrolling urges."
                    } else {
                        "Uninstall Protection is enabled by default to prevent impulsive removal during doom-scrolling urges.\n\nTo disable it, you must start a 2-day (48-hour) cooldown timer."
                    },
                    color = ProfileTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                if (remainingMs > 0L) {
                    Button(
                        onClick = {
                            viewModel.cancelUnlockCooldown()
                            showCooldownDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ProfileSuccessGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Stay Protected", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            viewModel.requestUnlockCooldown()
                            showCooldownDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ProfileDangerRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Start 2-Day Cooldown", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCooldownDialog = false }) {
                    Text("Close", color = ProfileTextSecondary)
                }
            },
            containerColor = ProfileCardBg,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// 3. INTERVENTION INTENSITY CARD
// ---------------------------------------------------------------------------
@Composable
fun InterventionIntensityCard(
    selectedIntensityName: String,
    onSelect: (BlockingIntensity) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ProfileCardBg)
            .border(1.dp, ProfileCardBorder, RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Row: Layers icon + Title
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = null,
                    tint = ProfileTextPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Intervention Intensity",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Select how strictly StopScroll should pause you.",
                        fontSize = 12.sp,
                        color = ProfileTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Three Selectable Options
            val options = listOf(
                BlockingIntensity.GENTLE to ("Gentle Reminder" to "Briefly shows an alert banner without locking."),
                BlockingIntensity.INTENTIONAL_PAUSE to ("Intentional Pause" to "Shows a 10s breathing screen before allowing access."),
                BlockingIntensity.STRICT to ("Strict Blocking" to "Completely restricts access once daily limit is exceeded.")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (intensity, details) ->
                    val isSelected = selectedIntensityName == intensity.name

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) ProfileSelectedBg else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) ProfileSelectedBorder else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelect(intensity) }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Custom Minimal Radio Button
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSelected) 5.dp else 1.5.dp,
                                        color = if (isSelected) ProfilePurple else ProfileTextSecondary.copy(alpha = 0.6f),
                                        shape = CircleShape
                                    )
                                    .background(if (isSelected) Color.White else Color.Transparent)
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = details.first,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ProfileTextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = details.second,
                                    fontSize = 12.sp,
                                    color = ProfileTextSecondary,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. SYSTEM PERMISSIONS CARD
// ---------------------------------------------------------------------------
@Composable
fun SystemPermissionsCard(
    hasUsage: Boolean,
    hasAccessibility: Boolean,
    onOpenUsageSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ProfileCardBg)
            .border(1.dp, ProfileCardBorder, RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Row: Shield icon + Title
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = ProfileTextPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "System Permissions",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProfileTextPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Row 1: Usage Access
            PermissionRow(
                name = "Usage Access",
                isActive = hasUsage,
                onClick = onOpenUsageSettings
            )

            // Thin Divider
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                thickness = 1.dp,
                color = ProfileCardBorder.copy(alpha = 0.7f)
            )

            // Row 2: Accessibility Service
            PermissionRow(
                name = "Accessibility Service",
                isActive = hasAccessibility,
                onClick = onOpenAccessibilitySettings
            )
        }
    }
}

@Composable
fun PermissionRow(
    name: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Green checkmark icon
            Icon(
                imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = null,
                tint = if (isActive) ProfileSuccessGreen else ProfileDangerRed,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = ProfileTextPrimary
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (isActive) "Active" else "Required",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) ProfileSuccessGreen else ProfileDangerRed
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ProfileTextSecondary.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 5. DAILY MINDFUL REMINDERS CARD
// ---------------------------------------------------------------------------
@Composable
fun DailyMindfulRemindersCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ProfileCardBg)
            .border(1.dp, ProfileCardBorder, RoundedCornerShape(22.dp))
            .padding(18.dp)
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
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = ProfileTextPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Daily Mindful Reminders",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Evening reflection & focus goal nudges",
                        fontSize = 12.sp,
                        color = ProfileTextSecondary
                    )
                }
            }

            // Minimal Purple Switch
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ProfilePurple,
                    checkedBorderColor = ProfilePurple,
                    uncheckedThumbColor = ProfileTextSecondary,
                    uncheckedTrackColor = Color(0xFF1E1E28),
                    uncheckedBorderColor = ProfileCardBorder
                )
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 6. 100% OFFLINE & PRIVATE CARD
// ---------------------------------------------------------------------------
@Composable
fun OfflinePrivacyCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ProfileCardBg)
            .border(1.dp, ProfileCardBorder, RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Eco,
                contentDescription = null,
                tint = ProfileTextPrimary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = "100% Offline & Private",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProfileTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Zero account needed. No trackers. All your habits stay strictly on your device.",
                    fontSize = 12.sp,
                    color = ProfileTextSecondary,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 7. CLEAR ALL LOCAL DATA & RESET BUTTON
// ---------------------------------------------------------------------------
@Composable
fun ClearDataResetButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF151015))
            .border(1.dp, ProfileDangerRed.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = ProfileDangerRed,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Clear All Local Data & Reset",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ProfileDangerRed
            )
        }
    }
}

@Composable
fun UninstallProtectionCard(
    isProtected: Boolean,
    isDeviceAdminActive: Boolean,
    isFocusLocked: Boolean,
    remainingCooldownMs: Long,
    onRequestAdmin: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val badgeText = when {
        remainingCooldownMs == 0L -> "UNLOCK READY"
        remainingCooldownMs > 0L -> {
            val h = remainingCooldownMs / (1000 * 60 * 60)
            "UNLOCKS IN ${h}H"
        }
        isProtected && isDeviceAdminActive -> "ACTIVE • 48H LOCK"
        isProtected -> "SHIELD ON"
        else -> "OFF"
    }

    val badgeColor = when {
        remainingCooldownMs == 0L -> ProfileDangerRed
        remainingCooldownMs > 0L -> Color(0xFFFFB020)
        isProtected -> ProfileSuccessGreen
        else -> ProfileTextSecondary
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ProfileCardBg)
            .border(
                width = 1.dp,
                color = if (isProtected) badgeColor.copy(alpha = 0.45f) else ProfileCardBorder,
                shape = RoundedCornerShape(22.dp)
            )
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isProtected) badgeColor.copy(alpha = 0.14f)
                            else Color(0xFF1A1A24)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isProtected) Icons.Rounded.VerifiedUser else Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Uninstall Protection",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProfileTextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = badgeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = when {
                            remainingCooldownMs == 0L -> "2-day cooldown finished. Toggle off to allow uninstall."
                            remainingCooldownMs > 0L -> {
                                val h = remainingCooldownMs / (1000 * 60 * 60)
                                val m = (remainingCooldownMs / (1000 * 60)) % 60
                                "Unlock cooldown running (${h}h ${m}m left)."
                            }
                            isFocusLocked && isProtected -> "Locked while Deep Focus is active."
                            else -> "Default ON with a 2-day cooldown before uninstallation."
                        },
                        fontSize = 12.sp,
                        color = ProfileTextSecondary,
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Switch(
                    checked = isProtected,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = badgeColor,
                        uncheckedThumbColor = ProfileTextSecondary,
                        uncheckedTrackColor = Color(0xFF1E1E28)
                    )
                )
            }

            if (isProtected && !isDeviceAdminActive) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ProfilePurple.copy(alpha = 0.16f))
                        .border(1.dp, ProfilePurple.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .clickable { onRequestAdmin() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap to Enable System Device Admin Lock →",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileTextPrimary
                    )
                }
            }
        }
    }
}
