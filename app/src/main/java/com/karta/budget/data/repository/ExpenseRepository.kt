package com.karta.budget.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.domain.model.CategoryTotal
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.model.TimeRangeFilter
import com.karta.budget.domain.worker.ReminderScheduler
import kotlinx.coroutines.flow.Flow

/**
 * Repository for recording expenses and observing time-range / category-filtered analytics.
 */
class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val database: AppDatabase? = null,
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

    suspend fun findLatestCategoryForTitle(title: String): ExpenseCategory? =
        expenseDao.findLatestCategoryForTitle(title)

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

    suspend fun saveExpenseAtomically(
        expense: ExpenseEntity,
        splitShares: List<Pair<String, Double>> = emptyList(),
        wishlistItemId: String? = null,
        context: Context? = null
    ): Long {
        val now = System.currentTimeMillis()
        val block: suspend () -> Long = {
            val savedId = expenseDao.upsert(
                expense.copy(
                    updatedAt = now,
                    isDeleted = false
                )
            )
            val db = database
            if (db != null) {
                splitShares.forEach { (personName, owedAmount) ->
                    val cleaned = personName.trim()
                    if (cleaned.isNotEmpty() && owedAmount > 0.0) {
                        db.splitDao().upsert(
                            SplitEntity(
                                expenseId = savedId,
                                personName = cleaned,
                                owedAmount = owedAmount,
                                isPaid = false,
                                createdAt = now,
                                updatedAt = now,
                                isDeleted = false
                            )
                        )
                    }
                }
                if (wishlistItemId != null) {
                    db.wishlistDao().getById(wishlistItemId)?.let { item ->
                        db.wishlistDao().upsert(
                            item.copy(
                                status = WishlistEntity.STATUS_BOUGHT,
                                updatedAt = now
                            )
                        )
                    }
                }
            }
            savedId
        }

        val savedId = if (database != null) {
            database.withTransaction { block() }
        } else {
            block()
        }

        if (wishlistItemId != null && context != null) {
            runCatching { ReminderScheduler.cancelImpulseReminder(context, wishlistItemId) }
        }
        runCatching { onLocalMutation() }
        return savedId
    }

    suspend fun deleteExpense(expenseId: Long) {
        expenseDao.softDeleteById(expenseId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
