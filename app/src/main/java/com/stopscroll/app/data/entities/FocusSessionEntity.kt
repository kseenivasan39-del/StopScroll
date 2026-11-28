package com.stopscroll.app.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "focus_sessions",
    indices = [
        Index("startTime"),
        Index("date")
    ]
)
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val plannedDurationMinutes: Int,
    val actualDurationMinutes: Int,
    val status: String, // "COMPLETED", "INTERRUPTED", "CANCELLED"
    val date: String, // Format: YYYY-MM-DD
    val notes: String = ""
)
