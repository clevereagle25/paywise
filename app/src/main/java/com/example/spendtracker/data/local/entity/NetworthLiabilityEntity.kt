package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "networth_liabilities")
data class NetworthLiabilityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                // e.g., "Credit Card", "Personal Loan"
    val category: String,            // e.g., "Credit Card", "Loan", "Other"
    val currentValue: Long,          // absolute liability value (no sign)
    val createdAt: Long,
    val updatedAt: Long
)
