package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AccountType {
    BANK, CREDIT_CARD, CASH, WALLET, UPI
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType,
    val balance: Double = 0.0,
    val statementDate: Int? = null, // Day of month
    val dueDate: Int? = null,       // Day of month
    val last4Digits: String? = null // For SMS matching
)
