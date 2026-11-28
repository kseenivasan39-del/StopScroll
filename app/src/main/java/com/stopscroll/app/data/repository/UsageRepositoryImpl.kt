package com.stopscroll.app.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.stopscroll.app.data.dao.*
import com.stopscroll.app.data.entities.AppEntity
import com.stopscroll.app.data.preferences.PreferencesManager
import com.stopscroll.app.domain.models.DailyUsageStats
import com.stopscroll.app.domain.models.InstalledApp
import com.stopscroll.app.domain.repository.UsageRepository
import com.stopscroll.app.services.usage.UsageTracker
import com.stopscroll.app.utils.AppUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsageRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appDao: AppDao,
    private val usageSessionDao: UsageSessionDao,
    private val focusDao: FocusDao,
    private val interventionDao: InterventionDao,
    private val dailySummaryDao: DailySummaryDao,
    private val preferencesManager: PreferencesManager,
    private val usageTracker: UsageTracker
) : UsageRepository {

    override fun getInstalledApps(): Flow<List<InstalledApp>> {
        return appDao.getAllApps().map { entities ->
            val pm = context.packageManager
            val usageMap = usageTracker.getTodayPackageUsageMap()
            entities.map { entity ->
                val icon = try {
                    pm.getApplicationIcon(entity.packageName)
                } catch (e: Exception) {
                    null
                }
                InstalledApp(
                    packageName = entity.packageName,
                    appName = entity.appName,
                    icon = icon,
                    isMonitored = entity.isMonitored,
                    dailyLimitMinutes = entity.dailyLimitMinutes,
                    isExcluded = entity.isExcluded,
                    todayUsageSeconds = usageMap[entity.packageName] ?: 0L
                )
            }
        }.flowOn(Dispatchers.IO)
    }

    override suspend fun refreshInstalledApps() = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val entities = mutableListOf<AppEntity>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo.packageName
            if (pkg == context.packageName) continue // Skip self

            val appName = ri.loadLabel(pm).toString()
            val isSystem = (ri.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

            // Suggest monitoring known distracting social media by default during onboarding
            val isSocialMedia = pkg.contains("instagram") ||
                    pkg.contains("tiktok") ||
                    pkg.contains("youtube") ||
                    pkg.contains("facebook") ||
                    pkg.contains("reddit") ||
                    pkg.contains("twitter") ||
                    pkg.contains("snapchat")

            val existing = appDao.getApp(pkg)
            if (existing == null) {
                entities.add(
                    AppEntity(
                        packageName = pkg,
                        appName = appName,
                        isMonitored = isSocialMedia,
                        dailyLimitMinutes = 30,
                        isExcluded = isSystem && !isSocialMedia
                    )
                )
            }
        }

        if (entities.isNotEmpty()) {
            appDao.insertApps(entities)
        }
    }

    override suspend fun setAppMonitored(packageName: String, isMonitored: Boolean) {
        appDao.updateMonitoredStatus(packageName, isMonitored)
    }

    override suspend fun setAppDailyLimit(packageName: String, limitMinutes: Int) {
        appDao.updateDailyLimit(packageName, limitMinutes)
    }

    override suspend fun setAppExcluded(packageName: String, isExcluded: Boolean) {
        appDao.updateExcludedStatus(packageName, isExcluded)
    }

    override suspend fun getTodayUsageSecondsForApp(packageName: String): Long {
        val usageMap = usageTracker.getTodayPackageUsageMap()
        return usageMap[packageName] ?: 0L
    }

    override fun getTodayUsageSummary(): Flow<DailyUsageStats> = flow {
        val today = AppUtils.getTodayDateString()
        val usageMap = usageTracker.getTodayPackageUsageMap()
        val openCounts = usageTracker.getTodayAppOpenCounts()
        val monitoredApps = appDao.getMonitoredAppsSync()

        var totalMonitoredSeconds = 0L
        var totalAllowedLimitMinutes = 0
        var totalOpens = 0

        monitoredApps.forEach { app ->
            val usedSec = usageMap[app.packageName] ?: 0L
            totalMonitoredSeconds += usedSec
            totalAllowedLimitMinutes += app.dailyLimitMinutes
            totalOpens += openCounts[app.packageName] ?: 0
        }

        val totalDeviceSeconds = usageMap.values.sum()
        val completedFocusMinutes = focusDao.getCompletedMinutesForDate(today) ?: 0
        val interventionCount = interventionDao.getInterventionCountForDate(today)

        // Estimated minutes reclaimed from stopping infinite scrolls (approx 15 min per intervention)
        val timeReclaimedMinutes = interventionCount * 15

        emit(
            DailyUsageStats(
                date = today,
                totalScreenTimeSeconds = totalDeviceSeconds,
                monitoredAppTimeSeconds = totalMonitoredSeconds,
                allowedDailyLimitMinutes = totalAllowedLimitMinutes,
                appOpenCount = totalOpens,
                focusMinutesCompleted = completedFocusMinutes,
                interventionsTriggered = interventionCount,
                timeReclaimedMinutes = timeReclaimedMinutes,
                streakDays = 3 // Real calculation will accumulate in streak engine
            )
        )
    }.flowOn(Dispatchers.IO)

    override suspend fun syncUsageWithSystem() {
        usageTracker.syncUsageToDatabase()
    }

    override fun getPastSevenDaysStats(): Flow<List<DailyUsageStats>> {
        return dailySummaryDao.getPastSevenDays().map { summaries ->
            summaries.map { summary ->
                DailyUsageStats(
                    date = summary.date,
                    totalScreenTimeSeconds = summary.totalTrackedUsageSeconds,
                    monitoredAppTimeSeconds = summary.monitoredUsageSeconds,
                    allowedDailyLimitMinutes = 60,
                    appOpenCount = summary.appOpenCount,
                    focusMinutesCompleted = summary.focusDurationMinutes,
                    interventionsTriggered = summary.interventionCount,
                    timeReclaimedMinutes = summary.timeSavedMinutes,
                    streakDays = 1
                )
            }
        }.flowOn(Dispatchers.IO)
    }
}
