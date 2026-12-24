package com.karta.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.domain.model.CategoryTotal
import com.karta.budget.domain.model.ExpenseCategory
import kotlinx.coroutines.flow.Flow

/**
 * Reactive data access object for [ExpenseEntity] queries, totals, and category breakdowns.
 */
@Dao
interface ExpenseDao {

    @Upsert
    suspend fun upsert(expense: ExpenseEntity): Long

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("UPDATE expenses SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :expenseId")
    suspend fun softDeleteById(expenseId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteById(expenseId: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()

    @Query("SELECT * FROM expenses")
    suspend fun getAllForSync(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :expenseId LIMIT 1")
    suspend fun getById(expenseId: Long): ExpenseEntity?

    @Query(
        """
        SELECT COUNT(*) FROM expenses
        WHERE isDeleted = 0
            AND timestamp >= :sinceTimestamp
            AND ABS(amount - :amount) < 0.005
            AND LOWER(title) = LOWER(:title)
            AND (
                (:eWalletId IS NOT NULL AND eWalletId = :eWalletId)
                OR (:eWalletId IS NULL AND eWalletId IS NULL)
            )
        """
    )
    suspend fun countRecentDuplicateExpense(
        sinceTimestamp: Long,
        amount: Double,
        title: String,
        eWalletId: String?
    ): Int

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE isDeleted = 0 AND title != 'Transfer Fee' AND timestamp >= :startTimestamp")
    fun observeTotalAmountSince(startTimestamp: Long): Flow<Double>

    @Query(
        """
        SELECT category,
            COALESCE(SUM(amount), 0.0) AS totalAmount,
            COUNT(*) AS transactionCount
        FROM expenses
        WHERE isDeleted = 0 AND title != 'Transfer Fee' AND timestamp >= :startTimestamp
        GROUP BY category
        ORDER BY totalAmount DESC
        """
    )
    fun observeCategoryBreakdownSince(startTimestamp: Long): Flow<List<CategoryTotal>>

    @Query(
        """
        SELECT * FROM expenses
        WHERE isDeleted = 0
            AND title != 'Transfer Fee'
            AND timestamp >= :startTimestamp
            AND (:category IS NULL OR category = :category)
            AND (:customLabel IS NULL OR customCategoryLabel = :customLabel)
        ORDER BY timestamp DESC
        """
    )
    fun observeFilteredExpenses(
        startTimestamp: Long,
        category: ExpenseCategory?,
        customLabel: String? = null
    ): Flow<List<ExpenseEntity>>

    @Query(
        """
        SELECT DISTINCT TRIM(customCategoryLabel) AS label
        FROM expenses
        WHERE isDeleted = 0
            AND category = 'OTHER'
            AND customCategoryLabel IS NOT NULL
            AND TRIM(customCategoryLabel) != ''
        ORDER BY label ASC
        """
    )
    fun observeCustomOtherLabels(): Flow<List<String>>

    @Query(
        """
        SELECT * FROM expenses
        WHERE isDeleted = 0 AND cardId = :cardId
        ORDER BY timestamp DESC
        """
    )
    fun observeExpensesForCard(cardId: Long): Flow<List<ExpenseEntity>>

    @Query(
        """
        SELECT * FROM expenses
        WHERE isDeleted = 0 AND eWalletId = :eWalletId
        ORDER BY timestamp DESC
        """
    )
    fun observeExpensesForEWallet(eWalletId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE isDeleted = 0 AND cardId IS NULL AND eWalletId IS NULL")
    fun observeTotalCashExpenses(): Flow<Double>

    @Query(
        """
        SELECT category FROM expenses
        WHERE isDeleted = 0 AND LOWER(TRIM(title)) = LOWER(TRIM(:title))
        ORDER BY timestamp DESC
        LIMIT 1
        """
    )
    suspend fun findLatestCategoryForTitle(title: String): ExpenseCategory?

    @Query(
        """
        SELECT * FROM expenses
        WHERE isDeleted = 0 AND cardId IS NULL AND eWalletId IS NULL
        ORDER BY timestamp DESC
        """
    )
    fun observeCashExpenses(): Flow<List<ExpenseEntity>>
}
