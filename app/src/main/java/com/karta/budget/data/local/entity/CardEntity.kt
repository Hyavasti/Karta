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
    val cutOffDay: Int? = null,
    val dueDay: Int? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
