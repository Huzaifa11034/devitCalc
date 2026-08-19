package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "debit_expenses")
data class DebitExpense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val topicId: Long,
    val topicName: String,
    val topicIcon: String,
    val topicColor: String,
    val amount: Double,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val dateString: String, // Format: "yyyy-MM-dd" e.g. "2026-08-13"
    val monthYearString: String // Format: "yyyy-MM" e.g. "2026-08"
)
