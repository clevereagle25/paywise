package com.example.spendtracker.domain.usecase

import android.util.Log
import com.example.spendtracker.data.preferences.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SmsBackfillUseCase @Inject constructor(
    private val smsHistoryReader: com.example.spendtracker.data.sms.SmsHistoryReader,
    private val repository: com.example.spendtracker.domain.repository.TransactionRepository,
    private val preferencesRepository: PreferencesRepository
) {
    suspend operator fun invoke() {
        // Check if already imported
        val isImported = preferencesRepository.isSmsHistoryImported.first()
        if (isImported) {
            Log.d("SmsBackfillUseCase", "SMS history already imported. Skipping.")
            return
        }

        Log.d("SmsBackfillUseCase", "Starting SMS backfill...")

        withContext(Dispatchers.IO) {
            try {
                val messages = smsHistoryReader.readRecentSms(6)
                Log.d("SmsBackfillUseCase", "Found ${messages.size} messages to process")

                messages.forEach { msg ->
                    repository.ingestSms(msg.sender, msg.body, msg.timestamp)
                }
                
                preferencesRepository.setSmsHistoryImported(true)
                Log.d("SmsBackfillUseCase", "SMS backfill completed.")
            } catch (e: Exception) {
                Log.e("SmsBackfillUseCase", "Error during SMS backfill", e)
            }
        }
    }
}
