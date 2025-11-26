package com.example.spendtracker.ui.transaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val repository: TransactionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val transactionId: Long = checkNotNull(savedStateHandle["transactionId"])

    val transaction: StateFlow<Transaction?> = repository.getTransactionById(transactionId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val tags: StateFlow<List<String>> = repository.getTagsForTransaction(transactionId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Previous transactions to same merchant
    val previousTransactions: StateFlow<List<Transaction>> = transaction
        .flatMapLatest { txn ->
            if (txn != null) {
                repository.getTransactionsForCounterparty(txn.counterpartyName, txn.type)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Account details
    val account: StateFlow<com.example.spendtracker.data.local.entity.AccountEntity?> = transaction
        .flatMapLatest { txn ->
            if (txn?.accountId != null) {
                repository.getAccountById(txn.accountId)
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    
    // Visit count using new counterparty tracking
    private val _visitCount = MutableStateFlow<Int>(0)
    val visitCount: StateFlow<Int> = _visitCount.asStateFlow()
    
    // Visit label with ordinal formatting
    val visitLabel: StateFlow<String> = visitCount.map { count ->
        if (count > 0) formatOrdinal(count) + " visit" else ""
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    
    // Account display name (e.g., "ICICI 030")
    val accountDisplayName: StateFlow<String> = transaction.map { txn ->
        if (txn == null) return@map "Account"
        
        val bank = txn.bankCodeOrShortName
        val last4 = txn.accountLast4
        
        when {
            !bank.isNullOrBlank() && last4.isNotBlank() -> "$bank $last4"
            !bank.isNullOrBlank() -> bank
            last4.isNotBlank() -> "Account $last4"
            else -> txn.accountName
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Account")
    
    // Transaction direction
    val direction: StateFlow<String> = transaction.map { txn ->
        when (txn?.type) {
            com.example.spendtracker.domain.model.TransactionType.CREDIT -> "Income"
            com.example.spendtracker.domain.model.TransactionType.DEBIT -> "Expense"
            else -> "Transfer"
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    init {
        viewModelScope.launch {
            transaction.collect { txn ->
                if (txn != null) {
                    // Use new visit count method with counterpartyName
                    _visitCount.value = repository.getVisitCount(
                        txn.counterpartyName,
                        txn.type
                    )
                }
            }
        }
    }

    fun updateNote(note: String) {
        viewModelScope.launch {
            repository.updateNote(transactionId, note)
        }
    }

    fun addTag(tagName: String) {
        viewModelScope.launch {
            repository.addTagToTransaction(transactionId, tagName)
        }
    }

    fun removeTag(tagName: String) {
        viewModelScope.launch {
            repository.removeTagFromTransaction(transactionId, tagName)
        }
    }
    
    fun updateDirection(newType: com.example.spendtracker.domain.model.TransactionType) {
        viewModelScope.launch {
            repository.updateTransactionType(transactionId, newType)
        }
    }

    private fun formatOrdinal(number: Int): String {
        return when {
            number % 100 in 11..13 -> "${number}th"
            number % 10 == 1 -> "${number}st"
            number % 10 == 2 -> "${number}nd"
            number % 10 == 3 -> "${number}rd"
            else -> "${number}th"
        }
    }
}
