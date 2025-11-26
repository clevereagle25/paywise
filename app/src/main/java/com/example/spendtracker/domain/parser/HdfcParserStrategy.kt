package com.example.spendtracker.domain.parser

import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.model.TransactionType
import java.util.Date
import javax.inject.Inject

/**
 * Enhanced parser for HDFC Bank SMS messages.
 * Handles UPI, card, and bank transfer transactions.
 * 
 * Example SMS patterns:
 * - "Sent Rs.10.00 From HDFC Bank A/C *2236 To ASHRAF MOIZODDIN USTAD On 19/11/25 Ref 532348677660"
 * - "Rs. 1200.00 debited from a/c ending 1234 to AMAZON PAY. Info: 123456"
 * - "Rs 500.00 credited to A/C *1234 on 20-Nov-25. UPI Ref: 123456789"
 */
class HdfcParserStrategy @Inject constructor() : ParserStrategy {

    override fun canParse(sender: String, body: String): Boolean {
        val senderUpper = sender.uppercase()
        // Match patterns: HDFCBK, JX-HDFCBK, AD-HDFCBK, VM-HDFCBK, etc.
        return senderUpper.contains("HDFC") || body.contains("HDFC Bank", ignoreCase = true)
    }

    override fun parse(sender: String, body: String, timestamp: Long): Transaction? {
        // Filter out OTP and non-transactional messages
        if (body.contains("otp", ignoreCase = true) ||
            body.contains("verification code", ignoreCase = true)) {
            return null
        }

        // Extract direction
        val type = ParsingUtils.extractDirection(body) ?: return null
        
        // Extract amount
        val amount = ParsingUtils.extractAmount(body) ?: return null
        
        // Extract account/card last 4
        val accountLast4 = ParsingUtils.extractAccountLast4(body)
        android.util.Log.d("SpendTracker-HDFC", "Extracted accountLast4: '$accountLast4'")
        
        // Extract counterparty
        var counterparty: String? = null
        
        // For credit cards, extract merchant from "At MERCHANT" pattern
        if (accountLast4?.startsWith("CARD:") == true) {
            android.util.Log.d("SpendTracker-HDFC", "Detected CREDIT CARD transaction")
            counterparty = ParsingUtils.extractMerchantFromCard(body)
            android.util.Log.d("SpendTracker-HDFC", "Extracted merchant: '$counterparty'")
        } else {
            android.util.Log.d("SpendTracker-HDFC", "Regular account transaction (not a card)")
        }
        
        // Fall back to generic extraction if no merchant found
        if (counterparty == null) {
            counterparty = ParsingUtils.extractCounterparty(body, type)
            android.util.Log.d("SpendTracker-HDFC", "Generic counterparty: '$counterparty'")
        }
        
        // Extract channel
        val channel = ParsingUtils.extractChannel(body)
        
        // Extract reference ID
        val referenceId = ParsingUtils.extractReferenceId(body)
        
        // Parse transaction date
        val txnTimestamp = ParsingUtils.parseTransactionDate(body, timestamp)
        
        // Build account name
        val accountName = ParsingUtils.formatAccountLabel("HDFC", accountLast4)
        android.util.Log.d("SpendTracker-HDFC", "Formatted accountName: '$accountName'")
        android.util.Log.d("SpendTracker-HDFC", "Final counterparty: '$counterparty'")
        
        return Transaction(
            accountId = null,
            amount = amount,
            type = type,
            merchant = counterparty ?: "HDFC Transaction",
            timestamp = Date(txnTimestamp),
            smsId = "${sender}_${timestamp}_$amount",
            source = TransactionSource.SMS,
            status = TransactionStatus.CONFIRMED,
            note = null,
            originalSmsBody = body,
            rawSmsSender = sender,
            referenceId = referenceId,
            counterpartyName = counterparty ?: "Unknown",
            accountName = accountName,
            accountLast4 = accountLast4 ?: "",
            bankCodeOrShortName = "HDFC",
            rawSmsTimestamp = timestamp,
            channel = channel
        )
    }
}
