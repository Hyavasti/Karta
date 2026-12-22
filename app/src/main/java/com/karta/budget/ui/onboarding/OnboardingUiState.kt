package com.karta.budget.ui.onboarding

import com.karta.budget.ui.settings.BudgetCycleType

data class QuickWalletDraft(
    val provider: String,
    val displayName: String,
    val enabled: Boolean = false,
    val balanceInput: String = ""
)

data class OnboardingUiState(
    val currentStep: Int = 0,
    val budgetCycleType: BudgetCycleType = BudgetCycleType.END_OF_MONTH,
    val customPaydayDayInput: String = "",
    val startingCashInput: String = "",
    val quickWallets: List<QuickWalletDraft> = listOf(
        QuickWalletDraft(provider = "GCash", displayName = "GCash"),
        QuickWalletDraft(provider = "PayMaya", displayName = "Maya"),
        QuickWalletDraft(provider = "GoTyme", displayName = "GoTyme")
    ),
    val smartCaptureEnabled: Boolean = false,
    val isSaving: Boolean = false
)
