package com.example.spendtracker.domain.parser

import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.model.TransactionType
import java.util.Date
import javax.inject.Inject

/**
 * Parser for Axis Bank SMS messages.
 * Handles card transactions and UPI payments.
 * 
 * Example SMS:
 * "Spent INR 4029.3 Axis Bank Card no. XX4933 20-09-25 20:17:23 IST AIRTEL PAYM"
 */
class AxisParserStrategy @Inject constructor() : ParserStrategy {

    override fun canParse(sender: String, body: String): Boolean {
        return sender.contains("AXIS", ignoreCase = true) ||
               body.contains("Axis Bank", ignoreCase = true)
    }

    override fun parse(sender: String, body: String, timestamp: Long): Transaction? {
        // Extract direction
        val type = ParsingUtils.extractDirection(body) ?: return null
        
        // Extract amount
        val amount = ParsingUtils.extractAmount(body) ?: return null
        
        // Extract account/card last 4
        val accountLast4 = ParsingUtils.extractAccountLast4(body)
        
        // Extract counterparty
        var counterparty = ParsingUtils.extractCounterparty(body, type)
        
        // For Axis card transactions, merchant is often on the same line after timestamp
        if (counterparty == null && body.contains("Card no", ignoreCase = true)) {
            // Pattern: "... IST MERCHANT_NAME"
            val merchantPattern = Regex("IST\\s+([A-Z][A-Z\\s]+?)(?:\\s*\$|\\s+Info|\\.)")
            val match = merchantPattern.find(body)
            if (match != null && match.groupValues.size > 1) {
                counterparty = match.groupValues[1].trim()
            }
        }
        
        // Extract channel
        val channel = ParsingUtils.extractChannel(body)
        
        // Extract reference ID
        val referenceId = ParsingUtils.extractReferenceId(body)
        
        // Parse transaction date
        val txnTimestamp = ParsingUtils.parseTransactionDate(body, timestamp)
        
        return Transaction(
            accountId = null,
            amount = amount,
            type = type,
            merchant = counterparty ?: "Axis Transaction",
            timestamp = Date(txnTimestamp),
            smsId = "${sender}_${timestamp}_$amount",
            source = TransactionSource.SMS,
            status = TransactionStatus.CONFIRMED,
            note = null,
            originalSmsBody = body,
            rawSmsSender = sender,
            referenceId = referenceId,
            counterpartyName = counterparty ?: "Unknown",
            accountLast4 = accountLast4 ?: "",
            accountName = ParsingUtils.formatAccountLabel("Axis", accountLast4),
            bankCodeOrShortName = "AXIS",
            rawSmsTimestamp = timestamp,
            channel = channel
        )
    }
}
