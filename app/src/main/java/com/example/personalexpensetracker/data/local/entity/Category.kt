package com.example.personalexpensetracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val icon: String,
    val color: String
) {
    // Helper getter for backward compatibility with UI expecting displayName
    val displayName: String get() = name
}
