package com.stopscroll.app.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.stopscroll.app.data.dao.*
import com.stopscroll.app.data.entities.*

@Database(
    entities = [
        AppEntity::class,
        UsageSessionEntity::class,
        FocusSessionEntity::class,
        InterventionEntity::class,
        DailySummaryEntity::class,
        AchievementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
    abstract fun usageSessionDao(): UsageSessionDao
    abstract fun focusDao(): FocusDao
    abstract fun interventionDao(): InterventionDao
    abstract fun dailySummaryDao(): DailySummaryDao
    abstract fun achievementDao(): AchievementDao
}
