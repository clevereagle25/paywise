package com.example.spendtracker.domain.model

import java.util.Date

enum class TransactionType {
    DEBIT, CREDIT, TRANSFER
}

enum class TransactionSource {
    SMS, MANUAL
}

enum class TransactionStatus {
    PENDING, CONFIRMED
}

data class Transaction(
    val id: Long = 0,
    val accountId: Long?,
    val categoryId: Long? = null,
    val amount: Double,
    val type: TransactionType,
    val merchant: String,
    val timestamp: Date,
    val smsId: String? = null,
    val source: TransactionSource,
    val status: TransactionStatus,
    val note: String? = null,
    val relatedTransactionId: Long? = null,
    val cashbackEarned: Double = 0.0,
    val originalSmsBody: String? = null,
    val rawSmsSender: String? = null,
    val referenceId: String? = null,
    
    // Enhanced fields for transaction details
    val counterpartyName: String = "Unknown", // Non-nullable with fallback
    val accountName: String = "Account", // Non-nullable with fallback
    val accountLast4: String = "", // Non-nullable, empty if not available
    val bankCodeOrShortName: String? = null, // Nullable, for logo mapping
    val rawSmsTimestamp: Long? = null, // Nullable, original SMS timestamp
    val channel: String? = null // Transaction channel (UPI, CARD, NET_BANKING, etc.)
)
