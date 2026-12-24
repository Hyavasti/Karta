package com.karta.budget.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Local ledger entry recording manual balance top-ups or adjustments on Cards and E-Wallets
 * so transaction history reflects all inflows and outflows.
 */
@Entity(
    tableName = "wallet_adjustments",
    indices = [Index(value = ["accountType", "accountId"])]
)
data class WalletAdjustmentEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val accountType: String, // "CARD" or "EWALLET"
    val accountId: String,
    val amountDelta: Double,
    val title: String,
    val timestamp: Long = System.currentTimeMillis()
)
