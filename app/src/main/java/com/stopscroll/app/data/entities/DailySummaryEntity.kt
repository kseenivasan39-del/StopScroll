package com.stopscroll.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_summaries")
data class DailySummaryEntity(
    @PrimaryKey
    val date: String, // Format: YYYY-MM-DD
    val totalTrackedUsageSeconds: Long = 0,
    val monitoredUsageSeconds: Long = 0,
    val focusDurationMinutes: Int = 0,
    val interventionCount: Int = 0,
    val appOpenCount: Int = 0,
    val timeSavedMinutes: Int = 0,
    val goalMet: Boolean = true
)
