package com.example.spendtracker.ui.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.spendtracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Date

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    // Current transaction being edited (null for new transaction)
    private val _transaction = MutableStateFlow<Transaction?>(null)
    val transaction: StateFlow<Transaction?> = _transaction.asStateFlow()

    // Load existing transaction for editing
    // NAVIGATION: Called when transactionId is passed via nav arguments
    fun loadTransaction(transactionId: Long) {
        viewModelScope.launch {
            // Get all transactions and find the one we need
            repository.getAllTransactions().collect { transactions ->
                _transaction.value = transactions.find { it.id == transactionId }
            }
        }
    }

    // Add new transaction
    fun addTransaction(
        amount: Double,
        merchant: String,
        type: TransactionType,
        categoryId: Long?,
        accountId: Long?,
        note: String,
        date: Long
    ) {
        viewModelScope.launch {
            repository.addTransaction(
                Transaction(
                    accountId = accountId,
                    categoryId = categoryId,
                    amount = amount,
                    type = type,
                    merchant = merchant,
                    timestamp = Date(date),
                    source = TransactionSource.MANUAL,
                    status = TransactionStatus.CONFIRMED,
                    note = note
                )
            )
        }
    }

    // Update existing transaction
    fun updateTransaction(
        transactionId: Long,
        amount: Double,
        merchant: String,
        type: TransactionType,
        categoryId: Long?,
        accountId: Long?,
        note: String,
        date: Long
    ) {
        viewModelScope.launch {
            val existingTransaction = _transaction.value
            if (existingTransaction != null) {
                repository.updateTransaction(
                    existingTransaction.copy(
                        amount = amount,
                        merchant = merchant,
                        type = type,
                        categoryId = categoryId,
                        accountId = accountId,
                        note = note,
                        timestamp = Date(date)
                    )
                )
            }
        }
    }
}
