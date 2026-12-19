package com.karta.budget.ui.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.SubscriptionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubscriptionsUiState(
    val subscriptions: List<SubscriptionEntity> = emptyList(),
    val cardTagsById: Map<Long, String> = emptyMap()
)

class SubscriptionsViewModel(
    private val subscriptionRepository: SubscriptionRepository,
    cardRepository: CardRepository
) : ViewModel() {

    val uiState: StateFlow<SubscriptionsUiState> =
        combine(
            subscriptionRepository.observeAllSubscriptions(),
            cardRepository.observeAllCards()
        ) { subscriptions, cards ->
            SubscriptionsUiState(
                subscriptions = subscriptions,
                cardTagsById = cards.associate { card ->
                    card.id to "${card.cardName} • ${card.lastFourDigits}"
                }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SubscriptionsUiState()
        )

    fun updateSubscription(subscription: SubscriptionEntity) {
        viewModelScope.launch {
            subscriptionRepository.saveSubscription(subscription)
        }
    }

    fun deleteSubscription(subscriptionId: Long) {
        viewModelScope.launch {
            subscriptionRepository.deleteSubscription(subscriptionId)
        }
    }

    companion object {
        fun provideFactory(
            subscriptionRepository: SubscriptionRepository,
            cardRepository: CardRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SubscriptionsViewModel::class.java)) {
                    return SubscriptionsViewModel(
                        subscriptionRepository = subscriptionRepository,
                        cardRepository = cardRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
