package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spendtracker.data.local.entity.SmsPatternEntity

@Dao
interface SmsPatternDao {
    @Query("SELECT * FROM sms_patterns")
    suspend fun getAllPatterns(): List<SmsPatternEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPattern(pattern: SmsPatternEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(patterns: List<SmsPatternEntity>)
}
