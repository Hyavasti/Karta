package com.karta.budget.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Represents an item in the 24-hour impulse cooling list.
 */
@Entity(tableName = "wishlist")
data class WishlistEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val itemName: String,
    val price: Double,
    val category: String,
    val status: String = STATUS_COOLING, // "COOLING", "BOUGHT", "SKIPPED"
    val unlockAt: Long,
    val reasonTag: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
) {
    companion object {
        const val STATUS_COOLING = "COOLING"
        const val STATUS_BOUGHT = "BOUGHT"
        const val STATUS_SKIPPED = "SKIPPED"
        const val COOLING_DURATION_MILLIS = 24L * 60L * 60L * 1000L
    }
}
