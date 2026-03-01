package com.example.controlehoras.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class Settings(
    @PrimaryKey val id: Int = 1,
    val standardWorkDayMinutes: Int = 480, // 8 hours
    val toleranceMinutes: Int = 10
)