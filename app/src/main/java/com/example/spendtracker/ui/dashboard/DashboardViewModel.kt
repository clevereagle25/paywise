package com.example.spendtracker.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Calendar

import com.example.spendtracker.domain.usecase.SmsBackfillUseCase
import kotlinx.coroutines.launch

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val smsBackfillUseCase: SmsBackfillUseCase,
    private val preferencesRepository: com.example.spendtracker.data.preferences.PreferencesRepository
) : ViewModel() {

    val userName: StateFlow<String> = preferencesRepository.userName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun onSmsPermissionGranted() {
        viewModelScope.launch {
            smsBackfillUseCase()
        }
    }

    // Current month string (e.g., "2025-11")
    private val currentMonth: String
        get() {
            val calendar = Calendar.getInstance()
            val format = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            return format.format(calendar.time)
        }
    
    // Current month name (e.g., "November")
    val currentMonthName: String
        get() {
            val calendar = Calendar.getInstance()
            val format = SimpleDateFormat("MMMM", Locale.getDefault())
            return format.format(calendar.time)
        }

    // PIPELINE STEP 4: Dashboard displays CONFIRMED transactions only
    private val confirmedTransactions = repository.getTransactionsByStatus(TransactionStatus.CONFIRMED)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTransactions: StateFlow<List<Transaction>> = confirmedTransactions
        .map { it.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All-time totals
    val totalIncome: StateFlow<Double> = repository.observeTotalIncome()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalExpense: StateFlow<Double> = repository.observeTotalExpense()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalBalance: StateFlow<Double> = combine(
        totalIncome,
        totalExpense
    ) { income, expense -> income - expense }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Current month totals for circular progress
    val currentMonthExpense: StateFlow<Double> = repository.getMonthlyExpense(currentMonth)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)
    
    val currentMonthIncome: StateFlow<Double> = repository.getMonthlyIncome(currentMonth)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)
    
    // Monthly budget (hardcoded for now, can be from preferences later)
    val monthlyBudget: StateFlow<Double> = flowOf(50000.0)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 50000.0)
    
    // Accounts
    val accounts: StateFlow<List<com.example.spendtracker.data.local.entity.AccountEntity>> = 
        repository.getAllAccounts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    
    // Monthly tags with counts
    val monthlyTags: StateFlow<List<com.example.spendtracker.data.local.dao.TagWithCount>> = 
        repository.getMonthlyTagsWithCount(currentMonth)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dashboard Summaries (keep for compatibility)
    val dailySummary: StateFlow<List<DailySummaryUi>> = repository.getDailySummary()
        .map { summaries ->
            summaries.map {
                DailySummaryUi(
                    day = formatDate(it.day),
                    income = it.income,
                    expense = it.expense
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlySummary: StateFlow<List<MonthlySummaryUi>> = repository.getMonthlySummary()
        .map { summaries ->
            summaries.map {
                MonthlySummaryUi(
                    month = formatMonth(it.month),
                    income = it.income,
                    expense = it.expense
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Helper to format "2025-11-20" -> "Nov 20"
    private fun formatDate(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
            val date = inputFormat.parse(dateString)
            date?.let { outputFormat.format(it) } ?: dateString
        } catch (e: Exception) {
            dateString
        }
    }

    // Helper to format "2025-11" -> "Nov 2025"
    private fun formatMonth(monthString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            val outputFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())
            val date = inputFormat.parse(monthString)
            date?.let { outputFormat.format(it) } ?: monthString
        } catch (e: Exception) {
            monthString
        }
    }
}

data class DailySummaryUi(
    val day: String,
    val income: Double,
    val expense: Double
)

data class MonthlySummaryUi(
    val month: String,
    val income: Double,
    val expense: Double
)
