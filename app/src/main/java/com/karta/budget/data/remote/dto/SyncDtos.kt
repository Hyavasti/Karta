package com.karta.budget.data.remote.dto

data class AuthRequest(
    val username: String,
    val syncPin: String,
    val mode: String
)

data class AuthResponse(
    val accountId: String,
    val username: String
)

data class CardSyncDto(
    val id: Long,
    val cardName: String,
    val lastFourDigits: String,
    val spendingLimit: Double,
    val accentHex: String,
    val expirationDate: String
)

data class ExpenseSyncDto(
    val id: Long,
    val title: String,
    val amount: Double,
    val category: String,
    val timestamp: Long,
    val cardId: Long?,
    val customCategoryLabel: String?
)

data class CashEntrySyncDto(
    val id: Long,
    val amount: Double,
    val source: String?,
    val timestamp: Long
)

data class SubscriptionSyncDto(
    val id: Long,
    val serviceName: String,
    val amount: Double,
    val billingCycle: String,
    val nextBillingTimestamp: Long,
    val reminderDaysBefore: Int,
    val cardId: Long?,
    val customIntervalDays: Int?
)

data class SyncPushRequest(
    val accountId: String,
    val syncPin: String,
    val cards: List<CardSyncDto>,
    val expenses: List<ExpenseSyncDto>,
    val cashEntries: List<CashEntrySyncDto>,
    val subscriptions: List<SubscriptionSyncDto>
)

data class SyncPushCountsDto(
    val cards: Int,
    val expenses: Int,
    val cashEntries: Int,
    val subscriptions: Int
)

data class SyncPushResponse(
    val syncedAt: Long,
    val counts: SyncPushCountsDto
)

data class SyncPullRequest(
    val accountId: String,
    val syncPin: String
)

data class SyncPullResponse(
    val accountId: String,
    val pulledAt: Long,
    val cards: List<CardSyncDto>,
    val expenses: List<ExpenseSyncDto>,
    val cashEntries: List<CashEntrySyncDto>,
    val subscriptions: List<SubscriptionSyncDto>
)
