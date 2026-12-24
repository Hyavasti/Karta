package com.karta.budget.data.repository

import androidx.room.withTransaction
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.data.local.entity.WalletAdjustmentEntity
import com.karta.budget.domain.SplitRepaymentCalculator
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
        paidToId: String?,
        paidAmount: Double = split.owedAmount
    ) {
        val evaluation = SplitRepaymentCalculator.evaluateRepayment(
            paidAmount = paidAmount,
            remainingBalance = split.owedAmount
        )
        if (evaluation.appliedAmount < 1.0) return

        val now = System.currentTimeMillis()
        database.withTransaction {
            if (evaluation.isFullyPaid) {
                database.splitDao().upsert(
                    split.copy(
                        isPaid = true,
                        paidToType = paidToType,
                        paidToId = paidToId,
                        updatedAt = now
                    )
                )
            } else {
                database.splitDao().upsert(
                    split.copy(
                        owedAmount = evaluation.newRemainingBalance,
                        isPaid = false,
                        updatedAt = now
                    )
                )
            }

            if (paidToType == TransferEntity.TYPE_EWALLET && paidToId != null) {
                database.eWalletDao().getById(paidToId)?.let { wallet ->
                    database.eWalletDao().upsert(
                        wallet.copy(
                            balance = wallet.balance + evaluation.appliedAmount,
                            updatedAt = now
                        )
                    )
                }
                if (!evaluation.isFullyPaid) {
                    database.walletAdjustmentDao().upsert(
                        WalletAdjustmentEntity(
                            accountType = TransferEntity.TYPE_EWALLET,
                            accountId = paidToId,
                            amountDelta = evaluation.appliedAmount,
                            title = "Partial repayment from ${split.personName}",
                            timestamp = now
                        )
                    )
                }
            } else if (paidToType == TransferEntity.TYPE_CARD && paidToId != null) {
                val cardId = paidToId.toLongOrNull()
                if (cardId != null) {
                    database.cardDao().getById(cardId)?.let { card ->
                        if (card.isDebit) {
                            database.cardDao().upsert(
                                card.copy(
                                    spendingLimit = card.spendingLimit + evaluation.appliedAmount,
                                    updatedAt = now
                                )
                            )
                            if (!evaluation.isFullyPaid) {
                                database.walletAdjustmentDao().upsert(
                                    WalletAdjustmentEntity(
                                        accountType = TransferEntity.TYPE_CARD,
                                        accountId = paidToId,
                                        amountDelta = evaluation.appliedAmount,
                                        title = "Partial repayment from ${split.personName}",
                                        timestamp = now
                                    )
                                )
                            }
                        }
                    }
                }
            } else if (paidToType == TransferEntity.TYPE_CASH) {
                val cashLabel = if (evaluation.isFullyPaid) {
                    "Split repaid: ${split.personName}"
                } else {
                    "Partial repayment: ${split.personName}"
                }
                database.cashDao().upsert(
                    CashEntryEntity(
                        amount = evaluation.appliedAmount,
                        source = cashLabel,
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
