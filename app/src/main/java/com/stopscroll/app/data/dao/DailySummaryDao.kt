package com.stopscroll.app.data.dao

import androidx.room.*
import com.stopscroll.app.data.entities.DailySummaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailySummaryDao {
    @Query("SELECT * FROM daily_summaries WHERE date = :date LIMIT 1")
    suspend fun getSummary(date: String): DailySummaryEntity?

    @Query("SELECT * FROM daily_summaries WHERE date = :date LIMIT 1")
    fun observeSummary(date: String): Flow<DailySummaryEntity?>

    @Query("SELECT * FROM daily_summaries ORDER BY date DESC LIMIT 7")
    fun getPastSevenDays(): Flow<List<DailySummaryEntity>>

    @Query("SELECT * FROM daily_summaries ORDER BY date DESC LIMIT 30")
    fun getPastThirtyDays(): Flow<List<DailySummaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(summary: DailySummaryEntity)

    @Query("SELECT COUNT(*) FROM daily_summaries WHERE goalMet = 1")
    fun getDaysGoalMetCount(): Flow<Int>

    @Query("DELETE FROM daily_summaries")
    suspend fun clearAll()
}
