package com.stopscroll.app.ui.onboarding

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.stopscroll.app.domain.models.InstalledApp
import com.stopscroll.app.ui.components.PrimaryGradientButton
import com.stopscroll.app.ui.components.StopScrollCard
import com.stopscroll.app.ui.components.StopScrollLogo
import com.stopscroll.app.ui.theme.*
import com.stopscroll.app.utils.AppUtils

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onFinishOnboarding: () -> Unit
) {
    val currentStep by viewModel.currentStep.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val dailyLimit by viewModel.dailyLimit.collectAsState()
    val focusDuration by viewModel.focusDuration.collectAsState()

    val context = LocalContext.current

    // Recheck permissions whenever returning from Settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.checkPermissions()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                if (currentStep == 3 && !permissions.allGranted) {
                    val nextLabel = when {
                        !permissions.hasUsageAccess -> "Allow Usage Access"
                        !permissions.hasAccessibility -> "Allow Accessibility Service"
                        else -> "Allow Uninstall Protection"
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PrimaryGradientButton(
                            text = nextLabel,
                            onClick = {
                                when {
                                    !permissions.hasUsageAccess -> AppUtils.openUsageAccessSettings(context)
                                    !permissions.hasAccessibility -> AppUtils.openAccessibilitySettings(context)
                                    else -> viewModel.requestDeviceAdmin(context)
                                }
                            },
                            icon = Icons.AutoMirrored.Rounded.ArrowForward
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "All 3 protections are required to continue",
                            color = SoftMutedText,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (currentStep < 5) {
                    PrimaryGradientButton(
                        text = if (currentStep == 0) "Get Started" else "Continue",
                        onClick = { viewModel.nextStep() },
                        icon = Icons.AutoMirrored.Rounded.ArrowForward
                    )
                } else {
                    PrimaryGradientButton(
                        text = "Enter StopScroll",
                        onClick = { viewModel.completeOnboarding(onFinishOnboarding) },
                        icon = Icons.Rounded.Check
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Step Progress Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (i in 0..5) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (i <= currentStep) VioletPrimary else DarkSurfaceStroke
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedContent(
                targetState = currentStep,
                label = "onboarding_step"
            ) { step ->
                when (step) {
                    0 -> WelcomeStep()
                    1 -> UnderstandHabitsStep()
                    2 -> DistractingAppsStep(
                        apps = installedApps,
                        onToggle = { viewModel.toggleAppSelection(it) }
                    )
                    3 -> PermissionsStep(
                        permissions = permissions,
                        onOpenUsage = { AppUtils.openUsageAccessSettings(context) },
                        onOpenAccessibility = { AppUtils.openAccessibilitySettings(context) },
                        onEnableDeviceAdmin = { viewModel.requestDeviceAdmin(context) }
                    )
                    4 -> DailyGoalsStep(
                        dailyLimit = dailyLimit,
                        onLimitChange = { viewModel.setDailyLimit(it) },
                        focusDuration = focusDuration,
                        onFocusChange = { viewModel.setFocusDuration(it) }
                    )
                    5 -> ReadyStep()
                }
            }
        }
    }
}

@Composable
fun WelcomeStep() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StopScrollLogo(size = 96)
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "StopScroll",
            style = MaterialTheme.typography.displayLarge,
            color = SoftWhiteText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Break the loop. Reclaim your time.",
            style = MaterialTheme.typography.titleMedium,
            color = CyanSecondary,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "An intentional digital wellbeing companion that pauses compulsive scrolling before hours disappear.",
            style = MaterialTheme.typography.bodyLarge,
            color = SoftMutedText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun UnderstandHabitsStep() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Mindless scrolling happens on autopilot.",
            style = MaterialTheme.typography.displayMedium,
            color = SoftWhiteText
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Opening apps without a conscious reason is an engineered loop. StopScroll introduces an intentional pause when you need it most.",
            style = MaterialTheme.typography.bodyLarge,
            color = SoftMutedText
        )
        Spacer(modifier = Modifier.height(32.dp))

        StopScrollCard(
            borderColor = VioletPrimaryDark
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    tint = MintAccent,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Intentionality over Restriction",
                        style = MaterialTheme.typography.titleMedium,
                        color = SoftWhiteText
                    )
                    Text(
                        text = "Take back 2+ hours daily simply by pausing for 5 seconds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftMutedText
                    )
                }
            }
        }
    }
}

@Composable
fun DistractingAppsStep(
    apps: List<InstalledApp>,
    onToggle: (InstalledApp) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Select Distracting Apps",
            style = MaterialTheme.typography.headlineMedium,
            color = SoftWhiteText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Pick the apps you find yourself opening repeatedly.",
            style = MaterialTheme.typography.bodyMedium,
            color = SoftMutedText
        )
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(apps, key = { it.packageName }) { app ->
                AppSelectionRow(app = app, onToggle = { onToggle(app) })
            }
        }
    }
}

@Composable
fun AppSelectionRow(
    app: InstalledApp,
    onToggle: () -> Unit
) {
    StopScrollCard(
        modifier = Modifier.clickable { onToggle() },
        backgroundColor = if (app.isMonitored) DarkSurfaceElevated else DarkSurface,
        borderColor = if (app.isMonitored) VioletPrimary else DarkSurfaceStroke
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurfaceStroke),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.appName.take(1).uppercase(),
                    color = VioletLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = SoftWhiteText
                )
                Text(
                    text = if (app.isMonitored) "Monitored (30m limit)" else "Untracked",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (app.isMonitored) MintAccent else SoftMutedText
                )
            }
            Checkbox(
                checked = app.isMonitored,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = VioletPrimary,
                    checkmarkColor = Color.White,
                    uncheckedColor = SoftMutedText
                )
            )
        }
    }
}

@Composable
fun PermissionsStep(
    permissions: PermissionStates,
    onOpenUsage: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onEnableDeviceAdmin: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Essential Protections",
            style = MaterialTheme.typography.headlineMedium,
            color = SoftWhiteText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "StopScroll is 100% offline and privacy-first. Allow these 3 protections so blocking & anti-uninstall work reliably.",
            style = MaterialTheme.typography.bodyMedium,
            color = SoftMutedText
        )
        Spacer(modifier = Modifier.height(20.dp))

        // 1. Usage Access
        PermissionCard(
            title = "1. Usage Access",
            description = "Measures how much time you spend in monitored apps.",
            isGranted = permissions.hasUsageAccess,
            onEnable = onOpenUsage
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Accessibility Service
        PermissionCard(
            title = "2. Accessibility Service",
            description = "Detects distracting apps and closes them in 3-2-1 when limits are exceeded.",
            isGranted = permissions.hasAccessibility,
            onEnable = onOpenAccessibility
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 3. Uninstall Protection (Device Admin)
        PermissionCard(
            title = "3. Uninstall Protection",
            description = "Prevents impulsive removal during doom-scrolling urges (48h cooldown).",
            isGranted = permissions.hasDeviceAdmin,
            onEnable = onEnableDeviceAdmin
        )
    }
}

@Composable
fun PermissionCard(
    title: String,
    description: String,
    isGranted: Boolean,
    onEnable: () -> Unit
) {
    StopScrollCard(
        borderColor = if (isGranted) MintAccent else DarkSurfaceStroke
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = SoftWhiteText
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = if (isGranted) MintAccent else AmberWarning,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftMutedText
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = onEnable,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isGranted) DarkSurfaceElevated else VioletPrimary
                )
            ) {
                Text(
                    text = if (isGranted) "Enabled" else "Enable",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun DailyGoalsStep(
    dailyLimit: Int,
    onLimitChange: (Int) -> Unit,
    focusDuration: Int,
    onFocusChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Set Your Intentions",
            style = MaterialTheme.typography.headlineMedium,
            color = SoftWhiteText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Configure your baseline daily targets. You can modify these anytime in settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = SoftMutedText
        )
        Spacer(modifier = Modifier.height(28.dp))

        // Daily Limit Slider
        StopScrollCard {
            Text(
                text = "Daily Social Media Limit",
                style = MaterialTheme.typography.titleMedium,
                color = SoftWhiteText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$dailyLimit minutes per day",
                style = MaterialTheme.typography.displayMedium,
                color = CyanSecondary,
                fontWeight = FontWeight.Bold
            )
            Slider(
                value = dailyLimit.toFloat(),
                onValueChange = { onLimitChange(it.toInt()) },
                valueRange = 15f..180f,
                steps = 10,
                colors = SliderDefaults.colors(
                    thumbColor = CyanSecondary,
                    activeTrackColor = CyanSecondary,
                    inactiveTrackColor = DarkSurfaceStroke
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Focus Session Length
        StopScrollCard {
            Text(
                text = "Preferred Focus Session",
                style = MaterialTheme.typography.titleMedium,
                color = SoftWhiteText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$focusDuration minutes",
                style = MaterialTheme.typography.displayMedium,
                color = MintAccent,
                fontWeight = FontWeight.Bold
            )
            Slider(
                value = focusDuration.toFloat(),
                onValueChange = { onFocusChange(it.toInt()) },
                valueRange = 15f..90f,
                steps = 4,
                colors = SliderDefaults.colors(
                    thumbColor = MintAccent,
                    activeTrackColor = MintAccent,
                    inactiveTrackColor = DarkSurfaceStroke
                )
            )
        }
    }
}

@Composable
fun ReadyStep() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MintAccent.copy(alpha = 0.15f))
                .border(2.dp, MintAccent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = MintAccent,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "You're All Set!",
            style = MaterialTheme.typography.displayMedium,
            color = SoftWhiteText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "StopScroll is active in the background. Mindful habit building starts now.",
            style = MaterialTheme.typography.bodyLarge,
            color = SoftMutedText,
            textAlign = TextAlign.Center
        )
    }
}
