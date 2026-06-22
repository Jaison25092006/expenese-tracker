package com.example.personalexpensetracker.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.personalexpensetracker.data.local.entity.Category
import com.example.personalexpensetracker.data.local.entity.TransactionWithCategory
import com.example.personalexpensetracker.data.model.TransactionType
import com.example.personalexpensetracker.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryUiState(
    val transactions: List<TransactionWithCategory> = emptyList(),
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedCategory: Category? = null,
    val selectedStartDate: Long? = null,
    val selectedEndDate: Long? = null,
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedType = MutableStateFlow<TransactionType?>(null)
    private val _selectedCategory = MutableStateFlow<Category?>(null)
    private val _selectedDateRange = MutableStateFlow<Pair<Long, Long>?>(null)

    val categories: StateFlow<List<Category>> = repository.allCategories

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.allTransactions,
        _searchQuery,
        _selectedType,
        _selectedCategory,
        _selectedDateRange
    ) { all, query, type, category, dateRange ->
        val filtered = all.filter { tx ->
            val matchesQuery = query.isBlank() || tx.transaction.title.contains(query, ignoreCase = true) ||
                tx.transaction.note.contains(query, ignoreCase = true)
            val matchesType = type == null || tx.transaction.transactionType == type
            val matchesCategory = category == null || tx.category.id == category.id
            val matchesDate = dateRange == null || 
                (tx.transaction.date >= dateRange.first && tx.transaction.date <= dateRange.second)
            
            matchesQuery && matchesType && matchesCategory && matchesDate
        }
        HistoryUiState(
            transactions = filtered,
            searchQuery = query,
            selectedType = type,
            selectedCategory = category,
            selectedStartDate = dateRange?.first,
            selectedEndDate = dateRange?.second,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onTypeFilterChange(type: TransactionType?) {
        _selectedType.value = type
    }

    fun onCategoryFilterChange(category: Category?) {
        _selectedCategory.value = category
    }

    fun onDateRangeChange(startDate: Long?, endDate: Long?) {
        if (startDate != null && endDate != null) {
            // Ensure full day boundary for end date (23:59:59)
            val cal = java.util.Calendar.getInstance().apply {
                timeInMillis = endDate
                set(java.util.Calendar.HOUR_OF_DAY, 23)
                set(java.util.Calendar.MINUTE, 59)
                set(java.util.Calendar.SECOND, 59)
                set(java.util.Calendar.MILLISECOND, 999)
            }
            _selectedDateRange.value = Pair(startDate, cal.timeInMillis)
        } else {
            _selectedDateRange.value = null
        }
    }

    fun deleteTransaction(transaction: TransactionWithCategory) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction.transaction)
        }
    }
}
