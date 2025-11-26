package com.example.spendtracker.domain.parser

import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.model.TransactionType
import java.util.Date
import java.util.regex.Pattern
import javax.inject.Inject

class UpiParserStrategy @Inject constructor() : ParserStrategy {

    // Example: "You sent Rs. 500.00 to RAJESH via Google Pay"
    // Example: "Rs 250 paid to merchant@paytm via PhonePe"
    private val amountRegex = Pattern.compile("(?i)(?:rs\\.?|inr)\\s*([\\d,]+\\.?\\d*)")
    private val merchantRegex = Pattern.compile("(?i)(?:to|from)\\s+([a-zA-Z0-9@\\s]+?)(?:\\s+via|\\.|$)")
    
    override fun canParse(sender: String, body: String): Boolean {
        val upiKeywords = listOf("gpay", "google pay", "paytm", "phonepe", "phone pe", "upi")
        return upiKeywords.any { sender.contains(it, ignoreCase = true) || body.contains(it, ignoreCase = true) }
    }

    override fun parse(sender: String, body: String, timestamp: Long): Transaction? {
        if (body.contains("otp", ignoreCase = true)) return null

        val type = when {
            body.contains("sent", ignoreCase = true) || 
            body.contains("paid", ignoreCase = true) -> TransactionType.DEBIT
            body.contains("received", ignoreCase = true) || 
            body.contains("got", ignoreCase = true) -> TransactionType.CREDIT
            else -> return null
        }

        val amountMatcher = amountRegex.matcher(body)
        if (!amountMatcher.find()) return null
        val amountStr = amountMatcher.group(1)?.replace(",", "") ?: return null
        val amount = amountStr.toDoubleOrNull() ?: return null

        val merchantMatcher = merchantRegex.matcher(body)
        val merchant = if (merchantMatcher.find()) {
            merchantMatcher.group(1)?.trim() ?: "UPI Transaction"
        } else {
            "UPI Transaction"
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
            note = null,
            originalSmsBody = body,
            rawSmsSender = sender,
            counterpartyName = merchant,
            accountName = "UPI Account",
            channel = "UPI"
        )
    }
}
