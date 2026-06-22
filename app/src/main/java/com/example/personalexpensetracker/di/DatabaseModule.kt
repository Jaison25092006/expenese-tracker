package com.example.personalexpensetracker.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.personalexpensetracker.data.local.dao.CategoryDao
import com.example.personalexpensetracker.data.local.dao.TransactionDao
import com.example.personalexpensetracker.data.local.database.ExpenseDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideExpenseDatabase(@ApplicationContext context: Context): ExpenseDatabase {
        return Room.databaseBuilder(
            context,
            ExpenseDatabase::class.java,
            ExpenseDatabase.DATABASE_NAME
        )
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Food & Dining', '🍽️', '#FF9500')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Transport', '🚗', '#007AFF')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Shopping', '🛍️', '#FF2D55')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Bills & Utilities', '🧾', '#AF52DE')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Health & Fitness', '💊', '#4CD964')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Entertainment', '🎬', '#FFCC00')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Education', '📚', '#5856D6')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Travel', '✈️', '#5AC8FA')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Salary', '💼', '#34C759')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Investment', '📈', '#1D2A44')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Freelance', '💻', '#8E8E93')")
                    db.execSQL("INSERT INTO categories (name, icon, color) VALUES ('Other', '💰', '#FF3B30')")
                }
            })
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideTransactionDao(database: ExpenseDatabase): TransactionDao {
        return database.transactionDao()
    }

    @Provides
    @Singleton
    fun provideCategoryDao(database: ExpenseDatabase): CategoryDao {
        return database.categoryDao()
    }
}
