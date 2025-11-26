package com.example.spendtracker.di

import android.content.Context
import androidx.room.Room
import com.example.spendtracker.data.local.AppDatabase
import com.example.spendtracker.data.local.dao.AccountDao
import com.example.spendtracker.data.local.dao.SmsPatternDao
import com.example.spendtracker.data.local.dao.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "spend_tracker.db"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideAccountDao(database: AppDatabase): AccountDao = database.accountDao()

    @Provides
    fun provideTransactionDao(database: AppDatabase): TransactionDao = database.transactionDao()

    @Provides
    fun provideSmsPatternDao(database: AppDatabase): SmsPatternDao = database.smsPatternDao()
    
    @Provides
    fun provideTagDao(database: AppDatabase): com.example.spendtracker.data.local.dao.TagDao = database.tagDao()

    @Provides
    fun provideNetworthDao(database: AppDatabase): com.example.spendtracker.data.local.dao.NetworthDao = database.networthDao()
}
