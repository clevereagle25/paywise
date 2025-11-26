package com.example.spendtracker.data.repository

import com.example.spendtracker.data.local.dao.TransactionDao
import com.example.spendtracker.data.local.entity.TransactionEntity
import com.example.spendtracker.data.local.entity.TransactionStatus as EntityStatus
import com.example.spendtracker.data.local.entity.TransactionType as EntityType
import com.example.spendtracker.data.local.entity.TransactionSource as EntitySource
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionStatus
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Date
import javax.inject.Inject
import com.example.spendtracker.data.mapper.toEntity

class TransactionRepositoryImpl @Inject constructor(
    private val dao: TransactionDao,
    private val accountDao: com.example.spendtracker.data.local.dao.AccountDao,
    private val tagDao: com.example.spendtracker.data.local.dao.TagDao,
    private val parserEngine: com.example.spendtracker.domain.parser.SmsParserEngine
) : TransactionRepository {

    override fun getAllTransactions(): Flow<List<Transaction>> {
        return dao.getAllTransactions().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getTransactionsByStatus(status: TransactionStatus): Flow<List<Transaction>> {
        return dao.getTransactionsByStatus(EntityStatus.valueOf(status.name)).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getTransactionById(id: Long): Flow<Transaction?> {
        return dao.getTransactionById(id).map { it?.toDomain() }
    }

    override fun getDailySummary(days: Int): Flow<List<com.example.spendtracker.data.local.dao.DailySummary>> {
        return dao.getDailySummary(days)
    }

    override fun getWeeklySummary(weeks: Int): Flow<List<com.example.spendtracker.data.local.dao.WeeklySummary>> {
        return dao.getWeeklySummary(weeks)
    }

    override fun getMonthlySummary(months: Int): Flow<List<com.example.spendtracker.data.local.dao.MonthlySummary>> {
        return dao.getMonthlySummary(months)
    }

    override suspend fun addTransaction(transaction: Transaction): Long {
        return dao.insertTransaction(transaction.toEntity())
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        dao.updateTransaction(transaction.toEntity())
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        dao.deleteTransaction(transaction.toEntity())
    }

    override suspend fun ingestSms(sender: String, body: String, timestamp: Long) {
        android.util.Log.d("SpendTracker-SMS", "Received SMS from $sender: ${body.take(50)}...")
        
        val parsedTransaction = parserEngine.parse(sender, body, timestamp)
        
        if (parsedTransaction == null) {
            android.util.Log.d("SpendTracker-SMS", "SMS filtered out (not a real transaction)")
            return
        }
        
        android.util.Log.d("SpendTracker-SMS", "Parsed transaction: ${parsedTransaction.type} ₹${parsedTransaction.amount} at ${parsedTransaction.merchant}")
        
        // Extract all metadata
        val referenceId = extractReferenceId(body)
        val upiId = extractUpiId(body)
        val last4 = extractLast4Digits(body)
        val bankName = extractBankName(sender)
        val cleanedMerchant = cleanMerchantName(parsedTransaction.merchant)
        
        // Find or create account based on last 4 digits
        val accountId = findOrCreateAccount(sender, last4, bankName)
        
        // Determine counterparty name with fallback priority:
        // 1. Parser provided name (if not Unknown)
        // 2. Cleaned merchant name (if meaningful)
        // 3. UPI ID (if available)
        // 4. Bank + last4 (e.g., "ICICI 030")
        // 5. Fallback: null (will be "Unknown" in domain)
        val counterpartyName = when {
            parsedTransaction.counterpartyName != "Unknown" && parsedTransaction.counterpartyName.isNotBlank() -> parsedTransaction.counterpartyName
            cleanedMerchant.isNotBlank() && !cleanedMerchant.contains("Transaction", ignoreCase = true) -> cleanedMerchant
            upiId != null -> upiId
            bankName.isNotBlank() && last4 != null -> "$bankName $last4"
            else -> null
        }
        
        // Build account display name
        // Prioritize parser's account name if it follows the "Bank Last4" format or if we want to trust it
        val accountName = when {
            parsedTransaction.accountName != "Account" && parsedTransaction.accountName.isNotBlank() -> parsedTransaction.accountName
            bankName.isNotBlank() && last4 != null -> "$bankName $last4"
            bankName.isNotBlank() -> "$bankName Account"
            else -> null
        }
        
        // Extract bank code from sender (e.g., "HDFCBK" -> "HDFC")
        val bankCode = extractBankCode(sender)
        
        // Convert to entity with all metadata and CONFIRMED status
        val entity = parsedTransaction.toEntity().copy(
            status = com.example.spendtracker.data.local.entity.TransactionStatus.CONFIRMED,
            merchant = cleanedMerchant,
            accountId = accountId,
            originalSmsBody = body,
            rawSmsSender = sender,
            referenceId = referenceId,
            
            // New enhanced fields
            counterpartyName = counterpartyName,
            accountName = accountName,
            accountLast4 = last4,
            bankCodeOrShortName = bankCode,
            rawSmsTimestamp = timestamp
        )

        // Enhanced deduplication logic
        val isDuplicate = checkForDuplicate(entity)
        if (isDuplicate) {
            android.util.Log.d("SpendTracker-SMS", "Duplicate transaction skipped: ${entity.type} ₹${entity.amount}")
            return
        }

        // Insert transaction
        dao.insertTransaction(entity)
        android.util.Log.d("SpendTracker-SMS", "Transaction inserted: ${entity.type} ₹${entity.amount} to ${entity.counterpartyName}")
    }
    
    /**
     * Check for duplicate transactions using multiple strategies.
     * 1. Try reference ID + amount + date
     * 2. Fallback to bank code + account last 4 + amount + time window
     */
    private suspend fun checkForDuplicate(entity: com.example.spendtracker.data.local.entity.TransactionEntity): Boolean {
        // Strategy 1: Reference ID deduplication
        entity.referenceId?.let { refId ->
            val calendar = java.util.Calendar.getInstance()
            calendar.timeInMillis = entity.timestamp
            calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
            calendar.set(java.util.Calendar.MINUTE, 0)
            calendar.set(java.util.Calendar.SECOND, 0)
            calendar.set(java.util.Calendar.MILLISECOND, 0)
            val startOfDay = calendar.timeInMillis
            
            calendar.set(java.util.Calendar.HOUR_OF_DAY, 23)
            calendar.set(java.util.Calendar.MINUTE, 59)
            calendar.set(java.util.Calendar.SECOND, 59)
            calendar.set(java.util.Calendar.MILLISECOND, 999)
            val endOfDay = calendar.timeInMillis
            
            val duplicate = dao.findDuplicateByReference(refId, entity.amount, startOfDay, endOfDay)
            if (duplicate != null) {
                android.util.Log.d("SpendTracker-SMS", "Duplicate found by reference ID: $refId")
                return true
            }
        }
        
        // Strategy 2: Bank + Account + Time deduplication
        if (entity.bankCodeOrShortName != null && entity.accountLast4 != null) {
            val duplicate = dao.findDuplicateByBankAndTime(
                entity.bankCodeOrShortName,
                entity.accountLast4,
                entity.amount,
                entity.timestamp,
                300000 // 5 minutes
            )
            if (duplicate != null) {
                android.util.Log.d("SpendTracker-SMS", "Duplicate found by bank+account+time")
                return true
            }
        }
        
        return false
    }

    /**
     * Find existing account by last 4 digits or create a new one.
     * Returns account ID or null if unable to determine.
     */
    private suspend fun findOrCreateAccount(sender: String, last4: String?, bankName: String): Long? {
        if (last4 == null) {
            android.util.Log.d("SpendTracker-SMS", "No last 4 digits found, transaction will be unlinked")
            return null
        }
        
        // Try to find existing account
        val existingAccount = accountDao.findByLast4(last4)
        if (existingAccount != null) {
            android.util.Log.d("SpendTracker-SMS", "Found existing account: ${existingAccount.name} (${existingAccount.last4Digits})")
            return existingAccount.id
        }
        
        // Create new account
        val newAccount = com.example.spendtracker.data.local.entity.AccountEntity(
            name = bankName,
            type = com.example.spendtracker.data.local.entity.AccountType.BANK,
            balance = 0.0,
            last4Digits = last4
        )
        
        val accountId = accountDao.insertAccount(newAccount)
        android.util.Log.d("SpendTracker-SMS", "Created new account: $bankName ($last4) with ID: $accountId")
        return accountId
    }

    /**
     * Extract reference ID from SMS body.
     * Looks for UPI ref, transaction ID, reference number, etc.
     */
    private fun extractReferenceId(body: String): String? {
        // Common patterns for reference IDs
        val patterns = listOf(
            Regex("(?i)upi\\s*(?:ref|id|txn)\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE),
            Regex("(?i)ref\\s*(?:no|id|num)?\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE),
            Regex("(?i)txn\\s*(?:id|ref)?\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE),
            Regex("(?i)transaction\\s*(?:id|ref)?\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE),
            Regex("(?i)rrn\\s*[:#]?\\s*([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE)
        )
        
        for (pattern in patterns) {
            val match = pattern.find(body)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1]
            }
        }
        
        return null
    }

    /**
     * Extract UPI ID/VPA from SMS body.
     * Looks for patterns like user@bank, merchant@paytm, etc.
     */
    private fun extractUpiId(body: String): String? {
        val upiPattern = Regex("([a-zA-Z0-9._-]+@[a-zA-Z0-9]+)")
        val match = upiPattern.find(body)
        return match?.groupValues?.get(1)
    }

    /**
     * Extract last 4 digits of account/card from SMS body.
     * Looks for patterns like "A/c XX1234", "card ending 5678", etc.
     */
    private fun extractLast4Digits(body: String): String? {
        val patterns = listOf(
            Regex("(?i)a/?c\\s*(?:no\\.?)?\\s*(?:ending|\\*+)?\\s*(\\d{4})"),
            Regex("(?i)card\\s*(?:ending|\\*+)?\\s*(\\d{4})"),
            Regex("(?i)account\\s*(?:ending|\\*+)?\\s*(\\d{4})"),
            Regex("XX(\\d{4})"),
            Regex("\\*+(\\d{4})")
        )
        
        for (pattern in patterns) {
            val match = pattern.find(body)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1]
            }
        }
        
        return null
    }

    /**
     * Map SMS sender to bank name.
     */
    private fun extractBankName(sender: String): String {
        val senderUpper = sender.uppercase()
        return when {
            senderUpper.contains("HDFC") -> "HDFC Bank"
            senderUpper.contains("ICICI") -> "ICICI Bank"
            senderUpper.contains("SBI") -> "State Bank of India"
            senderUpper.contains("AXIS") -> "Axis Bank"
            senderUpper.contains("KOTAK") -> "Kotak Mahindra Bank"
            senderUpper.contains("PAYTM") -> "Paytm"
            senderUpper.contains("PHONEPE") -> "PhonePe"
            senderUpper.contains("GPAY") || senderUpper.contains("GOOGLE") -> "Google Pay"
            senderUpper.contains("AMAZON") -> "Amazon Pay"
            else -> sender
        }
    }
    
    /**
     * Extract short bank code from SMS sender for logo mapping.
     * Returns codes like "HDFC", "ICICI", "SBI", etc.
     */
    private fun extractBankCode(sender: String): String? {
        val senderUpper = sender.uppercase()
        return when {
            senderUpper.contains("HDFC") -> "HDFC"
            senderUpper.contains("ICICI") -> "ICICI"
            senderUpper.contains("SBI") -> "SBI"
            senderUpper.contains("AXIS") -> "AXIS"
            senderUpper.contains("KOTAK") -> "KOTAK"
            senderUpper.contains("PAYTM") -> "PAYTM"
            senderUpper.contains("PHONEPE") -> "PHONEPE"
            senderUpper.contains("GPAY") || senderUpper.contains("GOOGLE") -> "GPAY"
            senderUpper.contains("AMAZON") -> "AMAZON"
            else -> null
        }
    }

    /**
     * Clean merchant name by removing extra spaces, special characters, etc.
     */
    private fun cleanMerchantName(merchant: String): String {
        return merchant
            .trim()
            .replace(Regex("\\s+"), " ") // Multiple spaces to single space
            .replace(Regex("[*#]+"), "") // Remove asterisks and hashes
            .take(50) // Limit length
    }

    override fun observeTotalIncome(): Flow<Double> {
        return dao.getTotalAmountByType(com.example.spendtracker.data.local.entity.TransactionType.CREDIT)
    }

    override fun observeTotalExpense(): Flow<Double> {
        return dao.getTotalAmountByType(com.example.spendtracker.data.local.entity.TransactionType.DEBIT)
    }
    
    // Monthly totals for dashboard
    override fun getMonthlyExpense(month: String): Flow<Double> {
        return dao.getMonthlyExpense(month)
    }
    
    override fun getMonthlyIncome(month: String): Flow<Double> {
        return dao.getMonthlyIncome(month)
    }
    
    // Tags
    override fun getMonthlyTagsWithCount(month: String): Flow<List<com.example.spendtracker.data.local.dao.TagWithCount>> {
        return tagDao.getMonthlyTagsWithCount(month)
    }
    
    // Accounts
    override fun getAllAccounts(): Flow<List<com.example.spendtracker.data.local.entity.AccountEntity>> {
        return accountDao.getAllAccounts()
    }

    override suspend fun getVisitNumberForCounterparty(merchant: String, timestamp: Long): Int {
        return dao.getVisitNumberForCounterparty(merchant, timestamp)
    }

    override suspend fun updateNote(transactionId: Long, note: String) {
        dao.updateNote(transactionId, note)
    }

    override fun getTagsForTransaction(transactionId: Long): Flow<List<String>> {
        return dao.getTagsForTransaction(transactionId).map { tags -> tags.map { it.name } }
    }

    override suspend fun addTagToTransaction(transactionId: Long, tagName: String) {
        // Find or create tag
        var tag = dao.getTagByName(tagName)
        if (tag == null) {
            val newTag = com.example.spendtracker.data.local.entity.TagEntity(name = tagName, color = 0xFF000000.toInt())
            val tagId = dao.insertTag(newTag)
            tag = newTag.copy(id = tagId)
        }
        
        dao.insertTransactionTagCrossRef(
            com.example.spendtracker.data.local.entity.TransactionTagCrossRef(transactionId, tag.id)
        )
    }

    override suspend fun removeTagFromTransaction(transactionId: Long, tagName: String) {
        val tag = dao.getTagByName(tagName) ?: return
        dao.deleteTransactionTagCrossRef(
            com.example.spendtracker.data.local.entity.TransactionTagCrossRef(transactionId, tag.id)
        )
    }
    
    override suspend fun updateTransactionType(transactionId: Long, type: com.example.spendtracker.domain.model.TransactionType) {
        dao.updateTransactionType(transactionId, com.example.spendtracker.data.local.entity.TransactionType.valueOf(type.name))
    }

    override fun getAllTags(): Flow<List<String>> {
        return dao.getAllTags().map { tags -> tags.map { it.name } }
    }

    override fun getPreviousTransactionsForMerchant(merchant: String, currentId: Long): Flow<List<Transaction>> {
        return dao.getPreviousTransactionsForMerchant(merchant, currentId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getAccountById(accountId: Long): Flow<com.example.spendtracker.data.local.entity.AccountEntity?> {
        return kotlinx.coroutines.flow.flow {
            emit(accountDao.getAccountById(accountId))
        }
    }
    
    // Counterparty tracking
    override suspend fun getVisitCount(counterparty: String, type: TransactionType): Int {
        return dao.getVisitCountForCounterparty(counterparty, EntityType.valueOf(type.name))
    }
    
    override fun getTransactionsForCounterparty(counterparty: String, type: TransactionType): Flow<List<Transaction>> {
        return dao.getTransactionsForCounterparty(counterparty, EntityType.valueOf(type.name))
            .map { entities -> entities.map { it.toDomain() } }
    }

    private fun TransactionEntity.toDomain(): Transaction {
        return Transaction(
            id = id,
            accountId = accountId,
            categoryId = categoryId,
            amount = amount,
            type = TransactionType.valueOf(type.name),
            merchant = merchant,
            timestamp = Date(timestamp),
            smsId = smsId,
            source = TransactionSource.valueOf(source.name),
            status = TransactionStatus.valueOf(status.name),
            note = note,
            relatedTransactionId = relatedTransactionId,
            cashbackEarned = cashbackEarned,
            originalSmsBody = originalSmsBody,
            rawSmsSender = rawSmsSender,
            referenceId = referenceId,
            counterpartyName = counterpartyName ?: "Unknown",
            accountName = accountName ?: "Account",
            accountLast4 = accountLast4 ?: "",
            bankCodeOrShortName = bankCodeOrShortName,
            rawSmsTimestamp = rawSmsTimestamp,
            channel = channel
        )
    }

    private fun Transaction.toEntity(): TransactionEntity {
        return TransactionEntity(
            id = id,
            accountId = accountId,
            categoryId = categoryId,
            amount = amount,
            type = EntityType.valueOf(type.name),
            merchant = merchant,
            timestamp = timestamp.time,
            smsId = smsId,
            source = EntitySource.valueOf(source.name),
            status = EntityStatus.valueOf(status.name),
            note = note,
            relatedTransactionId = relatedTransactionId,
            cashbackEarned = cashbackEarned,
            originalSmsBody = originalSmsBody,
            rawSmsSender = rawSmsSender,
            referenceId = referenceId,
            counterpartyName = counterpartyName,
            accountName = accountName,
            accountLast4 = accountLast4,
            bankCodeOrShortName = bankCodeOrShortName,
            rawSmsTimestamp = rawSmsTimestamp,
            channel = channel
        )
    }
}
