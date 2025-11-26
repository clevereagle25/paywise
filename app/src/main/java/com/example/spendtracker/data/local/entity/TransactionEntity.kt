package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType {
    DEBIT, CREDIT, TRANSFER
}

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["smsId"], unique = true),
        Index(value = ["accountId"]),
        Index(value = ["categoryId"]),
        Index(value = ["status"]),
        Index(value = ["timestamp"]),
        Index(value = ["counterpartyName"])  // For efficient counterparty queries
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long?,
    val categoryId: Long? = null,
    val amount: Double,
    val type: TransactionType,
    val merchant: String,
    val timestamp: Long,
    val smsId: String? = null,
    val source: TransactionSource = TransactionSource.SMS,
    val status: TransactionStatus = TransactionStatus.PENDING,
    val note: String? = null,
    val relatedTransactionId: Long? = null, // For refunds/cashback
    val cashbackEarned: Double = 0.0,
    val originalSmsBody: String? = null,
    val rawSmsSender: String? = null, // SMS sender (e.g., "HDFCBK", "ICICIB")
    val referenceId: String? = null, // UPI ref, transaction ID, etc.
    
    // Enhanced fields for transaction details
    val counterpartyName: String? = null, // Merchant/payee/payer name
    val accountName: String? = null, // Account display name (e.g., "ICICI Bank A/C")
    val accountLast4: String? = null, // Last 4 digits of account (e.g., "030")
    val bankCodeOrShortName: String? = null, // Bank identifier (e.g., "ICICI", "HDFC")
    val rawSmsTimestamp: Long? = null, // Original SMS timestamp
    val channel: String? = null // Transaction channel (UPI, CARD, NET_BANKING, WALLET, BANK_TRANSFER)
)

enum class TransactionSource {
    SMS, MANUAL
}

enum class TransactionStatus {
    PENDING, CONFIRMED
}
