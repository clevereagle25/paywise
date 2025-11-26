package com.example.spendtracker.domain.parser

import com.example.spendtracker.domain.model.Transaction
import javax.inject.Inject

class SmsParserEngine @Inject constructor(
    private val hdfcParser: HdfcParserStrategy,
    private val iciciParser: IciciParserStrategy,
    private val sbiParser: SbiParserStrategy,
    private val axisParser: AxisParserStrategy,
    private val upiParser: UpiParserStrategy,
    private val defaultParser: DefaultParserStrategy
) {
    private val strategies = listOf(
        hdfcParser, iciciParser, sbiParser, axisParser, upiParser, defaultParser
    )

    fun parse(sender: String, body: String, timestamp: Long): Transaction? {
        android.util.Log.d("SpendTracker-Engine", "========== SMS PARSING START ==========")
        android.util.Log.d("SpendTracker-Engine", "Sender: $sender")
        android.util.Log.d("SpendTracker-Engine", "Body: ${body.take(150)}...")
        
        // Enhanced filtering - reject non-transaction SMS
        if (!isRealTransactionSms(body)) {
            android.util.Log.d("SpendTracker-Engine", "❌ SMS filtered out (not a real transaction)")
            return null
        }
        
        android.util.Log.d("SpendTracker-Engine", "✅ SMS passed transaction filter")

        // Use existing parser strategies
        for (strategy in strategies) {
            val strategyName = strategy::class.simpleName
            android.util.Log.d("SpendTracker-Engine", "Checking parser: $strategyName")
            
            if (strategy.canParse(sender, body)) {
                android.util.Log.d("SpendTracker-Engine", "✅ $strategyName can parse this SMS")
                val result = strategy.parse(sender, body, timestamp)
                if (result != null) {
                    android.util.Log.d("SpendTracker-Engine", "✅ $strategyName successfully parsed: ${result.type} ₹${result.amount}")
                    return result
                } else {
                    android.util.Log.d("SpendTracker-Engine", "❌ $strategyName returned null")
                }
            } else {
                android.util.Log.d("SpendTracker-Engine", "⏭️  $strategyName cannot parse (sender/body mismatch)")
            }
        }
        
        android.util.Log.d("SpendTracker-Engine", "❌ No parser could handle this SMS")
        return null
    }

    /**
     * Enhanced filtering to detect real money-movement transactions.
     * Returns true only if the SMS represents an actual debit or credit transaction.
     */
    private fun isRealTransactionSms(body: String): Boolean {
        val lowerBody = body.lowercase()
        
        // STEP 1: Explicit ignore patterns - these are NOT transactions
        val ignorePatterns = listOf(
            "bill generated",
            "minimum amount due",
            "minimum due",
            "payment due",
            "due on",
            "due date",
            "reminder",
            "statement is ready",
            "statement generated",
            "e-statement",
            "offer",
            "points earned",
            "reward points",
            "cashback credited to wallet", // wallet credits are not real money
            "promotional",
            "congratulations",
            "upgrade",
            "kyc",
            "otp",
            "verification code",
            "alert:",
            "notification:",
            "will be debited", // future tense
            "will be charged",
            "auto-debit on"
        )
        
        if (ignorePatterns.any { lowerBody.contains(it) }) {
            return false
        }
        
        // STEP 2: Check for real transaction indicators
        val debitPatterns = listOf(
            "debited",
            "spent",
            "payment made",
            "purchase at",
            "sent rs",
            "sent inr",
            "upi-dr",
            "withdrawn",
            "paid to",
            "transfer to",
            "deducted"
        )
        
        val creditPatterns = listOf(
            "credited",
            "received",
            "neft cr",
            "imps cr",
            "upi-cr",
            "deposited",
            "refund",
            "cashback of rs", // actual cashback amount
            "transfer from"
        )
        
        val hasDebitIndicator = debitPatterns.any { lowerBody.contains(it) }
        val hasCreditIndicator = creditPatterns.any { lowerBody.contains(it) }
        
        // STEP 3: Must have amount pattern
        val hasAmount = body.contains(Regex("(?:rs\\.?|inr|₹)\\s*[\\d,]+(?:\\.\\d{1,2})?", RegexOption.IGNORE_CASE))
        
        return (hasDebitIndicator || hasCreditIndicator) && hasAmount
    }
}
