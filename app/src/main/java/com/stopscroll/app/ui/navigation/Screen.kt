package com.stopscroll.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector
import com.stopscroll.app.R

sealed class Screen(val route: String, val titleRes: Int, val icon: ImageVector? = null) {
    object Onboarding : Screen("onboarding", R.string.app_name)
    object Home : Screen("home", R.string.nav_home, Icons.Rounded.Home)
    object Apps : Screen("apps", R.string.nav_apps, Icons.Rounded.Apps)
    object Focus : Screen("focus", R.string.nav_focus, Icons.Rounded.Timer)
    object BreakMode : Screen("break_mode", R.string.break_screen_title)
    object Insights : Screen("insights", R.string.nav_insights, Icons.Rounded.BarChart)
    object Profile : Screen("profile", R.string.nav_profile, Icons.Rounded.Person)
}

val BottomNavItems = listOf(
    Screen.Home,
    Screen.Apps,
    Screen.Focus,
    Screen.Insights,
    Screen.Profile
)
