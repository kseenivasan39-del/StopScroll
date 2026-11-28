package com.stopscroll.app.domain.repository

import com.stopscroll.app.domain.models.DailyUsageStats
import com.stopscroll.app.domain.models.InstalledApp
import kotlinx.coroutines.flow.Flow

interface UsageRepository {
    fun getInstalledApps(): Flow<List<InstalledApp>>
    suspend fun refreshInstalledApps()
    suspend fun setAppMonitored(packageName: String, isMonitored: Boolean)
    suspend fun setAppDailyLimit(packageName: String, limitMinutes: Int)
    suspend fun setAppExcluded(packageName: String, isExcluded: Boolean)
    suspend fun getTodayUsageSecondsForApp(packageName: String): Long
    fun getTodayUsageSummary(): Flow<DailyUsageStats>
    suspend fun syncUsageWithSystem()
    fun getPastSevenDaysStats(): Flow<List<DailyUsageStats>>
}
