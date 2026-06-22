package com.example.personalexpensetracker.data.repository

import com.example.personalexpensetracker.data.local.dao.CategoryDao
import com.example.personalexpensetracker.data.local.dao.CategoryTotal
import com.example.personalexpensetracker.data.local.dao.TransactionDao
import com.example.personalexpensetracker.data.local.entity.Category
import com.example.personalexpensetracker.data.local.entity.Transaction
import com.example.personalexpensetracker.data.local.entity.TransactionWithCategory
import com.example.personalexpensetracker.data.model.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao
) : TransactionRepository {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val allTransactions: StateFlow<List<TransactionWithCategory>> =
        transactionDao.getAllTransactions()
            .stateIn(
                scope = repositoryScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    override val allCategories: StateFlow<List<Category>> =
        categoryDao.getAllCategories()
            .stateIn(
                scope = repositoryScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    override val totalBalance: StateFlow<Double> =
        transactionDao.getTotalBalance()
            .stateIn(
                scope = repositoryScope,
                started = SharingStarted.Eagerly,
                initialValue = 0.0
            )

    override fun getTransactionsByDateRange(
        startDate: Long,
        endDate: Long
    ): Flow<List<TransactionWithCategory>> =
        transactionDao.getTransactionsByDateRange(startDate, endDate)

    override fun getTransactionsByType(type: TransactionType): Flow<List<TransactionWithCategory>> =
        transactionDao.getTransactionsByType(type)

    override fun getTransactionsByCategory(categoryId: Long): Flow<List<TransactionWithCategory>> =
        transactionDao.getTransactionsByCategory(categoryId)

    override suspend fun getTransactionById(id: Long): TransactionWithCategory? =
        transactionDao.getTransactionById(id)

    override fun getMonthlyExpenseTotal(startDate: Long, endDate: Long): Flow<Double> =
        transactionDao.getMonthlyExpenseTotal(startDate, endDate)

    override fun getMonthlyIncomeTotal(startDate: Long, endDate: Long): Flow<Double> =
        transactionDao.getMonthlyIncomeTotal(startDate, endDate)

    override fun getCategoryTotals(
        startDate: Long,
        endDate: Long
    ): Flow<List<CategoryTotal>> =
        transactionDao.getCategoryTotals(startDate, endDate)

    override fun getRecentTransactions(limit: Int): Flow<List<TransactionWithCategory>> =
        transactionDao.getRecentTransactions(limit)

    override suspend fun insertTransaction(transaction: Transaction): Long =
        transactionDao.insertTransaction(transaction)

    override suspend fun updateTransaction(transaction: Transaction) =
        transactionDao.updateTransaction(transaction)

    override suspend fun deleteTransaction(transaction: Transaction) =
        transactionDao.deleteTransaction(transaction)

    override suspend fun deleteTransactionById(id: Long) =
        transactionDao.deleteTransactionById(id)

    override suspend fun insertCategory(category: Category): Long =
        categoryDao.insertCategory(category)

    override suspend fun updateCategory(category: Category) =
        categoryDao.updateCategory(category)

    override suspend fun deleteCategory(category: Category) =
        categoryDao.deleteCategory(category)

    override suspend fun deleteCategoryById(id: Long) =
        categoryDao.deleteCategoryById(id)
}
