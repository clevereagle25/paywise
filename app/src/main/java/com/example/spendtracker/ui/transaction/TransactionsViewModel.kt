package com.example.spendtracker.ui.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    // Filter state
    private val _filterType = MutableStateFlow<TransactionType?>(null)
    val filterType: StateFlow<TransactionType?> = _filterType.asStateFlow()

    // All transactions from repository
    private val allTransactions = repository.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered transactions based on selected type
    val transactions: StateFlow<List<Transaction>> = combine(
        allTransactions,
        _filterType
    ) { transactions, filter ->
        when (filter) {
            TransactionType.CREDIT -> transactions.filter { it.type == TransactionType.CREDIT }
            TransactionType.DEBIT -> transactions.filter { it.type == TransactionType.DEBIT }
            null -> transactions // Show all
            else -> transactions
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(type: TransactionType?) {
        _filterType.value = type
    }
}
