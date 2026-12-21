package com.karta.budget.data.notification

data class PendingNotificationDraft(
    val amount: Double,
    val note: String?,
    val provider: String,
    val eventId: Long = System.nanoTime()
)
