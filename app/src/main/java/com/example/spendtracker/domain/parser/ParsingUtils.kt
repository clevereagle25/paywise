package com.example.spendtracker.domain.parser

import com.example.spendtracker.domain.model.TransactionType
import java.text.SimpleDateFormat
import java.util.*

/**
 * Common utility functions for parsing SMS transaction data.
 * Supports multiple banks and transaction formats.
 */
object ParsingUtils {

    /**
     * Extract transaction amount from SMS body.
     * Supports: Rs, Rs., INR, ₹
     */
    fun extractAmount(body: String): Double? {
        val patterns = listOf(
            Regex("(?i)(?:rs\\.?|inr|₹)\\s*([\\d,]+(?:\\.\\d{1,2})?)", RegexOption.IGNORE_CASE),
            Regex("(?i)spent\\s+inr\\s*([\\d,]+(?:\\.\\d{1,2})?)", RegexOption.IGNORE_CASE),
            Regex("(?i)(?:debited|credited)\\s+(?:for\\s+)?(?:rs\\.?|inr)\\s*([\\d,]+(?:\\.\\d{1,2})?)", RegexOption.IGNORE_CASE)
        )
        
        for (pattern in patterns) {
            val match = pattern.find(body)
            if (match != null && match.groupValues.size > 1) {
                val amountStr = match.groupValues[1].replace(",", "")
                return amountStr.toDoubleOrNull()
            }
        }
        return null
    }

    /**
     * Detect transaction direction (INCOME vs EXPENSE).
     * Returns null if ambiguous.
     */
    fun extractDirection(body: String): TransactionType? {
        val lowerBody = body.lowercase()
        
        val debitKeywords = listOf(
            "debited", "spent", "sent", "paid", "payment made",
            "purchase", "withdrawn", "deducted", "upi-dr", "transfer to"
        )
        
        val creditKeywords = listOf(
            "credited", "received", "deposited", "refund",
            "upi-cr", "neft cr", "imps cr", "transfer from", "salary credited"
        )
        
        val hasDebit = debitKeywords.any { lowerBody.contains(it) }
        val hasCredit = creditKeywords.any { lowerBody.contains(it) }
        
        // If both appear (e.g., "Acct debited... NAME credited"), use the FIRST occurrence
        if (hasDebit && hasCredit) {
            val firstDebitIndex = debitKeywords.mapNotNull { keyword ->
                val index = lowerBody.indexOf(keyword)
                if (index >= 0) index to keyword else null
            }.minByOrNull { it.first }
            
            val firstCreditIndex = creditKeywords.mapNotNull { keyword ->
                val index = lowerBody.indexOf(keyword)
                if (index >= 0) index to keyword else null
            }.minByOrNull { it.first }
            
            return when {
                firstDebitIndex != null && firstCreditIndex != null -> {
                    if (firstDebitIndex.first < firstCreditIndex.first) {
                        TransactionType.DEBIT
                    } else {
                        TransactionType.CREDIT
                    }
                }
                firstDebitIndex != null -> TransactionType.DEBIT
                firstCreditIndex != null -> TransactionType.CREDIT
                else -> null
            }
        }
        
        return when {
            hasDebit && !hasCredit -> TransactionType.DEBIT
            hasCredit && !hasDebit -> TransactionType.CREDIT
            else -> null
        }
    }

    /**
     * Extract bank name from SMS sender or body.
     */
    fun extractBankName(sender: String, body: String): String? {
        val senderUpper = sender.uppercase()
        val bodyUpper = body.uppercase()
        
        // Check sender first
        val bankMap = mapOf(
            "HDFC" to "HDFC Bank",
            "ICICI" to "ICICI Bank",
            "SBI" to "State Bank of India",
            "AXIS" to "Axis Bank",
            "KOTAK" to "Kotak Mahindra Bank",
            "PAYTM" to "Paytm",
            "PHONEPE" to "PhonePe",
            "GPAY" to "Google Pay",
            "GOOGLE" to "Google Pay",
            "AMAZON" to "Amazon Pay"
        )
        
        for ((key, value) in bankMap) {
            if (senderUpper.contains(key)) {
                return value
            }
        }
        
        // Check body for explicit bank mentions
        for ((key, value) in bankMap) {
            if (bodyUpper.contains("$key BANK") || bodyUpper.contains(value.uppercase())) {
                return value
            }
        }
        
        return null
    }

    /**
     * Extract account or card last 4 digits.
     * Patterns: XX1234, *2236, ending 4933, A/C 030, Card 0140, etc.
     * Returns: "CARD:1234" for credit cards, "1234" for accounts
     */
    fun extractAccountLast4(body: String): String? {
        val isCard = body.contains("card", ignoreCase = true)
        
        val patterns = listOf(
            Regex("(?i)card\\s*(?:no\\.?)?\\s*(?:ending|\\*+)?\\s*XX?(\\d{3,4})"),
            Regex("(?i)a/?c\\s*(?:no\\.?)?\\s*(?:ending|\\*+)?\\s*XX?(\\d{3,4})"),
            Regex("(?i)a/?c\\s*\\*+(\\d{3,4})"),
            Regex("(?i)account\\s*(?:ending|\\*+)?\\s*XX?(\\d{3,4})"),
            Regex("XX(\\d{3,4})"),
            Regex("\\*+(\\d{3,4})")
        )
        
        for (pattern in patterns) {
            val match = pattern.find(body)
            if (match != null && match.groupValues.size > 1) {
                val digits = match.groupValues[1]
                return if (isCard) "CARD:$digits" else digits
            }
        }
        return null
    }

    /**
     * Extract counterparty name (merchant, person, etc.).
     * Handles different patterns based on transaction type.
     */
    fun extractCounterparty(body: String, type: TransactionType?): String? {
        // First, remove the "Not you? SMS BLOCK..." line to avoid extracting phone numbers from it
        val cleanedBody = body.replace(Regex("(?i)not you\\?.*?\\d{10}.*"), "")
            .replace(Regex("(?i)sms block.*?\\d{10}.*"), "")
        
        val patterns = when (type) {
            TransactionType.DEBIT -> listOf(
                // "To NAME" pattern - must start with letter
                Regex("(?i)(?:to|paid to)\\s+([A-Z][A-Za-z\\s]+?)(?:\\s+on|\\s+ref|\\s+upi|\\.|$)", RegexOption.IGNORE_CASE),
                // "at MERCHANT" pattern
                Regex("(?i)at\\s+([A-Z][A-Za-z\\s]+?)(?:\\s+on|\\s+ref|\\.|$)", RegexOption.IGNORE_CASE),
                // After amount, before "on date"
                Regex("(?i)(?:rs\\.?|inr)\\s*[\\d,]+(?:\\.\\d{1,2})?\\s+(?:to|at)?\\s*([A-Z][A-Za-z\\s]+?)(?:\\s+on|\\s+ref|\\.)", RegexOption.IGNORE_CASE)
            )
            TransactionType.CREDIT -> listOf(
                // "NAME credited" pattern
                Regex("(?i)([A-Z][A-Za-z\\s]+?)\\s+credited", RegexOption.IGNORE_CASE),
                // "from NAME" pattern
                Regex("(?i)from\\s+([A-Z][A-Za-z\\s]+?)(?:\\s+on|\\s+ref|\\.|$)", RegexOption.IGNORE_CASE),
                // "received from NAME"
                Regex("(?i)received\\s+from\\s+([A-Z][A-Za-z\\s]+?)(?:\\s+on|\\s+ref|\\.)", RegexOption.IGNORE_CASE)
            )
            else -> emptyList()
        }
        
        for (pattern in patterns) {
            val match = pattern.find(cleanedBody)
            if (match != null && match.groupValues.size > 1) {
                val name = match.groupValues[1].trim()
                
                // Validate the extracted name
                if (isValidCounterpartyName(name)) {
                    return normalizeCounterpartyName(name)
                }
            }
        }
        
        return null
    }

    /**
     * Detect transaction channel from SMS content.
     */
    fun extractChannel(body: String): String {
        val lowerBody = body.lowercase()
        
        return when {
            lowerBody.contains("upi") || lowerBody.contains("upi:") -> "UPI"
            lowerBody.contains("card") || lowerBody.contains("credit card") || 
            lowerBody.contains("debit card") -> "CARD"
            lowerBody.contains("neft") || lowerBody.contains("imps") || 
            lowerBody.contains("rtgs") -> "NET_BANKING"
            lowerBody.contains("wallet") || lowerBody.contains("paytm") || 
            lowerBody.contains("phonepe") || lowerBody.contains("gpay") -> "WALLET"
            else -> "BANK_TRANSFER"
        }
    }

    /**
     * Extract reference ID from SMS.
     * Supports: UPI Ref, Ref No, Auth Code, etc.
     */
    fun extractReferenceId(body: String): String? {
        val patterns = listOf(
            Regex("(?i)upi\\s*(?:ref|id|txn)?\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE),
            Regex("(?i)ref\\s*(?:no|id|num)?\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE),
            Regex("(?i)txn\\s*(?:id|ref)?\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE),
            Regex("(?i)auth\\s*code\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE),
            Regex("(?i)rrn\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE),
            Regex("(?i)info\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE)
        )
        
        for (pattern in patterns) {
            val match = pattern.find(body)
            if (match != null && match.groupValues.size > 1) {
                val refId = match.groupValues[1]
                // Must be at least 6 characters to be valid
                if (refId.length >= 6) {
                    return refId
                }
            }
        }
        return null
    }

    /**
     * Parse transaction date from SMS body.
     * Supports formats: dd-MMM-yy, dd/MM/yy, dd-MM-yy HH:mm:ss
     * Returns timestamp in milliseconds.
     */
    fun parseTransactionDate(body: String, fallbackTimestamp: Long): Long {
        val datePatterns = listOf(
            // 21-Nov-25 or 21-Nov-2025
            Pair(Regex("(\\d{1,2})-(\\w{3})-(\\d{2,4})"), "dd-MMM-yy"),
            // 19/11/25 or 19/11/2025
            Pair(Regex("(\\d{1,2})/(\\d{1,2})/(\\d{2,4})"), "dd/MM/yy"),
            // 20-09-25 20:17:23
            Pair(Regex("(\\d{2}-\\d{2}-\\d{2})\\s+(\\d{2}:\\d{2}:\\d{2})"), "dd-MM-yy HH:mm:ss"),
            // on 21-Nov-25
            Pair(Regex("(?i)on\\s+(\\d{1,2}-\\w{3}-\\d{2,4})"), "dd-MMM-yy")
        )
        
        for ((pattern, format) in datePatterns) {
            val match = pattern.find(body)
            if (match != null) {
                try {
                    val dateStr = match.value.replace("on ", "").trim()
                    val sdf = SimpleDateFormat(format, Locale.ENGLISH)
                    sdf.isLenient = true
                    val date = sdf.parse(dateStr)
                    if (date != null) {
                        return date.time
                    }
                } catch (e: Exception) {
                    // Continue to next pattern
                }
            }
        }
        
        return fallbackTimestamp
    }

    /**
     * Extract bank code from sender for logo mapping.
     */
    fun extractBankCode(sender: String): String? {
        val senderUpper = sender.uppercase()
        return when {
            senderUpper.contains("HDFC") -> "HDFC"
            senderUpper.contains("ICICI") -> "ICICI"
            senderUpper.contains("SBI") -> "SBI"
            senderUpper.contains("AXIS") -> "AXIS"
            senderUpper.contains("KOTAK") -> "KOTAK"
            senderUpper.contains("PAYTM") -> "PAYTM"
            senderUpper.contains("PHONEPE") -> "PHONEPE"
            senderUpper.contains("GPAY") || senderUpper.contains("GOOGLE") -> "GPAY"
            senderUpper.contains("AMAZON") -> "AMAZON"
            else -> null
        }
    }

    // Helper functions

    /**
     * Validate if a name is a legitimate counterparty (not a phone number or short code).
     */
    private fun isValidCounterpartyName(name: String): Boolean {
        // Must be at least 3 characters
        if (name.length < 3) return false
        
        // Filter out generic terms
        if (isGenericTerm(name)) return false
        
        // Filter out pure numeric strings (phone numbers, short codes)
        // Examples to reject: "9215676766", "98765", "1234567890"
        val digitsOnly = name.replace(Regex("[^0-9]"), "")
        if (digitsOnly.length >= 8) {
            // If 80%+ of the string is digits, it's likely a phone number
            val digitRatio = digitsOnly.length.toDouble() / name.length
            if (digitRatio > 0.8) return false
        }
        
        // Filter out SMS BLOCK patterns
        if (name.contains("SMS", ignoreCase = true) && name.contains("BLOCK", ignoreCase = true)) {
            return false
        }
        
        // Must contain at least one letter
        if (!name.any { it.isLetter() }) return false
        
        return true
    }

    private fun isGenericTerm(name: String): Boolean {
        val genericTerms = listOf(
            "transaction", "payment", "transfer", "account", "bank",
            "info", "ref", "bal", "avl", "limit"
        )
        val lowerName = name.lowercase()
        return genericTerms.any { lowerName.contains(it) }
    }

    /**
     * Format account label as "BankName LastDigits".
     * Example: "ICICI 030", "HDFC 2236"
     */
    fun formatAccountLabel(bankName: String, last4: String?): String {
        if (last4 == null) return bankName
        
        // Check if it's a credit card (format: "CARD:1234")
        return if (last4.startsWith("CARD:")) {
            val digits = last4.substringAfter("CARD:")
            "$bankName CREDIT $digits"
        } else {
            "$bankName $last4"
        }
    }
    
    /**
     * Extract merchant name from "At MERCHANT" pattern in credit card SMS
     */
    fun extractMerchantFromCard(body: String): String? {
        // Pattern: "At 447 C On" or "At RELIANCE RETAIL LIMITE On" (case-insensitive)
        val pattern = Regex("\\s+[Aa]t\\s+([A-Za-z0-9\\s]+?)\\s+[Oo]n\\s+")
        val match = pattern.find(body)
        return match?.groupValues?.get(1)?.trim()
    }

    private fun normalizeCounterpartyName(name: String): String {
        return name
            .trim()
            .replace(Regex("\\s+"), " ") // Multiple spaces to single
            .split(" ")
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { it.uppercase() }
            }
            .take(50) // Limit length
    }
}
