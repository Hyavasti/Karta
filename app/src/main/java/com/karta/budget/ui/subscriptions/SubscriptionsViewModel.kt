package com.karta.budget.ui.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.data.repository.SubscriptionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubscriptionsUiState(
    val subscriptions: List<SubscriptionEntity> = emptyList(),
    val cardTagsById: Map<Long, String> = emptyMap(),
    val eWalletTagsById: Map<String, String> = emptyMap()
)

class SubscriptionsViewModel(
    private val subscriptionRepository: SubscriptionRepository,
    cardRepository: CardRepository,
    eWalletRepository: EWalletRepository
) : ViewModel() {

    val uiState: StateFlow<SubscriptionsUiState> =
        combine(
            subscriptionRepository.observeAllSubscriptions(),
            cardRepository.observeAllCards(),
            eWalletRepository.observeAllEWallets()
        ) { subscriptions, cards, eWallets ->
            SubscriptionsUiState(
                subscriptions = subscriptions,
                cardTagsById = cards.associate { card ->
                    card.id to "${card.cardName} • ${card.lastFourDigits}"
                },
                eWalletTagsById = eWallets.associate { wallet ->
                    wallet.id to wallet.displayName()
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
            cardRepository: CardRepository,
            eWalletRepository: EWalletRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SubscriptionsViewModel::class.java)) {
                    return SubscriptionsViewModel(
                        subscriptionRepository = subscriptionRepository,
                        cardRepository = cardRepository,
                        eWalletRepository = eWalletRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
