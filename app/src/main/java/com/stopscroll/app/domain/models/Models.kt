package com.stopscroll.app.domain.models

import android.graphics.drawable.Drawable

data class InstalledApp(
    val packageName: String,
    val appName: String,
    val icon: Drawable? = null,
    val isMonitored: Boolean = false,
    val dailyLimitMinutes: Int = 30,
    val isExcluded: Boolean = false,
    val todayUsageSeconds: Long = 0,
    val isSystemApp: Boolean = false
)

enum class BlockingIntensity(val title: String, val description: String) {
    GENTLE("Gentle Reminder", "Briefly shows an alert banner without locking."),
    INTENTIONAL_PAUSE("Intentional Pause", "Shows a 10s breathing screen before allowing access."),
    STRICT("Strict Blocking", "Completely restricts access once daily limit is exceeded.")
}

enum class InterventionAction {
    RETURN_HOME,
    START_FOCUS,
    INTENTIONAL_OVERRIDE,
    TAKE_BREAK
}

data class DailyUsageStats(
    val date: String,
    val totalScreenTimeSeconds: Long,
    val monitoredAppTimeSeconds: Long,
    val allowedDailyLimitMinutes: Int,
    val appOpenCount: Int,
    val focusMinutesCompleted: Int,
    val interventionsTriggered: Int,
    val timeReclaimedMinutes: Int,
    val streakDays: Int
)
