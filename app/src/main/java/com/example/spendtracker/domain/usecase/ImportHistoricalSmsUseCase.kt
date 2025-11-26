package com.example.spendtracker.domain.usecase

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import android.util.Log
import com.example.spendtracker.domain.repository.TransactionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case to import historical SMS messages from device inbox.
 * Called once after SMS permission is granted.
 */
class ImportHistoricalSmsUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: TransactionRepository
) {
    
    /**
     * Import all SMS messages from inbox that match bank/UPI sender patterns.
     * Processes them through the same parser engine and inserts into database.
     */
    suspend fun execute(): ImportResult = withContext(Dispatchers.IO) {
        Log.d("ImportHistoricalSms", "Starting historical SMS import...")
        
        var totalProcessed = 0
        var transactionsFound = 0
        var errors = 0
        
        try {
            val uri: Uri = Telephony.Sms.Inbox.CONTENT_URI
            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )
            
            // Query all SMS from inbox
            val cursor: Cursor? = context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC" // Newest first
            )
            
            cursor?.use {
                val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
                val dateIndex = it.getColumnIndex(Telephony.Sms.DATE)
                
                while (it.moveToNext()) {
                    try {
                        val sender = it.getString(addressIndex) ?: continue
                        val body = it.getString(bodyIndex) ?: continue
                        val timestamp = it.getLong(dateIndex)
                        
                        // Filter by sender patterns (banks, UPI apps)
                        if (isLikelyTransactionSender(sender)) {
                            totalProcessed++
                            
                            // Process through repository (same as live SMS)
                            repository.ingestSms(sender, body, timestamp)
                            transactionsFound++
                            
                            if (totalProcessed % 100 == 0) {
                                Log.d("ImportHistoricalSms", "Processed $totalProcessed SMS, found $transactionsFound transactions")
                            }
                        }
                    } catch (e: Exception) {
                        errors++
                        Log.e("ImportHistoricalSms", "Error processing SMS", e)
                    }
                }
            }
            
            Log.d("ImportHistoricalSms", "Import complete: Processed $totalProcessed SMS, found $transactionsFound transactions, $errors errors")
            
            ImportResult(
                totalProcessed = totalProcessed,
                transactionsImported = transactionsFound,
                errors = errors
            )
            
        } catch (e: Exception) {
            Log.e("ImportHistoricalSms", "Fatal error during import", e)
            ImportResult(
                totalProcessed = totalProcessed,
                transactionsImported = transactionsFound,
                errors = errors + 1
            )
        }
    }
    
    /**
     * Check if sender is likely a bank or payment app.
     * This filters out personal messages to reduce processing load.
     */
    private fun isLikelyTransactionSender(sender: String): Boolean {
        val senderUpper = sender.uppercase()
        
        // Bank codes
        val bankPatterns = listOf(
            "HDFC", "ICICI", "SBI", "AXIS", "KOTAK", "PNB", "BOB", "BOI",
            "CANARA", "UNION", "IDBI", "YES", "INDUS", "FEDERAL", "RBL",
            "HSBC", "CITI", "SC", "STANDARD"
        )
        
        // UPI and payment apps
        val upiPatterns = listOf(
            "PAYTM", "PHONEPE", "GPAY", "GOOGLE", "AMAZON", "BHIM",
            "MOBIKWIK", "FREECHARGE", "WHATSAPP"
        )
        
        // Generic transaction indicators
        val genericPatterns = listOf(
            "BANK", "UPI", "NEFT", "IMPS", "RTGS", "PAYMENT"
        )
        
        return bankPatterns.any { senderUpper.contains(it) } ||
               upiPatterns.any { senderUpper.contains(it) } ||
               genericPatterns.any { senderUpper.contains(it) } ||
               sender.startsWith("VM-") || // Common bank prefix
               sender.startsWith("VK-") ||
               sender.startsWith("AD-") ||
               sender.length == 6 && sender.all { it.isLetterOrDigit() } // 6-char alphanumeric codes
    }
}

/**
 * Result of historical SMS import operation.
 */
data class ImportResult(
    val totalProcessed: Int,
    val transactionsImported: Int,
    val errors: Int
)
