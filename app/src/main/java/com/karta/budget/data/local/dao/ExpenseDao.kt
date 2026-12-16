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

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteById(expenseId: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE timestamp >= :startTimestamp")
    fun observeTotalAmountSince(startTimestamp: Long): Flow<Double>

    @Query(
        """
        SELECT category,
            COALESCE(SUM(amount), 0.0) AS totalAmount,
            COUNT(*) AS transactionCount
        FROM expenses
        WHERE timestamp >= :startTimestamp
        GROUP BY category
        ORDER BY totalAmount DESC
        """
    )
    fun observeCategoryBreakdownSince(startTimestamp: Long): Flow<List<CategoryTotal>>

    @Query(
        """
        SELECT * FROM expenses
        WHERE timestamp >= :startTimestamp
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
        WHERE category = 'OTHER'
            AND customCategoryLabel IS NOT NULL
            AND TRIM(customCategoryLabel) != ''
        ORDER BY label ASC
        """
    )
    fun observeCustomOtherLabels(): Flow<List<String>>

    @Query(
        """
        SELECT * FROM expenses
        WHERE cardId = :cardId
        ORDER BY timestamp DESC
        """
    )
    fun observeExpensesForCard(cardId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE cardId IS NULL")
    fun observeTotalCashExpenses(): Flow<Double>

    @Query(
        """
        SELECT * FROM expenses
        WHERE cardId IS NULL
        ORDER BY timestamp DESC
        """
    )
    fun observeCashExpenses(): Flow<List<ExpenseEntity>>
}
