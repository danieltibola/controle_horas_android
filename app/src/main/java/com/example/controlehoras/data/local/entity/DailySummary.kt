package com.example.controlehoras.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_summaries")
data class DailySummary(
    @PrimaryKey val date: String, // format YYYY-MM-DD
    val description: String = "",
    val totalMinutesWorked: Int = 0,
    val balanceMinutes: Int = 0 // Positive for extra, negative for debt
)
