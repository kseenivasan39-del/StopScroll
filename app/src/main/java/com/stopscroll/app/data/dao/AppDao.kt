package com.stopscroll.app.data.dao

import androidx.room.*
import com.stopscroll.app.data.entities.AppEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM apps ORDER BY appName ASC")
    fun getAllApps(): Flow<List<AppEntity>>

    @Query("SELECT * FROM apps WHERE isMonitored = 1")
    fun getMonitoredApps(): Flow<List<AppEntity>>

    @Query("SELECT * FROM apps WHERE isMonitored = 1")
    suspend fun getMonitoredAppsSync(): List<AppEntity>

    @Query("SELECT * FROM apps WHERE packageName = :packageName LIMIT 1")
    suspend fun getApp(packageName: String): AppEntity?

    @Query("SELECT * FROM apps WHERE isExcluded = 1")
    fun getExcludedApps(): Flow<List<AppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApps(apps: List<AppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApp(app: AppEntity)

    @Update
    suspend fun updateApp(app: AppEntity)

    @Query("UPDATE apps SET isMonitored = :isMonitored WHERE packageName = :packageName")
    suspend fun updateMonitoredStatus(packageName: String, isMonitored: Boolean)

    @Query("UPDATE apps SET dailyLimitMinutes = :limitMinutes WHERE packageName = :packageName")
    suspend fun updateDailyLimit(packageName: String, limitMinutes: Int)

    @Query("UPDATE apps SET isExcluded = :isExcluded WHERE packageName = :packageName")
    suspend fun updateExcludedStatus(packageName: String, isExcluded: Boolean)

    @Query("DELETE FROM apps")
    suspend fun clearAll()
}
