package com.example.spendtracker.ui.transaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class VisitHistoryViewModel @Inject constructor(
    private val repository: TransactionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val counterpartyName: String = checkNotNull(savedStateHandle["counterparty"])
    private val typeString: String = checkNotNull(savedStateHandle["type"])
    
    val type: TransactionType = when (typeString.uppercase()) {
        "CREDIT" -> TransactionType.CREDIT
        "DEBIT" -> TransactionType.DEBIT
        else -> TransactionType.DEBIT
    }

    // Get all transactions for this counterparty and type
    val transactions: StateFlow<List<Transaction>> = repository
        .getTransactionsForCounterparty(counterpartyName, type)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Compute total amount
    val totalAmount: StateFlow<Double> = transactions.map { txList ->
        txList.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Visit count (number of transactions)
    val visitCount: StateFlow<Int> = transactions.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Title based on type
    val screenTitle: StateFlow<String> = transactions.map {
        when (type) {
            TransactionType.CREDIT -> "Payments from $counterpartyName"
            TransactionType.DEBIT -> "Payments to $counterpartyName"
            else -> counterpartyName
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), counterpartyName)

    fun getCounterpartyName(): String = counterpartyName
}
