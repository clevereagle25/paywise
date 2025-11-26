package com.example.spendtracker.domain.repository

import com.example.spendtracker.data.local.entity.NetworthAssetEntity
import com.example.spendtracker.data.local.entity.NetworthLiabilityEntity
import kotlinx.coroutines.flow.Flow

interface NetworthRepository {
    fun getAssetsFlow(): Flow<List<NetworthAssetEntity>>
    suspend fun upsertAsset(asset: NetworthAssetEntity)
    suspend fun deleteAsset(asset: NetworthAssetEntity)

    fun getLiabilitiesFlow(): Flow<List<NetworthLiabilityEntity>>
    suspend fun upsertLiability(liability: NetworthLiabilityEntity)
    suspend fun deleteLiability(liability: NetworthLiabilityEntity)
}
