package com.stopscroll.app.services.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.stopscroll.app.data.dao.AppDao
import com.stopscroll.app.data.dao.UsageSessionDao
import com.stopscroll.app.data.entities.UsageSessionEntity
import com.stopscroll.app.utils.AppUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsageTracker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appDao: AppDao,
    private val usageSessionDao: UsageSessionDao
) {
    private val usageStatsManager by lazy {
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    }

    /**
     * Query usage statistics strictly for today (from 00:00:00 midnight to now).
     *
     * Note on Android's UsageStatsManager:
     * manager.queryUsageStats(INTERVAL_DAILY, ...) returns system daily buckets that do NOT
     * roll over cleanly at 00:00:00 midnight (often rolling over in the evening or 24h rolling windows),
     * and summing multiple overlapping daily buckets erroneously compounds usage across previous days.
     *
     * By aggregating UsageEvents (ACTIVITY_RESUMED / ACTIVITY_PAUSED / MOVE_TO_FOREGROUND / MOVE_TO_BACKGROUND)
     * strictly within [startOfDay, now], every day begins strictly at 0s at midnight.
     */
    fun getTodayPackageUsageMap(): Map<String, Long> {
        val manager = usageStatsManager ?: return emptyMap()
        if (!AppUtils.hasUsageStatsPermission(context)) return emptyMap()

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfDay = calendar.timeInMillis
        val now = System.currentTimeMillis()

        if (now <= startOfDay) return emptyMap()

        val usageDurationMap = mutableMapOf<String, Long>()
        val lastResumeMap = mutableMapOf<String, Long>()

        val events = manager.queryEvents(startOfDay, now)
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val eventTime = event.timeStamp

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    // Mark resumption time clamped to startOfDay
                    lastResumeMap[pkg] = eventTime.coerceAtLeast(startOfDay)
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val resumedAt = lastResumeMap.remove(pkg)
                    if (resumedAt != null && eventTime > resumedAt) {
                        val sessionDuration = (eventTime - resumedAt).coerceAtLeast(0L)
                        usageDurationMap[pkg] = (usageDurationMap[pkg] ?: 0L) + sessionDuration
                    }
                }
            }
        }

        // Account for any app currently active in foreground right now
        for ((pkg, resumedAt) in lastResumeMap) {
            if (now > resumedAt) {
                val currentSession = (now - resumedAt).coerceAtLeast(0L)
                usageDurationMap[pkg] = (usageDurationMap[pkg] ?: 0L) + currentSession
            }
        }

        // Convert milliseconds to seconds
        val usageMapSeconds = mutableMapOf<String, Long>()
        for ((pkg, durationMs) in usageDurationMap) {
            val seconds = durationMs / 1000
            if (seconds > 0) {
                usageMapSeconds[pkg] = seconds
            }
        }

        // Fallback: If queryEvents returned nothing (e.g. system pruned events),
        // use queryUsageStats but strictly bound to today by taking the minimum of totalTimeInForeground
        // and elapsed time since midnight, never summing multiple buckets.
        if (usageMapSeconds.isEmpty()) {
            val stats = manager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startOfDay,
                now
            ) ?: return emptyMap()

            val maxPossibleSecondsToday = (now - startOfDay) / 1000
            for (stat in stats) {
                if (stat.lastTimeStamp >= startOfDay) {
                    val foregroundSec = (stat.totalTimeInForeground / 1000).coerceAtMost(maxPossibleSecondsToday)
                    if (foregroundSec > 0) {
                        val existing = usageMapSeconds[stat.packageName] ?: 0L
                        usageMapSeconds[stat.packageName] = maxOf(existing, foregroundSec)
                    }
                }
            }
        }

        return usageMapSeconds
    }

    /**
     * Count app openings for today by inspecting MOVE_TO_FOREGROUND events
     */
    fun getTodayAppOpenCounts(): Map<String, Int> {
        val manager = usageStatsManager ?: return emptyMap()
        if (!AppUtils.hasUsageStatsPermission(context)) return emptyMap()

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfDay = calendar.timeInMillis
        val now = System.currentTimeMillis()

        val events = manager.queryEvents(startOfDay, now)
        val openCounts = mutableMapOf<String, Int>()
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                val pkg = event.packageName
                openCounts[pkg] = (openCounts[pkg] ?: 0) + 1
            }
        }
        return openCounts
    }

    /**
     * Syncs today's usage stats into local Room database for offline analytics
     */
    suspend fun syncUsageToDatabase() {
        val usageMap = getTodayPackageUsageMap()
        if (usageMap.isEmpty()) return

        val today = AppUtils.getTodayDateString()
        val monitoredApps = appDao.getMonitoredAppsSync().associateBy { it.packageName }

        val sessions = mutableListOf<UsageSessionEntity>()
        for ((pkg, duration) in usageMap) {
            val app = monitoredApps[pkg]
            if (app != null) {
                sessions.add(
                    UsageSessionEntity(
                        packageName = pkg,
                        appName = app.appName,
                        startTime = System.currentTimeMillis() - (duration * 1000),
                        endTime = System.currentTimeMillis(),
                        durationSeconds = duration,
                        date = today
                    )
                )
            }
        }
        if (sessions.isNotEmpty()) {
            usageSessionDao.insertSessions(sessions)
        }
    }
}
