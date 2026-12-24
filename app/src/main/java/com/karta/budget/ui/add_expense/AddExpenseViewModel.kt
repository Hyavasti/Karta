package com.karta.budget.ui.add_expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.CashRepository
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.data.repository.ExpenseRepository
import com.karta.budget.data.repository.SplitRepository
import com.karta.budget.data.repository.WishlistRepository
import com.karta.budget.domain.ExpenseCategoryClassifier
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.PaymentMethodType
import com.karta.budget.ui.overview.AffordabilityCalculator
import com.karta.budget.ui.overview.ImpulsePaymentSelection
import com.karta.budget.ui.settings.UserPreferencesRepository
import java.util.Locale
import java.util.UUID
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AddExpenseViewModel(
    private val expenseRepository: ExpenseRepository,
    private val cardRepository: CardRepository,
    private val cashRepository: CashRepository,
    private val eWalletRepository: EWalletRepository,
    private val splitRepository: SplitRepository,
    private val wishlistRepository: WishlistRepository,
    private val preferencesRepository: UserPreferencesRepository? = null
) : ViewModel() {

    private val _state = MutableStateFlow(AddExpenseState())
    val state: StateFlow<AddExpenseState> = _state.asStateFlow()
    private var pendingProviderToMatch: String? = null

    init {
        viewModelScope.launch {
            cardRepository.observeAllCardSummaries().collect { summaries ->
                _state.update {
                    it.copy(
                        cardSummaries = summaries,
                        availableCards = summaries.map { summary -> summary.card }
                    )
                }
            }
        }
        viewModelScope.launch {
            cashRepository.observeAvailableCashBalance().collect { balance ->
                _state.update { it.copy(availableCashBalance = balance) }
            }
        }
        viewModelScope.launch {
            eWalletRepository.observeAllEWalletsWithSpend().collect { wallets ->
                _state.update { current ->
                    val providerToMatch = pendingProviderToMatch
                    if (providerToMatch != null && current.selectedEWalletId == null) {
                        val matched = findMatchingEWallet(wallets, providerToMatch)
                        pendingProviderToMatch = null
                        current.copy(
                            availableEWallets = wallets,
                            selectedPaymentType = PaymentMethodType.EWALLET,
                            selectedEWalletId = matched?.eWallet?.id,
                            selectedCardId = null,
                            paymentMethodError = null
                        )
                    } else {
                        current.copy(availableEWallets = wallets)
                    }
                }
            }
        }
    }

    fun onAmountChange(input: String) {
        val sanitized = InputSanitizers.sanitizeDecimalAmount(input)
        _state.update { it.copy(amountInput = sanitized, amountError = null) }
    }

    fun onTitleChange(input: String) {
        val sanitized = InputSanitizers.sanitizeExpenseTitle(input)
        _state.update { it.copy(titleInput = sanitized, titleError = null) }
    }

    fun onDateSelected(dateStartMillis: Long) {
        _state.update { it.copy(selectedDateMillis = dateStartMillis) }
    }

    fun proceedToStepTwo() {
        val current = _state.value
        val amountError = InputSanitizers.validateDecimalAmount(
            input = current.amountInput,
            emptyMessage = "Price is required"
        )
        val trimmedTitle = current.titleInput.trim()
        val titleError = if (trimmedTitle.isBlank()) "Description is required" else null

        if (amountError != null || titleError != null) {
            _state.update { it.copy(amountError = amountError, titleError = titleError) }
            return
        }

        val totalAmount = current.amountInput.toDoubleOrNull() ?: 0.0
        val friendsTotal = if (current.isSplitEnabled) current.splitShares.sumOf { it.amount } else 0.0
        val requiredAmount = AffordabilityCalculator.roundCentavos((totalAmount - friendsTotal).coerceAtLeast(0.0))

        val validCardId = current.selectedCardId?.takeIf { cardId ->
            val summary = current.cardSummaries.firstOrNull { it.card.id == cardId }
            summary != null && summary.remainingLimit >= requiredAmount
        }
        val validEWalletId = current.selectedEWalletId?.takeIf { walletId ->
            val wallet = current.availableEWallets.firstOrNull { it.eWallet.id == walletId }
            wallet != null && wallet.availableBalance >= requiredAmount
        }

        viewModelScope.launch {
            val suggestedCategory = if (!current.hasUserManuallyPickedCategory) {
                runCatching {
                    ExpenseCategoryClassifier.suggestCategory(
                        title = trimmedTitle,
                        lookupHistoryCategory = expenseRepository::findLatestCategoryForTitle
                    )
                }.getOrNull()
            } else {
                null
            }

            _state.update { latest ->
                val resolvedCategory = if (!latest.hasUserManuallyPickedCategory && suggestedCategory != null) {
                    suggestedCategory
                } else {
                    latest.selectedCategory
                }
                val autoDetected = !latest.hasUserManuallyPickedCategory && suggestedCategory != null
                latest.copy(
                    step = AddExpenseStep.CLASSIFY_AND_CARD,
                    selectedCardId = validCardId,
                    selectedEWalletId = validEWalletId,
                    selectedCategory = resolvedCategory,
                    isCategoryAutoDetected = autoDetected,
                    customCategoryInput = if (resolvedCategory == ExpenseCategory.OTHER) {
                        latest.customCategoryInput
                    } else {
                        ""
                    }
                )
            }
        }
    }

    fun backToStepOne() {
        _state.update { it.copy(step = AddExpenseStep.DETAILS, saveError = null) }
    }

    fun onCategorySelected(category: ExpenseCategory) {
        _state.update {
            it.copy(
                selectedCategory = category,
                hasUserManuallyPickedCategory = true,
                isCategoryAutoDetected = false,
                customCategoryInput = if (category == ExpenseCategory.OTHER) it.customCategoryInput else ""
            )
        }
    }

    fun onCustomCategoryChange(input: String) {
        _state.update { it.copy(customCategoryInput = input) }
    }

    fun onPaymentTypeSelected(type: PaymentMethodType) {
        _state.update {
            it.copy(
                selectedPaymentType = type,
                selectedCardId = null,
                selectedEWalletId = null,
                paymentMethodError = null,
                saveError = null
            )
        }
    }

    fun onCardSelected(cardId: Long?) {
        _state.update {
            it.copy(
                selectedPaymentType = if (cardId != null) PaymentMethodType.CARD else PaymentMethodType.CASH,
                selectedCardId = cardId,
                selectedEWalletId = null,
                paymentMethodError = null,
                saveError = null
            )
        }
    }

    fun onEWalletSelected(eWalletId: String?) {
        _state.update {
            it.copy(
                selectedPaymentType = if (eWalletId != null) PaymentMethodType.EWALLET else PaymentMethodType.CASH,
                selectedEWalletId = eWalletId,
                selectedCardId = null,
                paymentMethodError = null,
                saveError = null
            )
        }
    }

    fun dismissInsufficientFundsDialog() {
        _state.update { it.copy(insufficientFundsInfo = null) }
    }

    fun onToggleSplit(enabled: Boolean) {
        _state.update {
            it.copy(
                isSplitEnabled = enabled,
                splitInputError = null,
                saveError = null
            )
        }
    }

    fun onSplitFriendNameChange(input: String) {
        val sanitized = InputSanitizers.sanitizeDisplayName(input)
        _state.update { it.copy(splitFriendNameInput = sanitized, splitInputError = null) }
    }

    fun onSplitFriendAmountChange(input: String) {
        val sanitized = InputSanitizers.sanitizeDecimalAmount(input)
        _state.update { it.copy(splitFriendAmountInput = sanitized, splitInputError = null) }
    }

    fun addSplitShare() {
        val current = _state.value
        val name = current.splitFriendNameInput.trim()
        val amount = current.splitFriendAmountInput.toDoubleOrNull()
        val total = current.amountInput.toDoubleOrNull() ?: 0.0
        val existingSum = current.splitShares.sumOf { it.amount }

        val error = when {
            name.isBlank() -> "Friend name is required"
            amount == null || amount < 1.0 -> "Enter a valid share (>= 1)"
            existingSum + amount >= total -> "Friends' shares must leave at least 1 for you"
            else -> null
        }

        if (error != null) {
            _state.update { it.copy(splitInputError = error) }
            return
        }

        _state.update {
            it.copy(
                splitShares = it.splitShares + SplitShareDraft(
                    id = UUID.randomUUID().toString(),
                    personName = name,
                    amount = amount!!
                ),
                splitFriendNameInput = "",
                splitFriendAmountInput = "",
                splitInputError = null,
                saveError = null
            )
        }
    }

    fun removeSplitShare(id: String) {
        _state.update {
            it.copy(
                splitShares = it.splitShares.filterNot { share -> share.id == id },
                saveError = null
            )
        }
    }

    fun prefillFromSimulator(
        amount: Double,
        title: String,
        paymentSelection: ImpulsePaymentSelection
    ) {
        val formatted = String.format(Locale.US, "%.2f", amount.coerceAtLeast(1.0))
        val sanitizedPrice = InputSanitizers.sanitizeDecimalAmount(formatted)
        _state.update { current ->
            val (resolvedType, resolvedCardId, resolvedEWalletId) =
                resolvePaymentSelection(current, paymentSelection)
            current.copy(
                step = AddExpenseStep.DETAILS,
                pendingWishlistItemId = null,
                titleInput = InputSanitizers.sanitizeExpenseTitle(title),
                amountInput = sanitizedPrice,
                selectedPaymentType = resolvedType,
                selectedCardId = resolvedCardId,
                selectedEWalletId = resolvedEWalletId,
                amountError = null,
                titleError = null,
                paymentMethodError = null
            )
        }
    }

    private fun resolvePaymentSelection(
        current: AddExpenseState,
        paymentSelection: ImpulsePaymentSelection?
    ): Triple<PaymentMethodType, Long?, String?> {
        return when (paymentSelection) {
            is ImpulsePaymentSelection.Card -> {
                val exists = current.availableCards.any { it.id == paymentSelection.cardId }
                if (exists) {
                    Triple(PaymentMethodType.CARD, paymentSelection.cardId, null)
                } else {
                    Triple(PaymentMethodType.CASH, null, null)
                }
            }
            is ImpulsePaymentSelection.EWallet -> {
                val exists = current.availableEWallets.any { it.eWallet.id == paymentSelection.eWalletId }
                if (exists) {
                    Triple(PaymentMethodType.EWALLET, null, paymentSelection.eWalletId)
                } else {
                    Triple(PaymentMethodType.CASH, null, null)
                }
            }
            ImpulsePaymentSelection.Cash, null -> Triple(PaymentMethodType.CASH, null, null)
        }
    }

    fun prefillForWishlist(
        wishlistItemId: String,
        title: String,
        price: Double,
        paymentSelection: ImpulsePaymentSelection? = null
    ) {
        val formatted = String.format(Locale.US, "%.2f", price.coerceAtLeast(1.0))
        val sanitizedPrice = InputSanitizers.sanitizeDecimalAmount(formatted)
        _state.update { current ->
            val (resolvedType, resolvedCardId, resolvedEWalletId) =
                resolvePaymentSelection(current, paymentSelection)
            current.copy(
                step = AddExpenseStep.DETAILS,
                pendingWishlistItemId = wishlistItemId,
                titleInput = InputSanitizers.sanitizeExpenseTitle(title),
                amountInput = sanitizedPrice,
                selectedPaymentType = resolvedType,
                selectedCardId = resolvedCardId,
                selectedEWalletId = resolvedEWalletId,
                amountError = null,
                titleError = null,
                paymentMethodError = null
            )
        }
    }

    fun prefillFromNotification(amount: Double, note: String?, provider: String) {
        val coerced = amount.coerceAtLeast(1.0)
        val formattedAmount = String.format(Locale.US, "%.2f", coerced)
        val sanitizedAmount = InputSanitizers.sanitizeDecimalAmount(formattedAmount)
        val sanitizedTitle = InputSanitizers.sanitizeExpenseTitle(note.orEmpty())
        _state.update { current ->
            val matchedWallet = findMatchingEWallet(current.availableEWallets, provider)
            pendingProviderToMatch = if (current.availableEWallets.isEmpty()) provider else null
            current.copy(
                step = AddExpenseStep.DETAILS,
                amountInput = sanitizedAmount,
                titleInput = sanitizedTitle,
                selectedPaymentType = PaymentMethodType.EWALLET,
                selectedEWalletId = matchedWallet?.eWallet?.id,
                selectedCardId = null,
                amountError = null,
                titleError = null,
                paymentMethodError = null,
                saveError = null
            )
        }
    }

    private fun findMatchingEWallet(
        wallets: List<EWalletWithSpend>,
        provider: String
    ): EWalletWithSpend? {
        val normalized = provider.trim()
        if (normalized.isEmpty()) return null
        return wallets.firstOrNull { wallet ->
            wallet.eWallet.provider.equals(normalized, ignoreCase = true) ||
                wallet.eWallet.displayName().contains(normalized, ignoreCase = true) ||
                (normalized.equals("Maya", ignoreCase = true) &&
                    wallet.eWallet.provider.equals("PayMaya", ignoreCase = true))
        }
    }

    fun saveExpense(onSaved: () -> Unit) {
        val current = _state.value
        if (current.isSaving) return

        val totalAmount = current.amountInput.toDoubleOrNull()
        if (totalAmount == null || totalAmount < 1.0 || current.titleInput.trim().isBlank()) {
            _state.update { it.copy(step = AddExpenseStep.DETAILS) }
            return
        }

        val friendsTotal = if (current.isSplitEnabled) {
            current.splitShares.sumOf { it.amount }
        } else {
            0.0
        }
        val yourShare = AffordabilityCalculator.roundCentavos(totalAmount - friendsTotal)
        if (yourShare < 1.0) {
            _state.update { it.copy(saveError = "Friends' shares must be less than total price") }
            return
        }
        val amount = yourShare

        if (current.selectedPaymentType == PaymentMethodType.CARD && current.selectedCardId == null) {
            _state.update { it.copy(paymentMethodError = "Select a card") }
            return
        }
        if (current.selectedPaymentType == PaymentMethodType.EWALLET && current.selectedEWalletId == null) {
            _state.update { it.copy(paymentMethodError = "Select an e-wallet") }
            return
        }

        val (paymentLabel, availableBalance) = when (current.selectedPaymentType) {
            PaymentMethodType.EWALLET -> {
                val wallet = current.availableEWallets.firstOrNull { it.eWallet.id == current.selectedEWalletId }
                val label = wallet?.let { "${it.eWallet.displayName()} balance" } ?: "e-wallet balance"
                label to (wallet?.availableBalance ?: 0.0)
            }
            PaymentMethodType.CARD -> {
                val summary = current.cardSummaries.firstOrNull { it.card.id == current.selectedCardId }
                val label = summary?.let {
                    if (it.card.isDebit) "${it.card.cardName} balance" else "${it.card.cardName} limit"
                } ?: "card limit"
                label to (summary?.remainingLimit ?: 0.0)
            }
            PaymentMethodType.CASH -> "Cash balance" to current.availableCashBalance
        }

        if (amount > availableBalance) {
            _state.update {
                it.copy(
                    insufficientFundsInfo = InsufficientFundsInfo(
                        expenseAmount = amount,
                        paymentMethodLabel = paymentLabel,
                        availableBalance = availableBalance
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, saveError = null) }
            try {
                val zone = ZoneId.systemDefault()
                val chosenDate = Instant.ofEpochMilli(current.selectedDateMillis)
                    .atZone(zone)
                    .toLocalDate()
                val expenseTimestamp = if (chosenDate == LocalDate.now(zone)) {
                    System.currentTimeMillis()
                } else {
                    chosenDate.atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
                }

                val resolvedCategory = if (!current.hasUserManuallyPickedCategory) {
                    runCatching {
                        ExpenseCategoryClassifier.suggestCategory(
                            title = current.titleInput.trim(),
                            lookupHistoryCategory = expenseRepository::findLatestCategoryForTitle
                        )
                    }.getOrDefault(current.selectedCategory)
                } else {
                    current.selectedCategory
                }

                val customLabel = if (resolvedCategory == ExpenseCategory.OTHER) {
                    current.customCategoryInput.trim().takeIf { it.isNotEmpty() }
                } else {
                    null
                }

                val splitList = if (current.isSplitEnabled && current.splitShares.isNotEmpty()) {
                    current.splitShares.map {
                        it.personName to AffordabilityCalculator.roundCentavos(it.amount)
                    }
                } else {
                    emptyList()
                }

                expenseRepository.saveExpenseAtomically(
                    expense = ExpenseEntity(
                        title = current.titleInput.trim(),
                        amount = amount,
                        category = resolvedCategory,
                        timestamp = expenseTimestamp,
                        cardId = current.selectedCardId,
                        eWalletId = current.selectedEWalletId,
                        customCategoryLabel = customLabel
                    ),
                    splitShares = splitList,
                    wishlistItemId = current.pendingWishlistItemId
                )

                preferencesRepository?.setLastPaymentMethod(
                    paymentType = current.selectedPaymentType.name,
                    cardId = current.selectedCardId,
                    eWalletId = current.selectedEWalletId
                )

                _state.value = AddExpenseState(
                    availableCards = current.availableCards,
                    cardSummaries = current.cardSummaries,
                    availableEWallets = current.availableEWallets,
                    availableCashBalance = current.availableCashBalance
                )
                onSaved()
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        saveError = "Couldn't save this expense. Please try again."
                    )
                }
            }
        }
    }

    fun reset() {
        val current = _state.value
        _state.value = AddExpenseState(
            availableCards = current.availableCards,
            cardSummaries = current.cardSummaries,
            availableEWallets = current.availableEWallets,
            availableCashBalance = current.availableCashBalance
        )
    }

    companion object {
        fun provideFactory(
            expenseRepository: ExpenseRepository,
            cardRepository: CardRepository,
            cashRepository: CashRepository,
            eWalletRepository: EWalletRepository,
            splitRepository: SplitRepository,
            wishlistRepository: WishlistRepository,
            preferencesRepository: UserPreferencesRepository? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AddExpenseViewModel::class.java)) {
                    return AddExpenseViewModel(
                        expenseRepository = expenseRepository,
                        cardRepository = cardRepository,
                        cashRepository = cashRepository,
                        eWalletRepository = eWalletRepository,
                        splitRepository = splitRepository,
                        wishlistRepository = wishlistRepository,
                        preferencesRepository = preferencesRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
