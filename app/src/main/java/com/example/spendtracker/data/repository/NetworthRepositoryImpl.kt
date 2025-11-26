package com.example.spendtracker.data.repository

import com.example.spendtracker.data.local.dao.NetworthDao
import com.example.spendtracker.data.local.entity.NetworthAssetEntity
import com.example.spendtracker.data.local.entity.NetworthLiabilityEntity
import com.example.spendtracker.domain.repository.NetworthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class NetworthRepositoryImpl @Inject constructor(
    private val dao: NetworthDao
) : NetworthRepository {

    override fun getAssetsFlow(): Flow<List<NetworthAssetEntity>> = dao.getAssetsFlow()

    override suspend fun upsertAsset(asset: NetworthAssetEntity) = dao.upsertAsset(asset)

    override suspend fun deleteAsset(asset: NetworthAssetEntity) = dao.deleteAsset(asset)

    override fun getLiabilitiesFlow(): Flow<List<NetworthLiabilityEntity>> = dao.getLiabilitiesFlow()

    override suspend fun upsertLiability(liability: NetworthLiabilityEntity) = dao.upsertLiability(liability)

    override suspend fun deleteLiability(liability: NetworthLiabilityEntity) = dao.deleteLiability(liability)
}
