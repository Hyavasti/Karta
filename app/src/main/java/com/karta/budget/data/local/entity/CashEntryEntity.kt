package com.karta.budget.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Represents a cash-in inflow entry (e.g., Salary, Allowance, Gift) stored locally.
 */
@Entity(
    tableName = "cash_entries",
    indices = [
        Index(value = ["timestamp"])
    ]
)
data class CashEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val amount: Double,
    val source: String? = null,
    val timestamp: Long,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
