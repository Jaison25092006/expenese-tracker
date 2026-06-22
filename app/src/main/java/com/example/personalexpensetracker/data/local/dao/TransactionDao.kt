package com.example.personalexpensetracker.data.local.dao

import androidx.room.*
import com.example.personalexpensetracker.data.local.entity.Category
import com.example.personalexpensetracker.data.local.entity.Transaction
import com.example.personalexpensetracker.data.local.entity.TransactionWithCategory
import com.example.personalexpensetracker.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("""
        SELECT 
            t.id as id, t.title as title, t.amount as amount, t.categoryId as categoryId, 
            t.transactionType as transactionType, t.date as date, t.note as note, t.createdAt as createdAt,
            c.name as categoryName, c.icon as categoryIcon, c.color as categoryColor
        FROM transactions t
        INNER JOIN categories c ON t.categoryId = c.id
        ORDER BY t.date DESC
    """)
    fun getAllTransactions(): Flow<List<TransactionWithCategory>>

    @Query("""
        SELECT 
            t.id as id, t.title as title, t.amount as amount, t.categoryId as categoryId, 
            t.transactionType as transactionType, t.date as date, t.note as note, t.createdAt as createdAt,
            c.name as categoryName, c.icon as categoryIcon, c.color as categoryColor
        FROM transactions t
        INNER JOIN categories c ON t.categoryId = c.id
        WHERE t.date BETWEEN :startDate AND :endDate
        ORDER BY t.date DESC
    """)
    fun getTransactionsByDateRange(startDate: Long, endDate: Long): Flow<List<TransactionWithCategory>>

    @Query("""
        SELECT 
            t.id as id, t.title as title, t.amount as amount, t.categoryId as categoryId, 
            t.transactionType as transactionType, t.date as date, t.note as note, t.createdAt as createdAt,
            c.name as categoryName, c.icon as categoryIcon, c.color as categoryColor
        FROM transactions t
        INNER JOIN categories c ON t.categoryId = c.id
        WHERE t.transactionType = :type
        ORDER BY t.date DESC
    """)
    fun getTransactionsByType(type: TransactionType): Flow<List<TransactionWithCategory>>

    @Query("""
        SELECT 
            t.id as id, t.title as title, t.amount as amount, t.categoryId as categoryId, 
            t.transactionType as transactionType, t.date as date, t.note as note, t.createdAt as createdAt,
            c.name as categoryName, c.icon as categoryIcon, c.color as categoryColor
        FROM transactions t
        INNER JOIN categories c ON t.categoryId = c.id
        WHERE t.categoryId = :categoryId
        ORDER BY t.date DESC
    """)
    fun getTransactionsByCategory(categoryId: Long): Flow<List<TransactionWithCategory>>

    @Query("""
        SELECT 
            t.id as id, t.title as title, t.amount as amount, t.categoryId as categoryId, 
            t.transactionType as transactionType, t.date as date, t.note as note, t.createdAt as createdAt,
            c.name as categoryName, c.icon as categoryIcon, c.color as categoryColor
        FROM transactions t
        INNER JOIN categories c ON t.categoryId = c.id
        WHERE t.id = :id
    """)
    suspend fun getTransactionById(id: Long): TransactionWithCategory?

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE transactionType = 'EXPENSE' AND date BETWEEN :startDate AND :endDate")
    fun getMonthlyExpenseTotal(startDate: Long, endDate: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE transactionType = 'INCOME' AND date BETWEEN :startDate AND :endDate")
    fun getMonthlyIncomeTotal(startDate: Long, endDate: Long): Flow<Double>

    @Query("""
        SELECT categories.id as id, categories.name as name, categories.icon as icon, categories.color as color, SUM(transactions.amount) as total
        FROM transactions
        INNER JOIN categories ON transactions.categoryId = categories.id
        WHERE transactions.transactionType = 'EXPENSE' AND transactions.date BETWEEN :startDate AND :endDate
        GROUP BY transactions.categoryId
        ORDER BY total DESC
    """)
    fun getCategoryTotals(startDate: Long, endDate: Long): Flow<List<CategoryTotal>>

    @Query("""
        SELECT 
            t.id as id, t.title as title, t.amount as amount, t.categoryId as categoryId, 
            t.transactionType as transactionType, t.date as date, t.note as note, t.createdAt as createdAt,
            c.name as categoryName, c.icon as categoryIcon, c.color as categoryColor
        FROM transactions t
        INNER JOIN categories c ON t.categoryId = c.id
        ORDER BY t.date DESC
        LIMIT :limit
    """)
    fun getRecentTransactions(limit: Int): Flow<List<TransactionWithCategory>>

    @Query("SELECT COALESCE(SUM(CASE WHEN transactionType = 'INCOME' THEN amount ELSE -amount END), 0.0) FROM transactions")
    fun getTotalBalance(): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)
}

data class CategoryTotal(
    val id: Long,
    val name: String,
    val icon: String,
    val color: String,
    val total: Double
) {
    val category: CategoryTotal get() = this
    val displayName: String get() = name
}
