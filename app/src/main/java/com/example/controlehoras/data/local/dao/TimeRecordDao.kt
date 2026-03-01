package com.example.controlehoras.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.controlehoras.data.local.entity.TimeRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeRecordDao {
    @Query("SELECT * FROM time_records WHERE date = :date ORDER BY timestamp ASC")
    fun getTimeRecordsByDate(date: String): Flow<List<TimeRecord>>

    @Query("SELECT * FROM time_records WHERE date BETWEEN :startDate AND :endDate ORDER BY timestamp ASC")
    fun getTimeRecordsByDateRange(startDate: String, endDate: String): Flow<List<TimeRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(timeRecord: TimeRecord)

    @Update
    suspend fun update(timeRecord: TimeRecord)

    @Delete
    suspend fun delete(timeRecord: TimeRecord)

    @Query("DELETE FROM time_records WHERE date = :date AND type = 'ABSENCE'")
    suspend fun deleteAbsenceByDate(date: String)

    @Query("SELECT * FROM time_records WHERE date = :date ORDER BY timestamp ASC")
    suspend fun getTimeRecordsByDateSync(date: String): List<TimeRecord>

    @Query("SELECT DISTINCT date FROM time_records")
    fun getDatesWithRecords(): Flow<List<String>>
}
