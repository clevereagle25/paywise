package com.example.spendtracker.domain.parser

import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.model.TransactionType
import java.util.Date
import java.util.regex.Pattern
import javax.inject.Inject

class DefaultParserStrategy @Inject constructor() : ParserStrategy {

    private val amountRegex = Pattern.compile("(?i)(?:rs\\.?|inr)\\s*([\\d,]+\\.?\\d*)")
    private val merchantRegex = Pattern.compile("(?i)(?:at|to|info)\\s+([a-zA-Z0-9\\s\\*\\.]+)")
    private val accountRegex = Pattern.compile("(?i)(?:a\\/c|card|ending)\\s*(?:no\\.?)?\\s*[x*]*(\\d{4})")
    
    private val debitKeywords = listOf("debited", "spent", "paid", "withdrawn", "sent")
    private val creditKeywords = listOf("credited", "received", "refunded", "added")

    override fun canParse(sender: String, body: String): Boolean {
        return true // Fallback strategy
    }

    override fun parse(sender: String, body: String, timestamp: Long): Transaction? {
        if (body.contains("otp", ignoreCase = true) || body.contains("code", ignoreCase = true)) {
            return null
        }

        val type = when {
            debitKeywords.any { body.contains(it, ignoreCase = true) } -> TransactionType.DEBIT
            creditKeywords.any { body.contains(it, ignoreCase = true) } -> TransactionType.CREDIT
            else -> return null
        }

        val amountMatcher = amountRegex.matcher(body)
        if (!amountMatcher.find()) return null
        val amountStr = amountMatcher.group(1)?.replace(",", "") ?: return null
        val amount = amountStr.toDoubleOrNull() ?: return null

        val merchantMatcher = merchantRegex.matcher(body)
        val merchant = if (merchantMatcher.find()) {
            merchantMatcher.group(1)?.trim() ?: "Unknown"
        } else {
            "Unknown"
        }

        val accountMatcher = accountRegex.matcher(body)
        val last4 = if (accountMatcher.find()) {
            accountMatcher.group(1)
        } else {
            null
        }

        return Transaction(
            accountId = null, // Needs linking logic
            amount = amount,
            type = type,
            merchant = merchant,
            timestamp = Date(timestamp),
            smsId = "${sender}_${timestamp}_$amount",
            source = TransactionSource.SMS,
            status = TransactionStatus.CONFIRMED, // Auto-confirm all valid SMS transactions
            note = null
        )
    }
}
