package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class PatternType {
    DEBIT, CREDIT, BILL_DUE, CASHBACK
}

@Entity(tableName = "sms_patterns")
data class SmsPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderId: String, // e.g., "HDFCBK"
    val regex: String,
    val type: PatternType,
    val merchantGroup: String? = null // To auto-categorize
)
