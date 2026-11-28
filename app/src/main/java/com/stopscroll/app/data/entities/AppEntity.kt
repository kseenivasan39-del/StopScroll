package com.stopscroll.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "apps")
data class AppEntity(
    @PrimaryKey
    val packageName: String,
    val appName: String,
    val isMonitored: Boolean = false,
    val dailyLimitMinutes: Int = 30, // Default 30 min limit
    val isExcluded: Boolean = false,
    val category: String = "Productivity",
    val installedTimestamp: Long = System.currentTimeMillis()
)
