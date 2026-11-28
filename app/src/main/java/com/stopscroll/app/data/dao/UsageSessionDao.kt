package com.stopscroll.app.data.dao

import androidx.room.*
import com.stopscroll.app.data.entities.UsageSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageSessionDao {
    @Query("SELECT * FROM usage_sessions WHERE date = :date ORDER BY startTime DESC")
    fun getSessionsForDate(date: String): Flow<List<UsageSessionEntity>>

    @Query("SELECT * FROM usage_sessions WHERE date = :date")
    suspend fun getSessionsForDateSync(date: String): List<UsageSessionEntity>

    @Query("SELECT SUM(durationSeconds) FROM usage_sessions WHERE packageName = :packageName AND date = :date")
    suspend fun getUsageForPackageOnDate(packageName: String, date: String): Long?

    @Query("SELECT packageName, appName, SUM(durationSeconds) as totalDuration FROM usage_sessions WHERE date = :date GROUP BY packageName ORDER BY totalDuration DESC")
    fun getAppUsageSummaryForDate(date: String): Flow<List<AppUsageAggregate>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: UsageSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<UsageSessionEntity>)

    @Query("DELETE FROM usage_sessions WHERE date < :beforeDate")
    suspend fun deleteOldSessions(beforeDate: String)

    @Query("DELETE FROM usage_sessions")
    suspend fun clearAll()
}

data class AppUsageAggregate(
    val packageName: String,
    val appName: String,
    val totalDuration: Long
)
