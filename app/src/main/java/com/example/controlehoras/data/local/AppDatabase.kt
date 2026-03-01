package com.example.controlehoras.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.controlehoras.data.local.dao.DailySummaryDao
import com.example.controlehoras.data.local.dao.SettingsDao
import com.example.controlehoras.data.local.dao.TimeRecordDao
import com.example.controlehoras.data.local.entity.DailySummary
import com.example.controlehoras.data.local.entity.Settings
import com.example.controlehoras.data.local.entity.TimeRecord

@Database(
    entities = [TimeRecord::class, DailySummary::class, Settings::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun timeRecordDao(): TimeRecordDao
    abstract fun dailySummaryDao(): DailySummaryDao
    abstract fun settingsDao(): SettingsDao
}