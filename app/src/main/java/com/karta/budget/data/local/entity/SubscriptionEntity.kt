package com.karta.budget.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.karta.budget.domain.model.BillingCycle

/**
 * Represents a recurring subscription billed to a [CardEntity] or Cash ([cardId] = null).
 * Deleting a linked card sets [cardId] to null so the reminder is preserved.
 */
@Entity(
    tableName = "subscriptions",
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = EWalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["eWalletId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["cardId"]),
        Index(value = ["eWalletId"]),
        Index(value = ["nextBillingTimestamp"])
    ]
)
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val serviceName: String,
    val amount: Double,
    val billingCycle: BillingCycle,
    val nextBillingTimestamp: Long,
    val reminderDaysBefore: Int,
    val cardId: Long? = null,
    val eWalletId: String? = null,
    val customIntervalDays: Int? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
