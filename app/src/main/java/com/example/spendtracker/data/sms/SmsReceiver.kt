package com.example.spendtracker.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: com.example.spendtracker.domain.repository.TransactionRepository

    // PIPELINE STEP 1: Receive SMS from Android system
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            messages?.forEach { sms ->
                val sender = sms.displayOriginatingAddress
                val messageBody = sms.displayMessageBody
                val timestamp = sms.timestampMillis
                
                Log.d("SmsReceiver", "PIPELINE START: Received SMS from $sender at $timestamp")
                Log.d("SmsReceiver", "SMS Body: $messageBody")

                // PIPELINE STEP 1 → 2: Pass to Repository for parsing and DB insertion
                // Process in background
                CoroutineScope(Dispatchers.IO).launch {
                    repository.ingestSms(sender, messageBody, timestamp)
                }
            }
        }
    }
}
