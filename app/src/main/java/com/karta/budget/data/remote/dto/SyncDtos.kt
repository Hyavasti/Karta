package com.karta.budget.data.remote.dto

data class AuthRequest(
    val username: String,
    val syncPin: String,
    val mode: String
)

data class AuthResponse(
    val accountId: String,
    val username: String,
    val sessionToken: String? = null
)

data class LogoutResponse(
    val success: Boolean
)

data class CardSyncDto(
    val id: Long,
    val cardName: String,
    val lastFourDigits: String,
    val spendingLimit: Double,
    val accentHex: String,
    val expirationDate: String,
    val cardType: String = "CREDIT",
    val cutOffDay: Int? = null,
    val dueDay: Int? = null,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val customColorStartHex: String? = null,
    val customColorEndHex: String? = null,
    val useCustomColor: Boolean = false
)

data class EWalletSyncDto(
    val id: String,
    val provider: String,
    val label: String?,
    val balance: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val customColorStartHex: String? = null,
    val customColorEndHex: String? = null,
    val useCustomColor: Boolean = false
)

data class ExpenseSyncDto(
    val id: Long,
    val title: String,
    val amount: Double,
    val category: String,
    val timestamp: Long,
    val cardId: Long?,
    val eWalletId: String? = null,
    val customCategoryLabel: String?,
    val updatedAt: Long,
    val isDeleted: Boolean
)

data class CashEntrySyncDto(
    val id: Long,
    val amount: Double,
    val source: String?,
    val timestamp: Long,
    val updatedAt: Long,
    val isDeleted: Boolean
)

data class SubscriptionSyncDto(
    val id: Long,
    val serviceName: String,
    val amount: Double,
    val billingCycle: String,
    val nextBillingTimestamp: Long,
    val reminderDaysBefore: Int,
    val cardId: Long?,
    val eWalletId: String? = null,
    val customIntervalDays: Int?,
    val updatedAt: Long,
    val isDeleted: Boolean
)

data class TransferSyncDto(
    val id: String,
    val fromType: String,
    val fromId: String?,
    val toType: String,
    val toId: String?,
    val amount: Double,
    val feeAmount: Double,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val customColorStartHex: String? = null,
    val customColorEndHex: String? = null,
    val useCustomColor: Boolean = false
)

data class WishlistSyncDto(
    val id: String,
    val itemName: String,
    val price: Double,
    val category: String,
    val status: String,
    val unlockAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val customColorStartHex: String? = null,
    val customColorEndHex: String? = null,
    val useCustomColor: Boolean = false
)

data class SplitSyncDto(
    val id: String,
    val expenseId: Long,
    val personName: String,
    val owedAmount: Double,
    val isPaid: Boolean,
    val paidToType: String?,
    val paidToId: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val customColorStartHex: String? = null,
    val customColorEndHex: String? = null,
    val useCustomColor: Boolean = false
)

data class SyncPushRequest(
    val cards: List<CardSyncDto>,
    val eWallets: List<EWalletSyncDto> = emptyList(),
    val expenses: List<ExpenseSyncDto>,
    val cashEntries: List<CashEntrySyncDto>,
    val subscriptions: List<SubscriptionSyncDto>,
    val transfers: List<TransferSyncDto> = emptyList(),
    val wishlist: List<WishlistSyncDto> = emptyList(),
    val splits: List<SplitSyncDto> = emptyList()
)

data class SyncPushCountsDto(
    val cards: Int,
    val eWallets: Int = 0,
    val expenses: Int,
    val cashEntries: Int,
    val subscriptions: Int,
    val transfers: Int = 0,
    val wishlist: Int = 0,
    val splits: Int = 0
)

data class SyncPushResponse(
    val syncedAt: Long,
    val counts: SyncPushCountsDto
)

data class SyncPullRequest(
    val lastPulledAt: Long
)

data class SyncPullResponse(
    val accountId: String,
    val pulledAt: Long,
    val cards: List<CardSyncDto>,
    val eWallets: List<EWalletSyncDto> = emptyList(),
    val expenses: List<ExpenseSyncDto>,
    val cashEntries: List<CashEntrySyncDto>,
    val subscriptions: List<SubscriptionSyncDto>,
    val transfers: List<TransferSyncDto> = emptyList(),
    val wishlist: List<WishlistSyncDto> = emptyList(),
    val splits: List<SplitSyncDto> = emptyList()
)
