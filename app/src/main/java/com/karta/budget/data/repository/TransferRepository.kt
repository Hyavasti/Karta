package com.karta.budget.data.repository

import androidx.room.withTransaction
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.domain.model.ExpenseCategory
import kotlinx.coroutines.flow.Flow

/**
 * Coordinates Wallet-to-Wallet transfers (and optional transfer fees) inside a single Room transaction.
 * Principal transfer amounts are excluded from spending charts; only optional fees are logged as expenses.
 */
class TransferRepository(
    private val database: AppDatabase,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeAllTransfers(): Flow<List<TransferEntity>> =
        database.transferDao().observeAllTransfers()

    suspend fun executeTransfer(
        fromType: String,
        fromId: String?,
        toType: String,
        toId: String?,
        amount: Double,
        feeAmount: Double,
        note: String?
    ) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            database.transferDao().upsert(
                TransferEntity(
                    fromType = fromType,
                    fromId = fromId,
                    toType = toType,
                    toId = toId,
                    amount = amount,
                    feeAmount = feeAmount,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    createdAt = now,
                    updatedAt = now,
                    isDeleted = false
                )
            )

            // Deduct principal from source e-wallet (Cash transfers are computed reactively via TransferDao)
            if (fromType == TransferEntity.TYPE_EWALLET && fromId != null) {
                database.eWalletDao().getById(fromId)?.let { sourceWallet ->
                    database.eWalletDao().upsert(
                        sourceWallet.copy(
                            balance = sourceWallet.balance - amount,
                            updatedAt = now
                        )
                    )
                }
            }

            // Credit principal to destination e-wallet or debit card
            if (toType == TransferEntity.TYPE_EWALLET && toId != null) {
                database.eWalletDao().getById(toId)?.let { destWallet ->
                    database.eWalletDao().upsert(
                        destWallet.copy(
                            balance = destWallet.balance + amount,
                            updatedAt = now
                        )
                    )
                }
            } else if (toType == TransferEntity.TYPE_CARD && toId != null) {
                val cardId = toId.toLongOrNull()
                if (cardId != null) {
                    database.cardDao().getById(cardId)?.let { destCard ->
                        if (destCard.isDebit) {
                            database.cardDao().upsert(
                                destCard.copy(
                                    spendingLimit = destCard.spendingLimit + amount,
                                    updatedAt = now
                                )
                            )
                        }
                    }
                }
            }

            // Log optional transfer fee as an expense under Utilities (also deducts fee from source)
            if (feeAmount > 0.0) {
                database.expenseDao().upsert(
                    ExpenseEntity(
                        title = "Transfer Fee",
                        amount = feeAmount,
                        category = ExpenseCategory.UTILITIES,
                        timestamp = now,
                        cardId = null,
                        eWalletId = if (fromType == TransferEntity.TYPE_EWALLET) fromId else null,
                        updatedAt = now,
                        isDeleted = false
                    )
                )
            }
        }
        runCatching { onLocalMutation() }
    }
}
