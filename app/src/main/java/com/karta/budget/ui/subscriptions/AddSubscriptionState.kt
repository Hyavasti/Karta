package com.karta.budget.ui.subscriptions

import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.data.local.entity.EWalletEntity
import com.karta.budget.domain.model.BillingCycle
import java.time.LocalDate
import java.time.ZoneId

data class AddSubscriptionState(
    val serviceNameInput: String = "",
    val amountInput: String = "",
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val customDaysInput: String = "30",
    val nextBillingTimestamp: Long = LocalDate.now()
        .plusMonths(1)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli(),
    val reminderDaysBefore: Int = 3,
    val selectedCardId: Long? = null,
    val selectedEWalletId: String? = null,
    val availableCards: List<CardEntity> = emptyList(),
    val availableEWallets: List<EWalletEntity> = emptyList(),
    val serviceNameError: String? = null,
    val amountError: String? = null,
    val customDaysError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null
)
