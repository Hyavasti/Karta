package com.karta.budget.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Represents a user e-wallet account (GCash, PayMaya, or GoTyme) with an optional custom label.
 */
@Entity(tableName = "ewallets")
data class EWalletEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val provider: String,
    val label: String? = null,
    val balance: Double,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val customColorStartHex: String? = null,
    val customColorEndHex: String? = null,
    val useCustomColor: Boolean = false
) {
    fun displayName(): String = if (label.isNullOrBlank()) provider else "$provider • $label"

    companion object {
        val PROVIDERS = listOf("GCash", "PayMaya", "GoTyme")
    }
}
