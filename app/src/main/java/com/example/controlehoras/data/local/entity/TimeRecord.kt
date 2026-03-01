package com.example.controlehoras.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "time_records")
data class TimeRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String, // format YYYY-MM-DD
    val timestamp: LocalDateTime,
    val type: RecordType
)

enum class RecordType {
    ENTRY,
    EXIT,
    ABSENCE
}
