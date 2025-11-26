package com.example.spendtracker.di

import com.example.spendtracker.domain.repository.TransactionRepository
import com.example.spendtracker.data.repository.TransactionRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindTransactionRepository(
        impl: TransactionRepositoryImpl
    ): TransactionRepository

    @Binds
    abstract fun bindNetworthRepository(
        impl: com.example.spendtracker.data.repository.NetworthRepositoryImpl
    ): com.example.spendtracker.domain.repository.NetworthRepository
}
