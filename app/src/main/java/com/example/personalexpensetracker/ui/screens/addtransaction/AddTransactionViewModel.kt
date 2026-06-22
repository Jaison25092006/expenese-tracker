package com.example.personalexpensetracker.ui.screens.addtransaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.personalexpensetracker.data.local.entity.Category
import com.example.personalexpensetracker.data.local.entity.Transaction
import com.example.personalexpensetracker.data.model.TransactionType
import com.example.personalexpensetracker.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddTransactionUiState(
    val title: String = "",
    val amount: String = "",
    val selectedCategory: Category? = null,
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val selectedDate: Long = System.currentTimeMillis(),
    val note: String = "",
    val titleError: String? = null,
    val amountError: String? = null,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val isEditing: Boolean = false
)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddTransactionUiState())
    val uiState: StateFlow<AddTransactionUiState> = _uiState.asStateFlow()

    private var editingTransactionId: Long? = null

    // Expose all categories from repository for real-time updates
    val categories: StateFlow<List<Category>> = repository.allCategories

    init {
        // Automatically select the first category once categories are loaded
        viewModelScope.launch {
            categories.collect { categoryList ->
                if (categoryList.isNotEmpty() && _uiState.value.selectedCategory == null) {
                    val defaultCat = categoryList.find { it.name.contains("Other", ignoreCase = true) }
                        ?: categoryList.first()
                    _uiState.value = _uiState.value.copy(selectedCategory = defaultCat)
                }
            }
        }
    }

    fun loadTransaction(id: Long) {
        viewModelScope.launch {
            repository.getTransactionById(id)?.let { relation ->
                val tx = relation.transaction
                val cat = relation.category
                editingTransactionId = id
                _uiState.value = AddTransactionUiState(
                    title = tx.title,
                    amount = tx.amount.toString(),
                    selectedCategory = cat,
                    selectedType = tx.transactionType,
                    selectedDate = tx.date,
                    note = tx.note,
                    isEditing = true
                )
            }
        }
    }

    fun onTitleChange(title: String) {
        _uiState.value = _uiState.value.copy(title = title, titleError = null)
    }

    fun onAmountChange(amount: String) {
        if (amount.isEmpty() || amount.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
            _uiState.value = _uiState.value.copy(amount = amount, amountError = null)
        }
    }

    fun onCategoryChange(category: Category) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
    }

    fun onTypeChange(type: TransactionType) {
        _uiState.value = _uiState.value.copy(selectedType = type)
    }

    fun onDateChange(date: Long) {
        _uiState.value = _uiState.value.copy(selectedDate = date)
    }

    fun onNoteChange(note: String) {
        _uiState.value = _uiState.value.copy(note = note)
    }

    fun saveTransaction() {
        val state = _uiState.value
        var hasError = false

        if (state.title.isBlank()) {
            _uiState.value = _uiState.value.copy(titleError = "Title cannot be empty")
            hasError = true
        }

        val amount = state.amount.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            _uiState.value = _uiState.value.copy(amountError = "Enter a valid amount")
            hasError = true
        }

        val selectedCategory = state.selectedCategory
        if (selectedCategory == null) {
            hasError = true
        }

        if (hasError) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            try {
                if (state.isEditing && editingTransactionId != null) {
                    val updated = Transaction(
                        id = editingTransactionId!!,
                        title = state.title.trim(),
                        amount = amount!!,
                        categoryId = selectedCategory!!.id,
                        transactionType = state.selectedType,
                        date = state.selectedDate,
                        note = state.note.trim()
                    )
                    repository.updateTransaction(updated)
                } else {
                    val transaction = Transaction(
                        title = state.title.trim(),
                        amount = amount!!,
                        categoryId = selectedCategory!!.id,
                        transactionType = state.selectedType,
                        date = state.selectedDate,
                        note = state.note.trim()
                    )
                    repository.insertTransaction(transaction)
                }
                _uiState.value = _uiState.value.copy(isSaving = false, saveSuccess = true)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isSaving = false)
            }
        }
    }

    fun resetState() {
        editingTransactionId = null
        val currentCategories = categories.value
        val defaultCat = currentCategories.find { it.name.contains("Other", ignoreCase = true) }
            ?: currentCategories.firstOrNull()
        _uiState.value = AddTransactionUiState(selectedCategory = defaultCat)
    }
}
