package com.example.personalexpensetracker.data.repository

import com.example.personalexpensetracker.data.local.dao.CategoryTotal
import com.example.personalexpensetracker.data.local.entity.Category
import com.example.personalexpensetracker.data.local.entity.Transaction
import com.example.personalexpensetracker.data.local.entity.TransactionWithCategory
import com.example.personalexpensetracker.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface TransactionRepository {
    // StateFlow streams for real-time updates
    val allTransactions: StateFlow<List<TransactionWithCategory>>
    val allCategories: StateFlow<List<Category>>
    val totalBalance: StateFlow<Double>

    // Query methods returning Flow
    fun getTransactionsByDateRange(startDate: Long, endDate: Long): Flow<List<TransactionWithCategory>>
    fun getTransactionsByType(type: TransactionType): Flow<List<TransactionWithCategory>>
    fun getTransactionsByCategory(categoryId: Long): Flow<List<TransactionWithCategory>>
    suspend fun getTransactionById(id: Long): TransactionWithCategory?
    fun getMonthlyExpenseTotal(startDate: Long, endDate: Long): Flow<Double>
    fun getMonthlyIncomeTotal(startDate: Long, endDate: Long): Flow<Double>
    fun getCategoryTotals(startDate: Long, endDate: Long): Flow<List<CategoryTotal>>
    fun getRecentTransactions(limit: Int = 10): Flow<List<TransactionWithCategory>>

    // Transaction modifications
    suspend fun insertTransaction(transaction: Transaction): Long
    suspend fun updateTransaction(transaction: Transaction)
    suspend fun deleteTransaction(transaction: Transaction)
    suspend fun deleteTransactionById(id: Long)

    // Category modifications
    suspend fun insertCategory(category: Category): Long
    suspend fun updateCategory(category: Category)
    suspend fun deleteCategory(category: Category)
    suspend fun deleteCategoryById(id: Long)
}
