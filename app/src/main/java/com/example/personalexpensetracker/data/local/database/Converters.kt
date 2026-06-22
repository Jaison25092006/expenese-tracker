package com.example.personalexpensetracker.data.local.database

import androidx.room.TypeConverter
import com.example.personalexpensetracker.data.model.TransactionType

class Converters {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(name: String): TransactionType = TransactionType.valueOf(name)
}
