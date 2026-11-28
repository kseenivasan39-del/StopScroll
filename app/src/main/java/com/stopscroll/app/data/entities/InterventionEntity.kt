package com.stopscroll.app.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "interventions",
    indices = [
        Index("packageName"),
        Index("date")
    ]
)
data class InterventionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val packageName: String,
    val appName: String,
    val timestamp: Long,
    val date: String, // Format: YYYY-MM-DD
    val interventionType: String, // "DAILY_LIMIT_REACHED", "FOCUS_RESTRICTION", "INTENTIONAL_PAUSE"
    val userAction: String // "RETURN_HOME", "START_FOCUS", "INTENTIONAL_OVERRIDE", "TOOK_BREAK"
)
