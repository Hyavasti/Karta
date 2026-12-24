package com.karta.budget.ui.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.domain.model.CardDetail
import com.karta.budget.domain.model.CardSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CardsViewModel(
    private val cardRepository: CardRepository
) : ViewModel() {

    val cardSummaries: StateFlow<List<CardSummary>> =
        cardRepository.observeAllCardSummaries()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    fun observeCardDetail(cardId: Long): Flow<CardDetail?> =
        cardRepository.observeCardDetail(cardId)

    fun addCard(
        cardName: String,
        lastFourDigits: String,
        spendingLimit: Double,
        accentHex: String,
        expirationDate: String,
        cardType: String = CardEntity.TYPE_CREDIT,
        cutOffDay: Int? = null,
        dueDay: Int? = null,
        customColorStartHex: String? = null,
        customColorEndHex: String? = null,
        useCustomColor: Boolean = false
    ) {
        viewModelScope.launch {
            cardRepository.saveCard(
                CardEntity(
                    cardName = cardName,
                    lastFourDigits = lastFourDigits,
                    spendingLimit = spendingLimit,
                    accentHex = accentHex,
                    expirationDate = expirationDate,
                    cardType = cardType,
                    cutOffDay = if (cardType == CardEntity.TYPE_CREDIT) cutOffDay else null,
                    dueDay = if (cardType == CardEntity.TYPE_CREDIT) dueDay else null,
                    customColorStartHex = customColorStartHex,
                    customColorEndHex = customColorEndHex,
                    useCustomColor = useCustomColor
                )
            )
        }
    }

    fun updateCardColor(
        summary: CardSummary,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) {
        viewModelScope.launch {
            cardRepository.updateCardColor(
                card = summary.card,
                customColorStartHex = customColorStartHex,
                customColorEndHex = customColorEndHex,
                useCustomColor = useCustomColor
            )
        }
    }

    fun updateDebitCardBalance(summary: CardSummary, newBalance: Double) {
        viewModelScope.launch {
            cardRepository.updateDebitDisplayedBalance(summary, newBalance)
        }
    }

    fun updateCardDetails(
        summary: CardSummary,
        cardName: String,
        lastFourDigits: String,
        expirationDate: String,
        newLimitOrBalance: Double,
        cutOffDay: Int?,
        dueDay: Int?,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) {
        viewModelScope.launch {
            val isDebit = summary.card.isDebit
            val resolvedLimit = if (isDebit) {
                newLimitOrBalance + summary.totalSpent
            } else {
                newLimitOrBalance
            }
            cardRepository.updateCardDetails(
                summary = summary,
                updatedCard = summary.card.copy(
                    cardName = cardName.trim(),
                    lastFourDigits = lastFourDigits.trim(),
                    expirationDate = expirationDate.trim(),
                    spendingLimit = resolvedLimit,
                    cutOffDay = if (isDebit) null else cutOffDay,
                    dueDay = if (isDebit) null else dueDay,
                    customColorStartHex = customColorStartHex,
                    customColorEndHex = customColorEndHex,
                    useCustomColor = useCustomColor
                ),
                newDisplayedBalanceOrLimit = newLimitOrBalance
            )
        }
    }

    fun deleteCard(cardId: Long) {
        viewModelScope.launch {
            cardRepository.deleteCard(cardId)
        }
    }

    companion object {
        fun provideFactory(
            cardRepository: CardRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(CardsViewModel::class.java)) {
                    return CardsViewModel(cardRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
