package com.karta.budget.data.repository

import com.karta.budget.data.local.dao.CashDao
import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Repository combining cash-in entries and cash-paid expenses (where cardId == null)
 * to compute the live Available Cash Balance.
 */
class CashRepository(
    private val cashDao: CashDao,
    private val expenseDao: ExpenseDao,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeTotalCashAdded(): Flow<Double> = cashDao.observeTotalCashAdded()

    fun observeTotalCashSpent(): Flow<Double> = expenseDao.observeTotalCashExpenses()

    fun observeAvailableCashBalance(): Flow<Double> =
        combine(
            cashDao.observeTotalCashAdded(),
            expenseDao.observeTotalCashExpenses()
        ) { totalAdded, totalSpent ->
            totalAdded - totalSpent
        }

    fun observeCashEntries(): Flow<List<CashEntryEntity>> = cashDao.observeAllEntries()

    fun observeCashExpenses(): Flow<List<ExpenseEntity>> = expenseDao.observeCashExpenses()

    suspend fun addCashEntry(
        amount: Double,
        source: String?,
        timestamp: Long = System.currentTimeMillis()
    ): Long {
        val cleanedSource = source?.trim()?.takeIf { it.isNotEmpty() }
        val now = System.currentTimeMillis()
        val id = cashDao.upsert(
            CashEntryEntity(
                amount = amount,
                source = cleanedSource,
                timestamp = timestamp,
                updatedAt = now,
                isDeleted = false
            )
        )
        runCatching { onLocalMutation() }
        return id
    }

    suspend fun deleteCashEntry(entryId: Long) {
        cashDao.softDeleteById(entryId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
