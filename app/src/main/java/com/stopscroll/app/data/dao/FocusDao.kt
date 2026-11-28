package com.stopscroll.app.data.dao

import androidx.room.*
import com.stopscroll.app.data.entities.FocusSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE date = :date ORDER BY startTime DESC")
    fun getSessionsForDate(date: String): Flow<List<FocusSessionEntity>>

    @Query("SELECT SUM(actualDurationMinutes) FROM focus_sessions WHERE status = 'COMPLETED' AND date = :date")
    suspend fun getCompletedMinutesForDate(date: String): Int?

    @Query("SELECT COUNT(*) FROM focus_sessions WHERE status = 'COMPLETED' AND date = :date")
    suspend fun getCompletedSessionCountForDate(date: String): Int

    @Query("SELECT SUM(actualDurationMinutes) FROM focus_sessions WHERE status = 'COMPLETED'")
    fun getTotalCompletedMinutes(): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Update
    suspend fun updateSession(session: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}
