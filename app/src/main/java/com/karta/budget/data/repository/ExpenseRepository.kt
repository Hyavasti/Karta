package com.karta.budget.data.repository

import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.domain.model.CategoryTotal
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.model.TimeRangeFilter
import kotlinx.coroutines.flow.Flow

/**
 * Repository for recording expenses and observing time-range / category-filtered analytics.
 */
class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeTotalForRange(
        range: TimeRangeFilter,
        nowMillis: Long = System.currentTimeMillis()
    ): Flow<Double> =
        expenseDao.observeTotalAmountSince(range.startTimestampMillis(nowMillis))

    fun observeCategoryBreakdown(
        range: TimeRangeFilter,
        nowMillis: Long = System.currentTimeMillis()
    ): Flow<List<CategoryTotal>> =
        expenseDao.observeCategoryBreakdownSince(range.startTimestampMillis(nowMillis))

    fun observeFilteredExpenses(
        range: TimeRangeFilter,
        category: ExpenseCategory? = null,
        customLabel: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Flow<List<ExpenseEntity>> =
        expenseDao.observeFilteredExpenses(
            startTimestamp = range.startTimestampMillis(nowMillis),
            category = category,
            customLabel = customLabel
        )

    fun observeCustomOtherLabels(): Flow<List<String>> =
        expenseDao.observeCustomOtherLabels()

    fun observeExpensesForCard(cardId: Long): Flow<List<ExpenseEntity>> =
        expenseDao.observeExpensesForCard(cardId)

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        val id = expenseDao.upsert(
            expense.copy(
                updatedAt = System.currentTimeMillis(),
                isDeleted = false
            )
        )
        runCatching { onLocalMutation() }
        return id
    }

    suspend fun deleteExpense(expenseId: Long) {
        expenseDao.softDeleteById(expenseId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
