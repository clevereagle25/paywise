package com.example.spendtracker.domain.parser

import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.model.TransactionType
import java.util.Date
import java.util.regex.Pattern
import javax.inject.Inject

class SbiParserStrategy @Inject constructor() : ParserStrategy {

    // Example: "Dear Customer, INR 2000.00 debited from A/c XX1234 on 20-Nov-25 to VPA merchant@paytm"
    private val amountRegex = Pattern.compile("(?i)(?:rs\\.?|inr)\\s*([\\d,]+\\.?\\d*)")
    private val merchantRegex = Pattern.compile("(?i)(?:to|at)\\s+(?:VPA\\s+)?([a-zA-Z0-9@\\s\\*\\.]+?)(?:\\.|Info|Ref|Avl)")
    
    override fun canParse(sender: String, body: String): Boolean {
        return sender.contains("SBI", ignoreCase = true) || 
               sender.contains("SBIINB", ignoreCase = true)
    }

    override fun parse(sender: String, body: String, timestamp: Long): Transaction? {
        if (body.contains("otp", ignoreCase = true)) return null

        val type = when {
            body.contains("debited", ignoreCase = true) || 
            body.contains("withdrawn", ignoreCase = true) -> TransactionType.DEBIT
            body.contains("credited", ignoreCase = true) || 
            body.contains("deposited", ignoreCase = true) -> TransactionType.CREDIT
            else -> return null
        }

        val amountMatcher = amountRegex.matcher(body)
        if (!amountMatcher.find()) return null
        val amountStr = amountMatcher.group(1)?.replace(",", "") ?: return null
        val amount = amountStr.toDoubleOrNull() ?: return null

        val merchantMatcher = merchantRegex.matcher(body)
        val merchant = if (merchantMatcher.find()) {
            merchantMatcher.group(1)?.trim() ?: "SBI Transaction"
        } else {
            "SBI Transaction"
        }

        return Transaction(
            accountId = null,
            amount = amount,
            type = type,
            merchant = merchant,
            timestamp = Date(timestamp),
            smsId = "${sender}_${timestamp}_$amount",
            source = TransactionSource.SMS,
            status = TransactionStatus.CONFIRMED,
            note = null
        )
    }
}
