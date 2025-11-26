package com.example.spendtracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.spendtracker.data.local.dao.AccountDao
import com.example.spendtracker.data.local.dao.CategoryDao
import com.example.spendtracker.data.local.dao.SmsPatternDao
import com.example.spendtracker.data.local.dao.TagDao
import com.example.spendtracker.data.local.dao.TransactionDao
import com.example.spendtracker.data.local.dao.NetworthDao
import com.example.spendtracker.data.local.entity.AccountEntity
import com.example.spendtracker.data.local.entity.CategoryEntity
import com.example.spendtracker.data.local.entity.SmsPatternEntity
import com.example.spendtracker.data.local.entity.TagEntity
import com.example.spendtracker.data.local.entity.TransactionEntity
import com.example.spendtracker.data.local.entity.TransactionTagCrossRef
import com.example.spendtracker.data.local.entity.NetworthAssetEntity
import com.example.spendtracker.data.local.entity.NetworthLiabilityEntity

@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        SmsPatternEntity::class,
        CategoryEntity::class,
        TagEntity::class,
        TransactionTagCrossRef::class,
        NetworthAssetEntity::class,
        NetworthLiabilityEntity::class
    ],
    version = 2, // Incrementing version for schema change
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun smsPatternDao(): SmsPatternDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao
    abstract fun networthDao(): NetworthDao
}
