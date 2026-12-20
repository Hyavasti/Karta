package com.karta.budget.ui.subscriptions

import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.domain.model.BillingCycle
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.ui.components.PaymentMethodType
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
    val selectedPaymentType: PaymentMethodType = PaymentMethodType.CASH,
    val selectedCardId: Long? = null,
    val selectedEWalletId: String? = null,
    val cardSummaries: List<CardSummary> = emptyList(),
    val eWalletsWithSpend: List<EWalletWithSpend> = emptyList(),
    val serviceNameError: String? = null,
    val amountError: String? = null,
    val customDaysError: String? = null,
    val paymentMethodError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null
)
