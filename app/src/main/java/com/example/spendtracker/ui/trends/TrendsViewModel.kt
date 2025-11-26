package com.example.spendtracker.ui.trends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendtracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class TrendsViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _selectedMode = MutableStateFlow(TrendMode.MONTH)
    val selectedMode: StateFlow<TrendMode> = _selectedMode.asStateFlow()

    private val _selectedBucket = MutableStateFlow<TrendBucket?>(null)
    val selectedBucket: StateFlow<TrendBucket?> = _selectedBucket.asStateFlow()

    val buckets: StateFlow<List<TrendBucket>> = _selectedMode
        .flatMapLatest { mode ->
            when (mode) {
                TrendMode.DAY -> repository.getDailySummary(30).map { list ->
                    list.map { TrendBucket(it.day, it.income, it.expense) }
                }
                TrendMode.WEEK -> repository.getWeeklySummary(12).map { list ->
                    list.map { TrendBucket(it.week, it.income, it.expense) }
                }
                TrendMode.MONTH -> repository.getMonthlySummary(12).map { list ->
                    list.map { TrendBucket(it.month, it.income, it.expense) }
                }
                TrendMode.QUARTER -> repository.getMonthlySummary(24).map { list ->
                    // Simple quarter aggregation: Group by (Month / 3)
                    // Note: This is a simplification. Ideally, we'd parse the date.
                    // For now, let's just pass monthly data but labeled as quarters for demonstration if needed,
                    // or implement proper aggregation.
                    // Let's implement a basic aggregation assuming YYYY-MM format.
                    list.groupBy { 
                        val parts = it.month.split("-")
                        if (parts.size == 2) {
                            val year = parts[0]
                            val month = parts[1].toIntOrNull() ?: 1
                            val quarter = (month - 1) / 3 + 1
                            "$year-Q$quarter"
                        } else {
                            it.month
                        }
                    }.map { (quarter, summaries) ->
                        TrendBucket(
                            label = quarter,
                            income = summaries.sumOf { it.income },
                            expense = summaries.sumOf { it.expense }
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Auto-select the first bucket (most recent) when buckets change
    init {
        buckets
            .onEach { list ->
                if (list.isNotEmpty() && _selectedBucket.value == null) {
                    _selectedBucket.value = list.first()
                }
            }
            .launchIn(viewModelScope)
    }

    fun setMode(mode: TrendMode) {
        _selectedMode.value = mode
        _selectedBucket.value = null // Reset selection to trigger auto-select
    }

    fun selectBucket(bucket: TrendBucket) {
        _selectedBucket.value = bucket
    }
}

enum class TrendMode {
    DAY, WEEK, MONTH, QUARTER
}

data class TrendBucket(
    val label: String,
    val income: Double,
    val expense: Double
)
