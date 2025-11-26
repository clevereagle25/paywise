package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.spendtracker.data.local.entity.TransactionEntity
import com.example.spendtracker.data.local.entity.TransactionStatus
import com.example.spendtracker.data.local.entity.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE status = :status ORDER BY timestamp DESC")
    fun getTransactionsByStatus(status: TransactionStatus): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE accountId = :accountId ORDER BY timestamp DESC")
    fun getTransactionsForAccount(accountId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE smsId = :smsId LIMIT 1")
    suspend fun getTransactionBySmsId(smsId: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    fun getTransactionById(id: Long): Flow<TransactionEntity?>

    @Query("SELECT COUNT(*) FROM transactions WHERE amount = :amount AND type = :type AND abs(timestamp - :timestamp) < 300000")
    suspend fun countExistingTransaction(amount: Double, type: TransactionType, timestamp: Long): Int

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = :type AND status = 'CONFIRMED'")
    fun getTotalAmountByType(type: TransactionType): Flow<Double>

    @Query("""
        SELECT 
            date(timestamp / 1000, 'unixepoch', 'localtime') AS day,
            SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE 0 END) AS income,
            SUM(CASE WHEN type = 'DEBIT' THEN amount ELSE 0 END) AS expense
        FROM transactions
        GROUP BY day
        ORDER BY day DESC
        LIMIT :days
    """)
    fun getDailySummary(days: Int = 30): Flow<List<DailySummary>>

    @Query("""
        SELECT 
            strftime('%Y-%W', timestamp / 1000, 'unixepoch', 'localtime') AS week,
            SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE 0 END) AS income,
            SUM(CASE WHEN type = 'DEBIT' THEN amount ELSE 0 END) AS expense
        FROM transactions
        GROUP BY week
        ORDER BY week DESC
        LIMIT :weeks
    """)
    fun getWeeklySummary(weeks: Int = 12): Flow<List<WeeklySummary>>

    @Query("""
        SELECT 
            strftime('%Y-%m', timestamp / 1000, 'unixepoch', 'localtime') AS month,
            SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE 0 END) AS income,
            SUM(CASE WHEN type = 'DEBIT' THEN amount ELSE 0 END) AS expense
        FROM transactions
        GROUP BY month
        ORDER BY month DESC
        LIMIT :months
    """)
    fun getMonthlySummary(months: Int = 12): Flow<List<MonthlySummary>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("SELECT COUNT(*) FROM transactions WHERE merchant = :merchant AND timestamp <= :timestamp")
    suspend fun getVisitNumberForCounterparty(merchant: String, timestamp: Long): Int

    @Query("UPDATE transactions SET note = :note WHERE id = :transactionId")
    suspend fun updateNote(transactionId: Long, note: String)

    @Query("SELECT * FROM transactions WHERE merchant = :merchant AND id != :currentId ORDER BY timestamp DESC LIMIT 10")
    fun getPreviousTransactionsForMerchant(merchant: String, currentId: Long): Flow<List<TransactionEntity>>

    @androidx.room.RewriteQueriesToDropUnusedColumns
    @Query("SELECT * FROM tags INNER JOIN transaction_tag_cross_ref ON tags.id = transaction_tag_cross_ref.tagId WHERE transaction_tag_cross_ref.transactionId = :transactionId")
    fun getTagsForTransaction(transactionId: Long): Flow<List<com.example.spendtracker.data.local.entity.TagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: com.example.spendtracker.data.local.entity.TagEntity): Long

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getTagByName(name: String): com.example.spendtracker.data.local.entity.TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransactionTagCrossRef(crossRef: com.example.spendtracker.data.local.entity.TransactionTagCrossRef)

    @Delete
    suspend fun deleteTransactionTagCrossRef(crossRef: com.example.spendtracker.data.local.entity.TransactionTagCrossRef)

    @Query("SELECT * FROM tags")
    fun getAllTags(): Flow<List<com.example.spendtracker.data.local.entity.TagEntity>>
    
    // Monthly totals for dashboard
    @Query("""
        SELECT COALESCE(SUM(amount), 0.0) FROM transactions
        WHERE type = 'DEBIT' 
        AND status = 'CONFIRMED'
        AND strftime('%Y-%m', timestamp/1000, 'unixepoch', 'localtime') = :month
    """)
    fun getMonthlyExpense(month: String): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(amount), 0.0) FROM transactions
        WHERE type = 'CREDIT' 
        AND status = 'CONFIRMED'
        AND strftime('%Y-%m', timestamp/1000, 'unixepoch', 'localtime') = :month
    """)
    fun getMonthlyIncome(month: String): Flow<Double>
    
    // Visit count for counterparty
    @Query("""
        SELECT COUNT(*) FROM transactions
        WHERE counterpartyName = :counterparty
          AND type = :type
          AND status = 'CONFIRMED'
    """)
    suspend fun getVisitCountForCounterparty(
        counterparty: String,
        type: TransactionType
    ): Int
    
    // Get all transactions for a specific counterparty
    @Query("""
        SELECT * FROM transactions
        WHERE counterpartyName = :counterparty
          AND type = :type
          AND status = 'CONFIRMED'
        ORDER BY timestamp DESC
    """)
    fun getTransactionsForCounterparty(
        counterparty: String,
        type: TransactionType
    ): Flow<List<TransactionEntity>>
    
    // Deduplication queries
    
    /**
     * Find duplicate transaction by reference ID, amount, and date.
     * Used for primary deduplication.
     */
    @Query("""
        SELECT * FROM transactions 
        WHERE referenceId = :refId 
          AND ABS(amount - :amount) < 0.01
          AND timestamp BETWEEN :startOfDay AND :endOfDay
          AND status = 'CONFIRMED'
        LIMIT 1
    """)
    suspend fun findDuplicateByReference(
        refId: String,
        amount: Double,
        startOfDay: Long,
        endOfDay: Long
    ): TransactionEntity?

    /**
     * Find duplicate transaction by bank code, account last 4, amount, and time window.
     * Used as fallback when reference ID is not available.
     */
    @Query("""
        SELECT * FROM transactions 
        WHERE bankCodeOrShortName = :bankCode
          AND accountLast4 = :last4
          AND ABS(amount - :amount) < 0.01
          AND ABS(timestamp - :timestamp) < :timeWindowMs
          AND status = 'CONFIRMED'
        LIMIT 1
    """)
    suspend fun findDuplicateByBankAndTime(
        bankCode: String?,
        last4: String?,
        amount: Double,
        timestamp: Long,
        timeWindowMs: Long = 300000 // 5 minutes
    ): TransactionEntity?
    
    @Query("UPDATE transactions SET type = :type WHERE id = :transactionId")
    suspend fun updateTransactionType(transactionId: Long, type: TransactionType)
}

data class DailySummary(
    val day: String,           // e.g. "2025-11-20"
    val income: Double,
    val expense: Double
)

data class WeeklySummary(
    val week: String,          // e.g. "2025-47"
    val income: Double,
    val expense: Double
)

data class MonthlySummary(
    val month: String,         // e.g. "2025-11"
    val income: Double,
    val expense: Double
)
