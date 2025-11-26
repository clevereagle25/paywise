package com.example.spendtracker.data.mapper

import com.example.spendtracker.data.local.entity.TransactionEntity
import com.example.spendtracker.data.local.entity.TransactionSource as EntitySource
import com.example.spendtracker.data.local.entity.TransactionStatus as EntityStatus
import com.example.spendtracker.data.local.entity.TransactionType as EntityType
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.model.TransactionType
import java.util.Date

fun TransactionEntity.toDomain(): Transaction {
    return Transaction(
        id = id,
        accountId = accountId,
        categoryId = categoryId,
        amount = amount,
        type = TransactionType.valueOf(type.name),
        merchant = merchant,
        timestamp = Date(timestamp),
        smsId = smsId,
        source = TransactionSource.valueOf(source.name),
        status = TransactionStatus.valueOf(status.name),
        note = note,
        relatedTransactionId = this.relatedTransactionId,
        cashbackEarned = this.cashbackEarned,
        originalSmsBody = this.originalSmsBody,
        rawSmsSender = this.rawSmsSender,
        referenceId = this.referenceId,
        
        // Enhanced fields with fallback logic for backward compatibility
        counterpartyName = this.counterpartyName 
            ?: this.merchant.takeIf { it.isNotBlank() } 
            ?: "Unknown",
        accountName = this.accountName ?: "Account",
        accountLast4 = this.accountLast4 ?: "",
        bankCodeOrShortName = this.bankCodeOrShortName,
        rawSmsTimestamp = this.rawSmsTimestamp,
        channel = this.channel
    )
}

fun Transaction.toEntity(): TransactionEntity {
    return TransactionEntity(
        id = this.id,
        accountId = this.accountId,
        categoryId = this.categoryId,
        amount = this.amount,
        type = EntityType.valueOf(this.type.name),
        merchant = this.merchant,
        timestamp = this.timestamp.time,
        smsId = this.smsId,
        source = EntitySource.valueOf(this.source.name),
        status = EntityStatus.valueOf(this.status.name),
        note = this.note,
        relatedTransactionId = this.relatedTransactionId,
        cashbackEarned = this.cashbackEarned,
        originalSmsBody = this.originalSmsBody,
        rawSmsSender = this.rawSmsSender,
        referenceId = this.referenceId,
        
        // Enhanced fields
        counterpartyName = this.counterpartyName.takeIf { it != "Unknown" },
        accountName = this.accountName.takeIf { it != "Account" },
        accountLast4 = this.accountLast4.takeIf { it.isNotBlank() },
        bankCodeOrShortName = this.bankCodeOrShortName,
        rawSmsTimestamp = this.rawSmsTimestamp,
        channel = this.channel
    )
}
