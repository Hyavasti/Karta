package com.karta.budget.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.karta.budget.domain.model.ExpenseCategory

/**
 * Represents a single expense entry. Deleting the linked card sets [cardId] to null
 * so historical spend records are preserved.
 */
@Entity(
    tableName = "expenses",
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
        Index(value = ["timestamp"]),
        Index(value = ["category"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val amount: Double,
    val category: ExpenseCategory,
    val timestamp: Long,
    val cardId: Long? = null,
    val eWalletId: String? = null,
    val customCategoryLabel: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
