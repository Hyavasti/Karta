package com.karta.budget.data.repository

import androidx.room.withTransaction
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.local.dao.EWalletDao
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.dao.SubscriptionDao
import com.karta.budget.data.local.entity.EWalletEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.data.local.entity.WalletAdjustmentEntity
import com.karta.budget.domain.model.EWalletDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlin.math.abs

/**
 * Repository managing E-Wallet accounts (GCash, PayMaya, GoTyme) and their live available balances.
 */
class EWalletRepository(
    private val eWalletDao: EWalletDao,
    private val expenseDao: ExpenseDao,
    private val subscriptionDao: SubscriptionDao,
    private val database: AppDatabase? = null,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeAllEWallets(): Flow<List<EWalletEntity>> =
        eWalletDao.observeAllEWallets()

    fun observeAllEWalletsWithSpend(): Flow<List<EWalletWithSpend>> =
        eWalletDao.observeAllEWalletsWithSpend()

    fun observeEWalletDetail(eWalletId: String): Flow<EWalletDetail?> {
        val transfersFlow = database?.transferDao()
            ?.observeTransfersForAccount(TransferEntity.TYPE_EWALLET, eWalletId)
            ?: flowOf(emptyList())
        val splitsFlow = database?.splitDao()
            ?.observePaidSplitsForAccount(TransferEntity.TYPE_EWALLET, eWalletId)
            ?: flowOf(emptyList())
        val adjustmentsFlow = database?.walletAdjustmentDao()
            ?.observeForAccount(TransferEntity.TYPE_EWALLET, eWalletId)
            ?: flowOf(emptyList())

        return combine(
            eWalletDao.observeEWalletWithSpend(eWalletId),
            subscriptionDao.observeSubscriptionsForEWallet(eWalletId),
            expenseDao.observeExpensesForEWallet(eWalletId),
            transfersFlow,
            splitsFlow,
            adjustmentsFlow
        ) { values ->
            val walletWithSpend = values[0] as? EWalletWithSpend ?: return@combine null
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
                accountType = TransferEntity.TYPE_EWALLET,
                accountId = eWalletId,
                expenses = expenses,
                transfers = transfers,
                paidSplits = paidSplits,
                adjustments = adjustments
            )

            EWalletDetail(
                walletWithSpend = walletWithSpend,
                subscriptions = subscriptions,
                expenses = expenses,
                transactions = transactions
            )
        }
    }

    suspend fun addEWallet(
        provider: String,
        label: String?,
        balance: Double,
        customColorStartHex: String? = null,
        customColorEndHex: String? = null,
        useCustomColor: Boolean = false
    ): String {
        val now = System.currentTimeMillis()
        val cleanedLabel = label?.trim()?.takeIf { it.isNotEmpty() }
        val wallet = EWalletEntity(
            provider = provider,
            label = cleanedLabel,
            balance = balance,
            createdAt = now,
            updatedAt = now,
            isDeleted = false,
            customColorStartHex = customColorStartHex,
            customColorEndHex = customColorEndHex,
            useCustomColor = useCustomColor
        )
        if (database != null) {
            database.withTransaction {
                eWalletDao.upsert(wallet)
                if (balance > 0.0) {
                    database.walletAdjustmentDao().upsert(
                        WalletAdjustmentEntity(
                            accountType = TransferEntity.TYPE_EWALLET,
                            accountId = wallet.id,
                            amountDelta = balance,
                            title = "Initial balance",
                            timestamp = now
                        )
                    )
                }
            }
        } else {
            eWalletDao.upsert(wallet)
        }
        runCatching { onLocalMutation() }
        return wallet.id
    }

    suspend fun updateColor(
        wallet: EWalletEntity,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) {
        val updated = wallet.copy(
            customColorStartHex = customColorStartHex,
            customColorEndHex = customColorEndHex,
            useCustomColor = useCustomColor,
            updatedAt = System.currentTimeMillis(),
            isDeleted = false
        )
        eWalletDao.upsert(updated)
        runCatching { onLocalMutation() }
    }

    suspend fun updateDisplayedBalance(
        walletWithSpend: EWalletWithSpend,
        newDisplayedBalance: Double
    ) {
        val now = System.currentTimeMillis()
        val delta = newDisplayedBalance - walletWithSpend.availableBalance
        val updated = walletWithSpend.eWallet.copy(
            balance = newDisplayedBalance + walletWithSpend.totalSpent,
            updatedAt = now,
            isDeleted = false
        )
        if (database != null) {
            database.withTransaction {
                eWalletDao.upsert(updated)
                if (abs(delta) >= 0.01) {
                    database.walletAdjustmentDao().upsert(
                        WalletAdjustmentEntity(
                            accountType = TransferEntity.TYPE_EWALLET,
                            accountId = walletWithSpend.eWallet.id,
                            amountDelta = delta,
                            title = if (delta > 0) "Added funds" else "Balance adjustment",
                            timestamp = now
                        )
                    )
                }
            }
        } else {
            eWalletDao.upsert(updated)
        }
        runCatching { onLocalMutation() }
    }

    suspend fun updateEWalletDetails(
        walletWithSpend: EWalletWithSpend,
        provider: String,
        label: String?,
        newDisplayedBalance: Double,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) {
        val now = System.currentTimeMillis()
        val delta = newDisplayedBalance - walletWithSpend.availableBalance
        val cleanedLabel = label?.trim()?.takeIf { it.isNotEmpty() }
        val updated = walletWithSpend.eWallet.copy(
            provider = provider,
            label = cleanedLabel,
            balance = newDisplayedBalance + walletWithSpend.totalSpent,
            customColorStartHex = customColorStartHex,
            customColorEndHex = customColorEndHex,
            useCustomColor = useCustomColor,
            updatedAt = now,
            isDeleted = false
        )
        if (database != null) {
            database.withTransaction {
                eWalletDao.upsert(updated)
                if (abs(delta) >= 0.01) {
                    database.walletAdjustmentDao().upsert(
                        WalletAdjustmentEntity(
                            accountType = TransferEntity.TYPE_EWALLET,
                            accountId = walletWithSpend.eWallet.id,
                            amountDelta = delta,
                            title = if (delta > 0) "Added funds" else "Balance adjustment",
                            timestamp = now
                        )
                    )
                }
            }
        } else {
            eWalletDao.upsert(updated)
        }
        runCatching { onLocalMutation() }
    }

    suspend fun deleteEWallet(eWalletId: String) {
        eWalletDao.softDeleteById(eWalletId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
