package com.karta.budget.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a payment card tracked in Karta with its spending limit and accent color.
 */
@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val cardName: String,
    val lastFourDigits: String,
    val spendingLimit: Double,
    val accentHex: String,
    val expirationDate: String = "",
    val cardType: String = TYPE_CREDIT,
    val cutOffDay: Int? = null,
    val dueDay: Int? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val customColorStartHex: String? = null,
    val customColorEndHex: String? = null,
    val useCustomColor: Boolean = false
) {
    val isDebit: Boolean
        get() = cardType == TYPE_DEBIT

    companion object {
        const val TYPE_CREDIT = "CREDIT"
        const val TYPE_DEBIT = "DEBIT"
    }
}
