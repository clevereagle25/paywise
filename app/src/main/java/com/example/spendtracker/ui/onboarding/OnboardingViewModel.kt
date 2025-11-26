package com.example.spendtracker.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendtracker.data.preferences.PreferencesRepository
import com.example.spendtracker.domain.usecase.ImportHistoricalSmsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val smsBackfillUseCase: com.example.spendtracker.domain.usecase.SmsBackfillUseCase,
    private val importHistoricalSmsUseCase: ImportHistoricalSmsUseCase
) : ViewModel() {

    val permissionsGranted = kotlinx.coroutines.flow.MutableStateFlow(false)

    fun onPermissionsGranted() {
        permissionsGranted.value = true
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            // Trigger backfill (it handles the check internally)
            smsBackfillUseCase()
            
            // Mark onboarding as complete
            preferencesRepository.setOnboardingComplete(true)
            preferencesRepository.setHasSeenOnboarding(true)
        }
    }
    
    fun saveName(name: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.updateUserName(name.trim())
            // Do NOT mark onboarding as complete here. 
            // It should only be marked complete on the final step.
            onComplete()
        }
    }
}
