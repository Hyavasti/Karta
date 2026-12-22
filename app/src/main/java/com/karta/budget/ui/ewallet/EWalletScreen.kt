package com.karta.budget.ui.ewallet

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.ui.components.skeleton.WalletsSkeleton
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.wallets.KartaWalletCard
import com.karta.budget.ui.wallets.WalletCardThemes
import com.karta.budget.ui.wallets.cardScrollCarouselEffect

@Composable
fun EWalletScreen(
    uiState: EWalletUiState,
    onEWalletClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val currency = LocalAppCurrency.current

    LaunchedEffect(Unit) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "ewallets_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "E-Wallets",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "GCash, PayMaya & GoTyme balances",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "ewallets_overview") {
            EWalletOverviewCard(
                totalWallets = uiState.wallets.size,
                totalBalance = uiState.totalBalance,
                totalSpent = uiState.totalSpent
            )
        }

        if (uiState.isLoading) {
            item(key = "ewallets_loading") {
                WalletsSkeleton(itemCount = 3)
            }
        } else if (uiState.wallets.isEmpty()) {
            item(key = "ewallets_empty") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No e-wallets yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tap + to add your GCash, PayMaya, or GoTyme wallet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.wallets,
                key = { it.eWallet.id }
            ) { walletWithSpend ->
                val wallet = walletWithSpend.eWallet
                val spentHint = if (walletWithSpend.totalSpent > 0.0) {
                    "Spent ${currency.format(walletWithSpend.totalSpent)}"
                } else {
                    "Active wallet"
                }
                KartaWalletCard(
                    title = wallet.displayName(),
                    balanceText = currency.format(walletWithSpend.availableBalance),
                    typeBadge = "E-WALLET",
                    theme = WalletCardThemes.forEWallet(
                        provider = wallet.provider,
                        customColorStartHex = wallet.customColorStartHex,
                        customColorEndHex = wallet.customColorEndHex,
                        useCustomColor = wallet.useCustomColor
                    ),
                    hideBalance = false,
                    subtitleLeft = spentHint,
                    onClick = { onEWalletClick(wallet.id) },
                    modifier = Modifier.cardScrollCarouselEffect(listState, wallet.id)
                )
            }
        }
    }
}

@Composable
private fun EWalletItemCard(
    walletWithSpend: EWalletWithSpend,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val currency = LocalAppCurrency.current
    val wallet = walletWithSpend.eWallet
    val badgeColor = providerColor(wallet.provider)

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = badgeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = wallet.provider,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = badgeColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    wallet.label?.let { customName ->
                        Text(
                            text = customName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }

                Text(
                    text = currency.format(walletWithSpend.availableBalance),
                    style = KartaNumericTextStyles.heroAmount.copy(
                        fontSize = MaterialTheme.typography.titleLarge.fontSize
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Tap to view or edit balance",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete ${wallet.displayName()}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun providerColor(provider: String): Color = when (provider.lowercase()) {
    "gcash" -> Color(0xFF007DFE)
    "paymaya" -> Color(0xFF00B14F)
    "gotyme" -> Color(0xFF1CC6A4)
    else -> Color(0xFF3B82F6)
}
