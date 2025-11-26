package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "networth_assets")
data class NetworthAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                // e.g., "HDFC FD", "Gold"
    val category: String,            // e.g., "Fixed Deposit", "Gold", "Debt", "Alternate", "Liquid", "Other"
    val currentValue: Long,          // store in paise (or smallest currency unit)
    val createdAt: Long,             // epoch millis
    val updatedAt: Long              // epoch millis
)
