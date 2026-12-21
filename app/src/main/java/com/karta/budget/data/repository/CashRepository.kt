package com.karta.budget.data.repository

import com.karta.budget.data.local.dao.CashDao
import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.dao.TransferDao
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.TransferEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Repository combining cash-in entries, cash-paid expenses (where cardId == null),
 * and cash transfers to compute the live Available Cash Balance.
 */
class CashRepository(
    private val cashDao: CashDao,
    private val expenseDao: ExpenseDao,
    private val transferDao: TransferDao? = null,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeTotalCashAdded(): Flow<Double> = cashDao.observeTotalCashAdded()

    fun observeTotalCashSpent(): Flow<Double> = expenseDao.observeTotalCashExpenses()

    fun observeAvailableCashBalance(): Flow<Double> {
        val transferDeltaFlow = transferDao?.observeAllTransfers()?.map { transfers ->
            val incoming = transfers.filter { it.toType == TransferEntity.TYPE_CASH }.sumOf { it.amount }
            val outgoing = transfers.filter { it.fromType == TransferEntity.TYPE_CASH }.sumOf { it.amount }
            incoming - outgoing
        } ?: flowOf(0.0)

        return combine(
            cashDao.observeTotalCashAdded(),
            expenseDao.observeTotalCashExpenses(),
            transferDeltaFlow
        ) { totalAdded, totalSpent, transferDelta ->
            totalAdded - totalSpent + transferDelta
        }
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
