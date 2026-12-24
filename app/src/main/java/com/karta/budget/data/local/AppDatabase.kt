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
import com.karta.budget.data.local.dao.SplitDao
import com.karta.budget.data.local.dao.SubscriptionDao
import com.karta.budget.data.local.dao.TransferDao
import com.karta.budget.data.local.dao.WalletAdjustmentDao
import com.karta.budget.data.local.dao.WishlistDao
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.EWalletEntity
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.data.local.entity.WalletAdjustmentEntity
import com.karta.budget.data.local.entity.WishlistEntity

/**
 * Offline-first Room database for Karta, storing cards, e-wallets, expenses, subscriptions,
 * transfers, wishlist items, and split-bill records.
 */
@Database(
    entities = [
        CardEntity::class,
        EWalletEntity::class,
        ExpenseEntity::class,
        SubscriptionEntity::class,
        CashEntryEntity::class,
        TransferEntity::class,
        WishlistEntity::class,
        SplitEntity::class,
        WalletAdjustmentEntity::class
    ],
    version = 11,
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
    abstract fun transferDao(): TransferDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun splitDao(): SplitDao
    abstract fun walletAdjustmentDao(): WalletAdjustmentDao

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

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transfers (
                        id TEXT NOT NULL PRIMARY KEY,
                        fromType TEXT NOT NULL,
                        fromId TEXT,
                        toType TEXT NOT NULL,
                        toId TEXT,
                        amount REAL NOT NULL,
                        feeAmount REAL NOT NULL DEFAULT 0.0,
                        note TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wishlist (
                        id TEXT NOT NULL PRIMARY KEY,
                        itemName TEXT NOT NULL,
                        price REAL NOT NULL,
                        category TEXT NOT NULL,
                        status TEXT NOT NULL,
                        unlockAt INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS splits (
                        id TEXT NOT NULL PRIMARY KEY,
                        expenseId INTEGER NOT NULL,
                        personName TEXT NOT NULL,
                        owedAmount REAL NOT NULL,
                        isPaid INTEGER NOT NULL DEFAULT 0,
                        paidToType TEXT,
                        paidToId TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE wishlist ADD COLUMN reasonTag TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ewallets ADD COLUMN customColorStartHex TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE ewallets ADD COLUMN customColorEndHex TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE ewallets ADD COLUMN useCustomColor INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cards ADD COLUMN customColorStartHex TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE cards ADD COLUMN customColorEndHex TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE cards ADD COLUMN useCustomColor INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wallet_adjustments (
                        id TEXT NOT NULL PRIMARY KEY,
                        accountType TEXT NOT NULL,
                        accountId TEXT NOT NULL,
                        amountDelta REAL NOT NULL,
                        title TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_wallet_adjustments_account ON wallet_adjustments(accountType, accountId)"
                )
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
                    .addMigrations(
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .build()
                    .also { db ->
                    instance = db
                }
            }
    }
}
