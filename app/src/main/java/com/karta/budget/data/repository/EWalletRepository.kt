package com.karta.budget.data.repository

import com.karta.budget.data.local.dao.EWalletDao
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.dao.SubscriptionDao
import com.karta.budget.data.local.entity.EWalletEntity
import com.karta.budget.domain.model.EWalletDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Repository managing E-Wallet accounts (GCash, PayMaya, GoTyme) and their live available balances.
 */
class EWalletRepository(
    private val eWalletDao: EWalletDao,
    private val expenseDao: ExpenseDao,
    private val subscriptionDao: SubscriptionDao,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeAllEWallets(): Flow<List<EWalletEntity>> =
        eWalletDao.observeAllEWallets()

    fun observeAllEWalletsWithSpend(): Flow<List<EWalletWithSpend>> =
        eWalletDao.observeAllEWalletsWithSpend()

    fun observeEWalletDetail(eWalletId: String): Flow<EWalletDetail?> =
        combine(
            eWalletDao.observeEWalletWithSpend(eWalletId),
            subscriptionDao.observeSubscriptionsForEWallet(eWalletId),
            expenseDao.observeExpensesForEWallet(eWalletId)
        ) { walletWithSpend, subscriptions, expenses ->
            walletWithSpend?.let {
                EWalletDetail(
                    walletWithSpend = it,
                    subscriptions = subscriptions,
                    expenses = expenses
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
        eWalletDao.upsert(wallet)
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
        val updated = walletWithSpend.eWallet.copy(
            balance = newDisplayedBalance + walletWithSpend.totalSpent,
            updatedAt = now,
            isDeleted = false
        )
        eWalletDao.upsert(updated)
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
        val cleanedLabel = label?.trim()?.takeIf { it.isNotEmpty() }
        val updated = walletWithSpend.eWallet.copy(
            provider = provider,
            label = cleanedLabel,
            balance = newDisplayedBalance + walletWithSpend.totalSpent,
            customColorStartHex = customColorStartHex,
            customColorEndHex = customColorEndHex,
            useCustomColor = useCustomColor,
            updatedAt = System.currentTimeMillis(),
            isDeleted = false
        )
        eWalletDao.upsert(updated)
        runCatching { onLocalMutation() }
    }

    suspend fun deleteEWallet(eWalletId: String) {
        eWalletDao.softDeleteById(eWalletId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
