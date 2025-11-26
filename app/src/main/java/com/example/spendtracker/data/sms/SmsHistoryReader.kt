package com.example.spendtracker.data.sms

import android.content.Context
import android.provider.Telephony
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SmsHistoryReader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    data class SmsMessage(
        val sender: String,
        val body: String,
        val timestamp: Long
    )

    suspend fun readRecentSms(months: Int = 6): List<SmsMessage> = withContext(Dispatchers.IO) {
        val messages = mutableListOf<SmsMessage>()
        try {
            val contentResolver = context.contentResolver
            val uri = Telephony.Sms.Inbox.CONTENT_URI
            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )
            
            // Read ALL SMS (no time filter) but filter by sender for performance
            val sortOrder = "${Telephony.Sms.DATE} DESC"

            val cursor = contentResolver.query(uri, projection, null, null, sortOrder)

            cursor?.use {
                val addressIdx = it.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = it.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = it.getColumnIndex(Telephony.Sms.DATE)

                while (it.moveToNext()) {
                    val address = it.getString(addressIdx) ?: continue
                    val body = it.getString(bodyIdx) ?: continue
                    val date = it.getLong(dateIdx)
                    
                    // Filter by likely transaction senders to reduce processing
                    if (isLikelyTransactionSender(address)) {
                        messages.add(SmsMessage(address, body, date))
                    }
                }
            }
            Log.d("SmsHistoryReader", "Read ${messages.size} SMS messages from inbox (filtered by sender)")
        } catch (e: Exception) {
            Log.e("SmsHistoryReader", "Error reading SMS inbox", e)
        }
        return@withContext messages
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
