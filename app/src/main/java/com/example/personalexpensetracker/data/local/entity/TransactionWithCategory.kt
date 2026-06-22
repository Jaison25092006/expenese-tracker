package com.example.personalexpensetracker.data.local.entity

import com.example.personalexpensetracker.data.model.TransactionType

data class TransactionWithCategory(
    val id: Long,
    val title: String,
    val amount: Double,
    val categoryId: Long,
    val transactionType: TransactionType,
    val date: Long,
    val note: String,
    val createdAt: Long,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: String
) {
    val transaction: Transaction
        get() = Transaction(
            id = id,
            title = title,
            amount = amount,
            categoryId = categoryId,
            transactionType = transactionType,
            date = date,
            note = note,
            createdAt = createdAt
        )

    val category: Category
        get() = Category(
            id = categoryId,
            name = categoryName,
            icon = categoryIcon,
            color = categoryColor
        )
}
