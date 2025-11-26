package com.example.spendtracker.ui.networth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendtracker.data.local.entity.NetworthAssetEntity
import com.example.spendtracker.data.local.entity.NetworthLiabilityEntity
import com.example.spendtracker.domain.repository.NetworthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NetworthUiState(
    val assets: List<NetworthAssetEntity> = emptyList(),
    val liabilities: List<NetworthLiabilityEntity> = emptyList(),
    val totalAssets: Long = 0L,
    val totalLiabilities: Long = 0L,
    val networth: Long = 0L,
    val projectedSeries: List<Pair<String, Long>> = emptyList(),
    val isLoading: Boolean = false
)

@HiltViewModel
class NetworthViewModel @Inject constructor(
    private val repository: NetworthRepository
) : ViewModel() {

    private val _assets = repository.getAssetsFlow()
    private val _liabilities = repository.getLiabilitiesFlow()

    val uiState: StateFlow<NetworthUiState> = combine(_assets, _liabilities) { assets, liabilities ->
        val totalAssets = assets.sumOf { it.currentValue }
        val totalLiabilities = liabilities.sumOf { it.currentValue }
        val networth = totalAssets - totalLiabilities
        
        // Simple projection: 8% annual growth for 10 years
        val currentYear = java.time.Year.now().value
        val projectedSeries = (0..10).map { yearOffset ->
            val year = currentYear + yearOffset
            val growthFactor = Math.pow(1.08, yearOffset.toDouble())
            val projectedValue = (networth * growthFactor).toLong()
            year.toString() to projectedValue
        }

        NetworthUiState(
            assets = assets,
            liabilities = liabilities,
            totalAssets = totalAssets,
            totalLiabilities = totalLiabilities,
            networth = networth,
            projectedSeries = projectedSeries
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NetworthUiState(isLoading = true)
    )

    fun saveAsset(name: String, category: String, value: Long, id: Long = 0) {
        viewModelScope.launch {
            val asset = NetworthAssetEntity(
                id = id,
                name = name,
                category = category,
                currentValue = value,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.upsertAsset(asset)
        }
    }

    fun saveLiability(name: String, category: String, value: Long, id: Long = 0) {
        viewModelScope.launch {
            val liability = NetworthLiabilityEntity(
                id = id,
                name = name,
                category = category,
                currentValue = value,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.upsertLiability(liability)
        }
    }

    fun deleteAsset(asset: NetworthAssetEntity) {
        viewModelScope.launch {
            repository.deleteAsset(asset)
        }
    }

    fun deleteLiability(liability: NetworthLiabilityEntity) {
        viewModelScope.launch {
            repository.deleteLiability(liability)
        }
    }
}
