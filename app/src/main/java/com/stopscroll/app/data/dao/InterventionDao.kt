package com.stopscroll.app.data.dao

import androidx.room.*
import com.stopscroll.app.data.entities.InterventionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InterventionDao {
    @Query("SELECT * FROM interventions WHERE date = :date ORDER BY timestamp DESC")
    fun getInterventionsForDate(date: String): Flow<List<InterventionEntity>>

    @Query("SELECT COUNT(*) FROM interventions WHERE date = :date")
    suspend fun getInterventionCountForDate(date: String): Int

    @Query("SELECT COUNT(*) FROM interventions WHERE date = :date")
    fun observeInterventionCountForDate(date: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM interventions WHERE userAction = 'RETURN_HOME' OR userAction = 'START_FOCUS'")
    fun observeReclaimedInterventions(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntervention(intervention: InterventionEntity)

    @Query("DELETE FROM interventions")
    suspend fun clearAll()
}
