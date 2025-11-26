package com.example.spendtracker.domain.parser

import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.model.TransactionType
import java.util.Date
import javax.inject.Inject
import android.util.Log

/**
 * Enhanced parser for ICICI Bank SMS messages.
 * Handles UPI, card, and bank transfer transactions.
 * 
 * Example SMS patterns:
 * - "ICICI Bank Acct XX030 debited for Rs 145.00 on 21-Nov-25; AKASH SHIVAJI M credited. UPI:532500689566"
 * - "Rs 250.00 credited to A/C XX1234 on 21-11-25. UPI Ref: 123456789. Avl Bal: Rs 5000.00"
 * - "Rs 500.00 debited from ICICI Bank A/C XX9876 to MERCHANT NAME. Ref: 123456"
 */
class IciciParserStrategy @Inject constructor() : ParserStrategy {

    override fun canParse(sender: String, body: String): Boolean {
        val senderUpper = sender.uppercase()
        // Match patterns: ICICIB, AX-ICICIT, AD-ICICIT, VM-ICICIT, etc.
        return senderUpper.contains("ICICI") || body.contains("ICICI Bank", ignoreCase = true)
    }

    override fun parse(sender: String, body: String, timestamp: Long): Transaction? {
        Log.d("SpendTracker-Parser", "ICICI parse() called for sender: $sender")
        
        // Filter out OTP and non-transactional messages
        if (body.contains("otp", ignoreCase = true) ||
            body.contains("verification code", ignoreCase = true)) {
            Log.d("SpendTracker-Parser", "ICICI: Filtered out OTP/verification SMS")
            return null
        }

        // Extract direction
        val type = ParsingUtils.extractDirection(body)
        if (type == null) {
            Log.d("SpendTracker-Parser", "ICICI: ❌ Direction extraction failed")
            Log.d("SpendTracker-Parser", "ICICI: Body was: ${body.take(200)}")
            return null
        }
        Log.d("SpendTracker-Parser", "ICICI: Direction = $type")
        
        // Extract amount
        val amount = ParsingUtils.extractAmount(body)
        if (amount == null) {
            Log.d("SpendTracker-Parser", "ICICI: ❌ Amount extraction failed")
            return null
        }
        Log.d("SpendTracker-Parser", "ICICI: Amount = $amount")
        
        // Extract account/card last 4
        val accountLast4 = ParsingUtils.extractAccountLast4(body)
        
        Log.d("SpendTracker-Parser", "ICICI Parser: Processing SMS from $sender")
        Log.d("SpendTracker-Parser", "ICICI Parser: Type=$type, Amount=$amount, Last4=$accountLast4")
        Log.d("SpendTracker-Parser", "ICICI Parser: Body snippet: ${body.take(100)}...")
        
        // ICICI-specific pattern: "; NAME credited" for UPI debits
        // This MUST run BEFORE the generic extractCounterparty to catch ICICI format
        var counterparty: String? = null
        if (type == TransactionType.DEBIT && body.contains("credited", ignoreCase = true)) {
            Log.d("SpendTracker-Parser", "ICICI: Checking for '; NAME credited' pattern")
            // Pattern: "; TAHESIN BEGAM A credited" or "; SAINATH SANJAY  credited"
            val pattern = Regex(";\\s*([A-Z][A-Za-z\\s]+?)\\s+credited", RegexOption.IGNORE_CASE)
            val match = pattern.find(body)
            if (match != null && match.groupValues.size > 1) {
                val extractedName = match.groupValues[1].trim()
                Log.d("SpendTracker-Parser", "ICICI: Found match: '$extractedName'")
                // Validate it's not a phone number or generic term
                if (extractedName.length > 2 && extractedName.any { it.isLetter() }) {
                    counterparty = extractedName
                    Log.d("SpendTracker-Parser", "ICICI: ✅ Extracted '$counterparty' from '; NAME credited' pattern")
                } else {
                    Log.d("SpendTracker-Parser", "ICICI: ❌ Rejected '$extractedName' (validation failed)")
                }
            } else {
                Log.d("SpendTracker-Parser", "ICICI: No match found for '; NAME credited' pattern")
            }
        }
        
        // Fall back to generic extraction if ICICI pattern didn't match
        if (counterparty == null) {
            counterparty = ParsingUtils.extractCounterparty(body, type)
            Log.d("SpendTracker-Parser", "ICICI: Generic extraction returned: '$counterparty'")
        }
        
        // Extract channel
        val channel = ParsingUtils.extractChannel(body)
        
        // Extract reference ID
        val referenceId = ParsingUtils.extractReferenceId(body)
        
        // Parse transaction date
        val txnTimestamp = ParsingUtils.parseTransactionDate(body, timestamp)
        
        // Build account name
        val accountName = ParsingUtils.formatAccountLabel("ICICI", accountLast4)
        
        Log.d("SpendTracker-Parser", "ICICI: Final values - Counterparty='$counterparty', Account='$accountName', Ref='$referenceId'")
        
        return Transaction(
            accountId = null,
            amount = amount,
            type = type,
            merchant = counterparty ?: "ICICI Transaction",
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
            bankCodeOrShortName = "ICICI",
            rawSmsTimestamp = timestamp,
            channel = channel
        )
    }
}
