package com.karta.budget.ui.wallets

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.ui.cards.CardsScreen
import com.karta.budget.ui.cash.CashScreen
import com.karta.budget.ui.cash.CashUiState
import com.karta.budget.ui.components.skeleton.WalletsSkeleton
import com.karta.budget.ui.ewallet.EWalletScreen
import com.karta.budget.ui.ewallet.EWalletUiState

@Composable
fun WalletsScreen(
    activeSubTab: WalletsSubTab,
    onSubTabSelected: (WalletsSubTab) -> Unit,
    cashUiState: CashUiState,
    cashCardLabel: String,
    cashColorStartHex: String?,
    cashColorEndHex: String?,
    cashUseCustomColor: Boolean,
    onUpdateCashCard: (String, String?, String?, Boolean) -> Unit,
    onOpenAddCash: () -> Unit,
    onDeleteCashEntry: (Long) -> Unit,
    eWalletUiState: EWalletUiState,
    onEWalletClick: (String) -> Unit,
    cardSummaries: List<CardSummary>,
    showAddDialog: Boolean,
    onOpenAddCardDialog: () -> Unit,
    onDismissAddCardDialog: () -> Unit,
    onCardClick: (Long) -> Unit,
    onAddCard: (
        cardName: String,
        lastFourDigits: String,
        spendingLimit: Double,
        accentHex: String,
        expirationDate: String,
        cardType: String,
        cutOffDay: Int?,
        dueDay: Int?,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) -> Unit,
    onDeleteCard: (Long) -> Unit,
    isInitialSyncing: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        WalletsSegmentedBar(
            selectedTab = activeSubTab,
            onSelectTab = onSubTabSelected,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )

        Crossfade(
            targetState = isInitialSyncing,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds(),
            label = "wallets_loading_crossfade"
        ) { loading ->
            if (loading) {
                WalletsSkeleton(
                    itemCount = 3,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            } else {
                when (activeSubTab) {
                    WalletsSubTab.EWALLETS -> EWalletScreen(
                        uiState = eWalletUiState,
                        onEWalletClick = onEWalletClick,
                        modifier = Modifier.fillMaxSize()
                    )

                    WalletsSubTab.CARDS -> CardsScreen(
                        summaries = cardSummaries,
                        showAddDialog = showAddDialog,
                        onOpenAddDialog = onOpenAddCardDialog,
                        onDismissAddDialog = onDismissAddCardDialog,
                        onCardClick = onCardClick,
                        onAddCard = onAddCard,
                        onDeleteCard = onDeleteCard,
                        modifier = Modifier.fillMaxSize()
                    )

                    WalletsSubTab.CASH -> CashScreen(
                        uiState = cashUiState,
                        cashCardLabel = cashCardLabel,
                        cashColorStartHex = cashColorStartHex,
                        cashColorEndHex = cashColorEndHex,
                        cashUseCustomColor = cashUseCustomColor,
                        onUpdateCashCard = onUpdateCashCard,
                        onOpenAddCash = onOpenAddCash,
                        onDeleteCashEntry = onDeleteCashEntry,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
