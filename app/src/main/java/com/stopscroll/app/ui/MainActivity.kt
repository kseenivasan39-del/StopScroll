package com.stopscroll.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.stopscroll.app.data.preferences.PreferencesManager
import com.stopscroll.app.ui.apps.AppsScreen
import com.stopscroll.app.ui.apps.AppsViewModel
import com.stopscroll.app.ui.breakmode.BreakModeScreen
import com.stopscroll.app.ui.focus.CyanAccent
import com.stopscroll.app.ui.focus.DarkAmoledBg
import com.stopscroll.app.ui.focus.FocusScreen
import com.stopscroll.app.ui.focus.FocusViewModel
import com.stopscroll.app.ui.home.HomeScreen
import com.stopscroll.app.ui.home.HomeViewModel
import com.stopscroll.app.ui.insights.InsightsScreen
import com.stopscroll.app.ui.insights.InsightsViewModel
import com.stopscroll.app.ui.navigation.BottomNavItems
import com.stopscroll.app.ui.navigation.Screen
import com.stopscroll.app.ui.onboarding.OnboardingScreen
import com.stopscroll.app.ui.onboarding.OnboardingViewModel
import com.stopscroll.app.ui.profile.ProfileScreen
import com.stopscroll.app.ui.profile.ProfileViewModel
import com.stopscroll.app.ui.splash.AnimatedSplashScreen
import com.stopscroll.app.ui.theme.*
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            StopScrollTheme(darkTheme = true) {
                var showSplash by remember { mutableStateOf(true) }
                val isOnboardingCompleted by preferencesManager.isOnboardingCompleted
                    .collectAsState(initial = null)

                AnimatedContent(
                    targetState = showSplash,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "splash_transition"
                ) { isSplashActive ->
                    if (isSplashActive) {
                        AnimatedSplashScreen(
                            onInitializationComplete = {
                                showSplash = false
                            }
                        )
                    } else {
                        if (isOnboardingCompleted != null) {
                            MainNavigationHost(
                                startDestination = if (isOnboardingCompleted == true) Screen.Home.route else Screen.Onboarding.route
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MainNavigationHost(startDestination: String) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in BottomNavItems.map { it.route }

    fun navigateToTab(route: String) {
        if (currentRoute == route) return
        if (route == Screen.Home.route) {
            val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
            if (!popped) {
                navController.navigate(Screen.Home.route) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        } else {
            navController.navigate(route) {
                popUpTo(Screen.Home.route) {
                    saveState = true
                    inclusive = false
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        containerColor = DarkAmoledBg,
        bottomBar = {
            if (showBottomBar) {
                // Floating Modern 2026 Glassmorphic Navigation Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .shadow(
                                elevation = 20.dp,
                                shape = RoundedCornerShape(32.dp),
                                spotColor = CyanAccent.copy(alpha = 0.25f),
                                ambientColor = Color(0xFF9146FF)
                            )
                            .clip(RoundedCornerShape(32.dp))
                            .background(Color(0xE60D1224))
                            .border(
                                width = 1.dp,
                                brush = Brush.horizontalGradient(
                                    listOf(Color(0x3300E5E5), Color(0x339146FF))
                                ),
                                shape = RoundedCornerShape(32.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BottomNavItems.forEach { screen ->
                                val selected = currentRoute == screen.route

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            navigateToTab(screen.route)
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (selected) {
                                        // Active Capsule Glow Pill
                                        val activeTint = if (screen.route == Screen.Profile.route) Color(0xFF9146FF) else CyanAccent
                                        val activeBg = if (screen.route == Screen.Profile.route) {
                                            Brush.radialGradient(listOf(Color(0x669146FF), Color(0x339146FF)))
                                        } else {
                                            Brush.radialGradient(listOf(Color(0x4000E5E5), Color(0x1A9146FF)))
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(width = 48.dp, height = 32.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(activeBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            screen.icon?.let { icon ->
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = if (screen.route == Screen.Profile.route) Color.White else activeTint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = androidx.compose.ui.res.stringResource(screen.titleRes),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = activeTint
                                        )
                                    } else {
                                        screen.icon?.let { icon ->
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = Color(0xFF6B7280),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = androidx.compose.ui.res.stringResource(screen.titleRes),
                                            fontSize = 11.sp,
                                            color = Color(0xFF6B7280)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Onboarding.route) {
                val viewModel: OnboardingViewModel = hiltViewModel()
                OnboardingScreen(
                    viewModel = viewModel,
                    onFinishOnboarding = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                val viewModel: HomeViewModel = hiltViewModel()
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToFocus = { navigateToTab(Screen.Focus.route) },
                    onNavigateToApps = { navigateToTab(Screen.Apps.route) },
                    onNavigateToSettings = { navigateToTab(Screen.Profile.route) }
                )
            }

            composable(Screen.Apps.route) {
                val viewModel: AppsViewModel = hiltViewModel()
                AppsScreen(viewModel = viewModel)
            }

            composable(Screen.Focus.route) {
                val viewModel: FocusViewModel = hiltViewModel()
                FocusScreen(
                    viewModel = viewModel,
                    onNavigateToBreak = { navController.navigate(Screen.BreakMode.route) }
                )
            }

            composable(Screen.BreakMode.route) {
                BreakModeScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Insights.route) {
                val viewModel: InsightsViewModel = hiltViewModel()
                InsightsScreen(
                    viewModel = viewModel,
                    onNavigateToApps = { navigateToTab(Screen.Apps.route) }
                )
            }

            composable(Screen.Profile.route) {
                val viewModel: ProfileViewModel = hiltViewModel()
                ProfileScreen(
                    viewModel = viewModel,
                    onResetOnboarding = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
