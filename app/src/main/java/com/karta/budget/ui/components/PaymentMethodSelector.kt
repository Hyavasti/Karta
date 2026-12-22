package com.karta.budget.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth

enum class PaymentMethodType(val label: String) {
    CASH("Cash"),
    CARD("Card"),
    EWALLET("E-Wallet")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentMethodSelector(
    selectedType: PaymentMethodType,
    selectedCardId: Long?,
    selectedEWalletId: String?,
    cards: List<CardSummary>,
    eWallets: List<EWalletWithSpend>,
    availableCashBalance: Double,
    showBalance: Boolean,
    errorMessage: String?,
    onTypeSelected: (PaymentMethodType) -> Unit,
    onCardSelected: (Long) -> Unit,
    onEWalletSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    requiredAmount: Double? = null
) {
    val currency = LocalAppCurrency.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Payment Method",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PaymentMethodType.entries.forEach { type ->
                val isSelected = type == selectedType
                val isEnabled = when (type) {
                    PaymentMethodType.CASH -> true
                    PaymentMethodType.CARD -> cards.isNotEmpty()
                    PaymentMethodType.EWALLET -> eWallets.isNotEmpty()
                }
                Surface(
                    onClick = { if (isEnabled) onTypeSelected(type) },
                    enabled = isEnabled,
                    shape = CircleShape,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isEnabled -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = if (isSelected) {
                        null
                    } else {
                        BorderStroke(
                            KartaHairlineBorderWidth,
                            MaterialTheme.colorScheme.outline.copy(alpha = if (isEnabled) 1f else 0.4f)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .semantics { selected = isSelected }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (selectedType == PaymentMethodType.CASH && showBalance) {
            val cashInsufficient = requiredAmount != null && availableCashBalance < requiredAmount
            Text(
                text = if (cashInsufficient) {
                    "Available: ${currency.format(availableCashBalance)} · Insufficient"
                } else {
                    "Available: ${currency.format(availableCashBalance)}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (cashInsufficient) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(
            visible = selectedType == PaymentMethodType.CARD,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            var cardMenuExpanded by remember { mutableStateOf(false) }
            val selectedCardSummary = cards.firstOrNull { it.card.id == selectedCardId }
            val cardDisplay = selectedCardSummary?.let {
                "${it.card.cardName} • ${it.card.lastFourDigits}"
            }.orEmpty()

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExposedDropdownMenuBox(
                    expanded = cardMenuExpanded,
                    onExpandedChange = { if (cards.isNotEmpty()) cardMenuExpanded = !cardMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = cardDisplay,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        placeholder = { Text("Select Card") },
                        isError = errorMessage != null,
                        supportingText = errorMessage?.let { msg ->
                            { Text(text = msg, color = MaterialTheme.colorScheme.error) }
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = cardMenuExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )

                    ExposedDropdownMenu(
                        expanded = cardMenuExpanded,
                        onDismissRequest = { cardMenuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        cards.forEach { summary ->
                            val isInsufficient = requiredAmount != null && summary.remainingLimit < requiredAmount
                            val balanceText = currency.format(summary.remainingLimit)
                            DropdownMenuItem(
                                enabled = !isInsufficient,
                                text = {
                                    Column {
                                        Text(
                                            text = "${summary.card.cardName} • ${summary.card.lastFourDigits}",
                                            color = if (isInsufficient) {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = if (isInsufficient) "$balanceText · Insufficient" else balanceText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isInsufficient) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                },
                                onClick = {
                                    onCardSelected(summary.card.id)
                                    cardMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                if (showBalance && selectedCardSummary != null) {
                    val captionPrefix = if (selectedCardSummary.card.isDebit) "Available:" else "Remaining limit:"
                    val selectedInsufficient = requiredAmount != null && selectedCardSummary.remainingLimit < requiredAmount
                    Text(
                        text = if (selectedInsufficient) {
                            "$captionPrefix ${currency.format(selectedCardSummary.remainingLimit)} · Insufficient"
                        } else {
                            "$captionPrefix ${currency.format(selectedCardSummary.remainingLimit)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selectedInsufficient) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = selectedType == PaymentMethodType.EWALLET,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            var walletMenuExpanded by remember { mutableStateOf(false) }
            val selectedWallet = eWallets.firstOrNull { it.eWallet.id == selectedEWalletId }
            val walletDisplay = selectedWallet?.eWallet?.displayName().orEmpty()

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExposedDropdownMenuBox(
                    expanded = walletMenuExpanded,
                    onExpandedChange = { if (eWallets.isNotEmpty()) walletMenuExpanded = !walletMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = walletDisplay,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        placeholder = { Text("Select E-Wallet") },
                        isError = errorMessage != null,
                        supportingText = errorMessage?.let { msg ->
                            { Text(text = msg, color = MaterialTheme.colorScheme.error) }
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = walletMenuExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )

                    ExposedDropdownMenu(
                        expanded = walletMenuExpanded,
                        onDismissRequest = { walletMenuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        eWallets.forEach { walletWithSpend ->
                            val isInsufficient = requiredAmount != null && walletWithSpend.availableBalance < requiredAmount
                            val balanceText = currency.format(walletWithSpend.availableBalance)
                            DropdownMenuItem(
                                enabled = !isInsufficient,
                                text = {
                                    Column {
                                        Text(
                                            text = walletWithSpend.eWallet.displayName(),
                                            color = if (isInsufficient) {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = if (isInsufficient) "$balanceText · Insufficient" else balanceText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isInsufficient) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                },
                                onClick = {
                                    onEWalletSelected(walletWithSpend.eWallet.id)
                                    walletMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                if (showBalance && selectedWallet != null) {
                    val selectedInsufficient = requiredAmount != null && selectedWallet.availableBalance < requiredAmount
                    Text(
                        text = if (selectedInsufficient) {
                            "Available: ${currency.format(selectedWallet.availableBalance)} · Insufficient"
                        } else {
                            "Available: ${currency.format(selectedWallet.availableBalance)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selectedInsufficient) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
