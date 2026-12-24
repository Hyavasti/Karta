package com.karta.budget.data.repository

import androidx.room.withTransaction
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.local.dao.CardDao
import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.dao.SubscriptionDao
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.data.local.entity.WalletAdjustmentEntity
import com.karta.budget.domain.model.CardDetail
import com.karta.budget.domain.model.CardSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlin.math.abs

/**
 * Repository coordinating card CRUD operations, limit summaries, and full card detail streams.
 */
class CardRepository(
    private val cardDao: CardDao,
    private val expenseDao: ExpenseDao,
    private val subscriptionDao: SubscriptionDao,
    private val database: AppDatabase? = null,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeAllCards(): Flow<List<CardEntity>> = cardDao.observeAllCards()

    fun observeAllCardSummaries(): Flow<List<CardSummary>> = cardDao.observeAllCardSummaries()

    fun observeCardSummary(cardId: Long): Flow<CardSummary?> = cardDao.observeCardSummary(cardId)

    /**
     * Streams the card's remaining limit summary, connected subscriptions,
     * and chronological inflow/outflow transaction history as a single reactive [CardDetail].
     */
    fun observeCardDetail(cardId: Long): Flow<CardDetail?> {
        val cardIdStr = cardId.toString()
        val transfersFlow = database?.transferDao()
            ?.observeTransfersForAccount(TransferEntity.TYPE_CARD, cardIdStr)
            ?: flowOf(emptyList())
        val splitsFlow = database?.splitDao()
            ?.observePaidSplitsForAccount(TransferEntity.TYPE_CARD, cardIdStr)
            ?: flowOf(emptyList())
        val adjustmentsFlow = database?.walletAdjustmentDao()
            ?.observeForAccount(TransferEntity.TYPE_CARD, cardIdStr)
            ?: flowOf(emptyList())

        return combine(
            cardDao.observeCardSummary(cardId),
            subscriptionDao.observeSubscriptionsForCard(cardId),
            expenseDao.observeExpensesForCard(cardId),
            transfersFlow,
            splitsFlow,
            adjustmentsFlow
        ) { values ->
            val summary = values[0] as? CardSummary ?: return@combine null
            @Suppress("UNCHECKED_CAST")
            val subscriptions = values[1] as List<com.karta.budget.data.local.entity.SubscriptionEntity>
            @Suppress("UNCHECKED_CAST")
            val expenses = values[2] as List<com.karta.budget.data.local.entity.ExpenseEntity>
            @Suppress("UNCHECKED_CAST")
            val transfers = values[3] as List<TransferEntity>
            @Suppress("UNCHECKED_CAST")
            val paidSplits = values[4] as List<com.karta.budget.data.local.entity.SplitEntity>
            @Suppress("UNCHECKED_CAST")
            val adjustments = values[5] as List<WalletAdjustmentEntity>

            val transactions = buildAccountTransactions(
                accountType = TransferEntity.TYPE_CARD,
                accountId = cardIdStr,
                expenses = expenses,
                transfers = transfers,
                paidSplits = paidSplits,
                adjustments = adjustments
            )

            CardDetail(
                summary = summary,
                subscriptions = subscriptions,
                expenses = expenses,
                transactions = transactions
            )
        }
    }

    suspend fun saveCard(card: CardEntity): Long {
        val now = System.currentTimeMillis()
        val id = cardDao.upsert(
            card.copy(
                updatedAt = now,
                isDeleted = false
            )
        )
        runCatching { onLocalMutation() }
        return id
    }

    suspend fun updateDebitDisplayedBalance(
        summary: CardSummary,
        newDisplayedBalance: Double
    ) {
        val now = System.currentTimeMillis()
        val delta = newDisplayedBalance - summary.remainingLimit
        val updated = summary.card.copy(
            spendingLimit = newDisplayedBalance + summary.totalSpent,
            updatedAt = now,
            isDeleted = false
        )
        if (database != null) {
            database.withTransaction {
                cardDao.upsert(updated)
                if (abs(delta) >= 0.01) {
                    database.walletAdjustmentDao().upsert(
                        WalletAdjustmentEntity(
                            accountType = TransferEntity.TYPE_CARD,
                            accountId = summary.card.id.toString(),
                            amountDelta = delta,
                            title = if (delta > 0) "Added funds" else "Balance adjustment",
                            timestamp = now
                        )
                    )
                }
            }
        } else {
            cardDao.upsert(updated)
        }
        runCatching { onLocalMutation() }
    }

    suspend fun updateCardDetails(
        summary: CardSummary,
        updatedCard: CardEntity,
        newDisplayedBalanceOrLimit: Double
    ) {
        val now = System.currentTimeMillis()
        val delta = if (summary.card.isDebit) newDisplayedBalanceOrLimit - summary.remainingLimit else 0.0
        val finalCard = updatedCard.copy(
            updatedAt = now,
            isDeleted = false
        )
        if (database != null) {
            database.withTransaction {
                cardDao.upsert(finalCard)
                if (summary.card.isDebit && abs(delta) >= 0.01) {
                    database.walletAdjustmentDao().upsert(
                        WalletAdjustmentEntity(
                            accountType = TransferEntity.TYPE_CARD,
                            accountId = summary.card.id.toString(),
                            amountDelta = delta,
                            title = if (delta > 0) "Added funds" else "Balance adjustment",
                            timestamp = now
                        )
                    )
                }
            }
        } else {
            cardDao.upsert(finalCard)
        }
        runCatching { onLocalMutation() }
    }

    suspend fun updateCardColor(
        card: CardEntity,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) {
        val updated = card.copy(
            customColorStartHex = customColorStartHex,
            customColorEndHex = customColorEndHex,
            useCustomColor = useCustomColor,
            updatedAt = System.currentTimeMillis(),
            isDeleted = false
        )
        cardDao.upsert(updated)
        runCatching { onLocalMutation() }
    }

    suspend fun deleteCard(cardId: Long) {
        cardDao.softDeleteById(cardId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
