package com.karta.budget.data.repository

import androidx.room.withTransaction
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.TransferEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository for PH "Split & Owe" bill splits and repayment collection.
 */
class SplitRepository(
    private val database: AppDatabase,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeUnpaidSplits(): Flow<List<SplitEntity>> =
        database.splitDao().observeUnpaidSplits()

    suspend fun createSplits(
        expenseId: Long,
        shares: List<Pair<String, Double>>
    ) {
        if (shares.isEmpty()) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            shares.forEach { (personName, owedAmount) ->
                val cleaned = personName.trim()
                if (cleaned.isNotEmpty() && owedAmount > 0.0) {
                    database.splitDao().upsert(
                        SplitEntity(
                            expenseId = expenseId,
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
        }
        runCatching { onLocalMutation() }
    }

    suspend fun markSplitPaid(
        split: SplitEntity,
        paidToType: String,
        paidToId: String?
    ) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            database.splitDao().upsert(
                split.copy(
                    isPaid = true,
                    paidToType = paidToType,
                    paidToId = paidToId,
                    updatedAt = now
                )
            )
            if (paidToType == TransferEntity.TYPE_EWALLET && paidToId != null) {
                database.eWalletDao().getById(paidToId)?.let { wallet ->
                    database.eWalletDao().upsert(
                        wallet.copy(
                            balance = wallet.balance + split.owedAmount,
                            updatedAt = now
                        )
                    )
                }
            } else if (paidToType == TransferEntity.TYPE_CASH) {
                database.cashDao().upsert(
                    CashEntryEntity(
                        amount = split.owedAmount,
                        source = "Split repaid: ${split.personName}",
                        timestamp = now,
                        updatedAt = now,
                        isDeleted = false
                    )
                )
            }
        }
        runCatching { onLocalMutation() }
    }

    suspend fun deleteSplit(splitId: String) {
        database.splitDao().softDeleteById(splitId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
