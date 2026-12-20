package com.karta.budget.data.repository

import com.karta.budget.data.local.dao.EWalletDao
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.EWalletEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository managing E-Wallet accounts (GCash, PayMaya, GoTyme) and their live available balances.
 */
class EWalletRepository(
    private val eWalletDao: EWalletDao,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeAllEWallets(): Flow<List<EWalletEntity>> =
        eWalletDao.observeAllEWallets()

    fun observeAllEWalletsWithSpend(): Flow<List<EWalletWithSpend>> =
        eWalletDao.observeAllEWalletsWithSpend()

    suspend fun addEWallet(
        provider: String,
        label: String?,
        balance: Double
    ): String {
        val now = System.currentTimeMillis()
        val cleanedLabel = label?.trim()?.takeIf { it.isNotEmpty() }
        val wallet = EWalletEntity(
            provider = provider,
            label = cleanedLabel,
            balance = balance,
            createdAt = now,
            updatedAt = now,
            isDeleted = false
        )
        eWalletDao.upsert(wallet)
        runCatching { onLocalMutation() }
        return wallet.id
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

    suspend fun deleteEWallet(eWalletId: String) {
        eWalletDao.softDeleteById(eWalletId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
