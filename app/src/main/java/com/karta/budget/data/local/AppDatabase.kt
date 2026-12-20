package com.karta.budget.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.karta.budget.data.local.converter.BillingCycleConverter
import com.karta.budget.data.local.converter.ExpenseCategoryConverter
import com.karta.budget.data.local.dao.CardDao
import com.karta.budget.data.local.dao.CashDao
import com.karta.budget.data.local.dao.EWalletDao
import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.dao.SubscriptionDao
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.EWalletEntity
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SubscriptionEntity

/**
 * Offline-first Room database for Karta, storing cards, e-wallets, expenses, and subscriptions.
 */
@Database(
    entities = [
        CardEntity::class,
        EWalletEntity::class,
        ExpenseEntity::class,
        SubscriptionEntity::class,
        CashEntryEntity::class
    ],
    version = 7,
    exportSchema = true
)
@TypeConverters(
    ExpenseCategoryConverter::class,
    BillingCycleConverter::class
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun cardDao(): CardDao
    abstract fun eWalletDao(): EWalletDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun cashDao(): CashDao

    companion object {
        private const val DATABASE_NAME = "karta_budget.db"

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cards ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE expenses ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE expenses ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cash_entries ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cash_entries ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ewallets (
                        id TEXT NOT NULL PRIMARY KEY,
                        provider TEXT NOT NULL,
                        label TEXT,
                        balance REAL NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE expenses ADD COLUMN eWalletId TEXT DEFAULT NULL REFERENCES ewallets(id) ON DELETE SET NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_eWalletId ON expenses(eWalletId)")
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN eWalletId TEXT DEFAULT NULL REFERENCES ewallets(id) ON DELETE SET NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_subscriptions_eWalletId ON subscriptions(eWalletId)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN cutOffDay INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE cards ADD COLUMN dueDay INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN cardType TEXT NOT NULL DEFAULT 'CREDIT'")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { db ->
                    instance = db
                }
            }
    }
}
