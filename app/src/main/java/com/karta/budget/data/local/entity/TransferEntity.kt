package com.karta.budget.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Represents a wallet-to-wallet transfer (or card repayment) excluded from spending charts.
 */
@Entity(tableName = "transfers")
data class TransferEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val fromType: String, // "CASH" or "EWALLET"
    val fromId: String? = null,
    val toType: String, // "CASH", "EWALLET", or "CARD"
    val toId: String? = null,
    val amount: Double,
    val feeAmount: Double = 0.0,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
) {
    companion object {
        const val TYPE_CASH = "CASH"
        const val TYPE_EWALLET = "EWALLET"
        const val TYPE_CARD = "CARD"
    }
}
