package com.karta.budget.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.karta.budget.data.local.converter.BillingCycleConverter
import com.karta.budget.data.local.converter.ExpenseCategoryConverter
import com.karta.budget.data.local.dao.CardDao
import com.karta.budget.data.local.dao.CashDao
import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.dao.SubscriptionDao
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SubscriptionEntity

/**
 * Offline-first Room database for Karta, storing cards, expenses, and subscriptions.
 */
@Database(
    entities = [
        CardEntity::class,
        ExpenseEntity::class,
        SubscriptionEntity::class,
        CashEntryEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(
    ExpenseCategoryConverter::class,
    BillingCycleConverter::class
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun cardDao(): CardDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun cashDao(): CashDao

    companion object {
        private const val DATABASE_NAME = "karta_budget.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { db ->
                    instance = db
                }
            }
    }
}
