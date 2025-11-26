package com.example.spendtracker.domain.repository

import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionStatus
import kotlinx.coroutines.flow.Flow

import com.example.spendtracker.data.local.dao.DailySummary
import com.example.spendtracker.data.local.dao.MonthlySummary
import com.example.spendtracker.data.local.dao.TagWithCount
import com.example.spendtracker.data.local.entity.AccountEntity

interface TransactionRepository {
    fun getAllTransactions(): Flow<List<Transaction>>
    fun getTransactionsByStatus(status: TransactionStatus): Flow<List<Transaction>>
    fun getTransactionById(id: Long): Flow<Transaction?>
    fun getDailySummary(days: Int = 30): Flow<List<DailySummary>>
    fun getWeeklySummary(weeks: Int = 12): Flow<List<com.example.spendtracker.data.local.dao.WeeklySummary>>
    fun getMonthlySummary(months: Int = 12): Flow<List<MonthlySummary>>
    suspend fun addTransaction(transaction: Transaction): Long
    suspend fun updateTransaction(transaction: Transaction)
    suspend fun deleteTransaction(transaction: Transaction)
    suspend fun ingestSms(sender: String, body: String, timestamp: Long)
    fun observeTotalIncome(): Flow<Double>
    fun observeTotalExpense(): Flow<Double>
    
    // Monthly totals for dashboard
    fun getMonthlyExpense(month: String): Flow<Double>
    fun getMonthlyIncome(month: String): Flow<Double>
    
    // Tags
    fun getMonthlyTagsWithCount(month: String): Flow<List<TagWithCount>>
    
    // Accounts
    fun getAllAccounts(): Flow<List<AccountEntity>>
    
    suspend fun getVisitNumberForCounterparty(merchant: String, timestamp: Long): Int
    suspend fun updateNote(transactionId: Long, note: String)
    fun getTagsForTransaction(transactionId: Long): Flow<List<String>>
    suspend fun addTagToTransaction(transactionId: Long, tagName: String)
    suspend fun removeTagFromTransaction(transactionId: Long, tagName: String)
    suspend fun updateTransactionType(transactionId: Long, type: com.example.spendtracker.domain.model.TransactionType)
    fun getAllTags(): Flow<List<String>>
    fun getPreviousTransactionsForMerchant(merchant: String, currentId: Long): Flow<List<Transaction>>
    fun getAccountById(accountId: Long): Flow<AccountEntity?>
    
    // Counterparty tracking
    suspend fun getVisitCount(counterparty: String, type: com.example.spendtracker.domain.model.TransactionType): Int
    fun getTransactionsForCounterparty(counterparty: String, type: com.example.spendtracker.domain.model.TransactionType): Flow<List<Transaction>>
}
