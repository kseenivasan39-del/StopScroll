package com.stopscroll.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val unlockedAt: Long? = null,
    val isUnlocked: Boolean = false
)
