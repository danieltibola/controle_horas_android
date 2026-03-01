package com.example.controlehoras.data.local.dao

import androidx.room.*
import com.example.controlehoras.data.local.entity.DailySummary
import kotlinx.coroutines.flow.Flow

@Dao
interface DailySummaryDao {
    @Query("SELECT * FROM daily_summaries WHERE date = :date")
    fun getDailySummaryByDate(date: String): Flow<DailySummary?>

    @Query("SELECT * FROM daily_summaries WHERE date = :date")
    suspend fun getDailySummaryByDateSync(date: String): DailySummary?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dailySummary: DailySummary)

    @Query("SELECT * FROM daily_summaries WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun getSummariesInRange(startDate: String, endDate: String): Flow<List<DailySummary>>
}