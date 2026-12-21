package com.karta.budget.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Represents a friend's share of a split bill ("Split & Owe" tracker).
 */
@Entity(tableName = "splits")
data class SplitEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val expenseId: Long,
    val personName: String,
    val owedAmount: Double,
    val isPaid: Boolean = false,
    val paidToType: String? = null, // "CASH" or "EWALLET"
    val paidToId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
