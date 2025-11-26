package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spendtracker.data.local.entity.NetworthAssetEntity
import com.example.spendtracker.data.local.entity.NetworthLiabilityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NetworthDao {
    // Assets
    @Query("SELECT * FROM networth_assets ORDER BY updatedAt DESC")
    fun getAssetsFlow(): Flow<List<NetworthAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(asset: NetworthAssetEntity)

    @Delete
    suspend fun deleteAsset(asset: NetworthAssetEntity)

    // Liabilities
    @Query("SELECT * FROM networth_liabilities ORDER BY updatedAt DESC")
    fun getLiabilitiesFlow(): Flow<List<NetworthLiabilityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiability(liability: NetworthLiabilityEntity)

    @Delete
    suspend fun deleteLiability(liability: NetworthLiabilityEntity)
}
