package com.karta.budget.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaWarning
import java.util.concurrent.TimeUnit
import kotlin.math.max

private data class BypassPaymentOption(
    val selection: ImpulsePaymentSelection,
    val name: String,
    val typeBadge: String,
    val balance: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImpulseBypassDialog(
    item: WishlistEntity,
    safeToSpend: SafeToSpendSummary,
    noSpendStreakDays: Int,
    availableCashBalance: Double = 0.0,
    eWalletsWithSpend: List<EWalletWithSpend> = emptyList(),
    cardSummaries: List<CardSummary> = emptyList(),
    initialPaymentSelection: ImpulsePaymentSelection = ImpulsePaymentSelection.Cash,
    onKeepWaiting: () -> Unit,
    onBuyAnyway: (ImpulsePaymentSelection) -> Unit
) {
    val currency = LocalAppCurrency.current
    val now = System.currentTimeMillis()
    val remainingMillis = (item.unlockAt - now).coerceAtLeast(0L)
    val remainingHours = TimeUnit.MILLISECONDS.toHours(remainingMillis)
    val waitLabel = if (remainingHours >= 1L) {
        "Keep Waiting (${remainingHours}h left)"
    } else {
        "Keep Waiting (<1h left)"
    }

    val paymentOptions = remember(availableCashBalance, eWalletsWithSpend, cardSummaries) {
        buildList {
            add(
                BypassPaymentOption(
                    selection = ImpulsePaymentSelection.Cash,
                    name = "Cash",
                    typeBadge = "Cash",
                    balance = availableCashBalance
                )
            )
            eWalletsWithSpend.forEach { walletWithSpend ->
                add(
                    BypassPaymentOption(
                        selection = ImpulsePaymentSelection.EWallet(walletWithSpend.eWallet.id),
                        name = walletWithSpend.eWallet.displayName(),
                        typeBadge = "E-Wallet",
                        balance = walletWithSpend.availableBalance
                    )
                )
            }
            cardSummaries.forEach { summary ->
                val card = summary.card
                add(
                    BypassPaymentOption(
                        selection = ImpulsePaymentSelection.Card(
                            cardId = card.id,
                            isDebit = card.isDebit
                        ),
                        name = card.cardName,
                        typeBadge = if (card.isDebit) "Debit" else "Credit",
                        balance = summary.remainingLimit
                    )
                )
            }
        }
    }

    var selectedPayment by remember(initialPaymentSelection) {
        mutableStateOf(initialPaymentSelection)
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val selectedOption = remember(selectedPayment, paymentOptions) {
        paymentOptions.firstOrNull { it.selection == selectedPayment } ?: paymentOptions.first()
    }

    val days = max(1, safeToSpend.daysRemaining)
    val currentDaily = safeToSpend.safeToSpendToday
    val afterDaily = max(
        0.0,
        (safeToSpend.liquidBalance - safeToSpend.upcomingSubscriptionsTotal - item.price) / days
    )
    val dailyDrop = max(0.0, currentDaily - afterDaily)
    val daysLabel = if (days == 1) "1 day" else "$days days"
    val daysBadgeLabel = "Next $daysLabel"

    Dialog(
        onDismissRequest = onKeepWaiting,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Break 24h Hold early?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${item.itemName} (${currency.format(item.price)})",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!item.reasonTag.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                KartaHairlineBorderWidth,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            )
                        ) {
                            Text(
                                text = "Tagged: ${item.reasonTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Compact full-width Payment Source dropdown
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Paying with",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            onClick = { dropdownExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedOption.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            KartaHairlineBorderWidth,
                                            MaterialTheme.colorScheme.outline
                                        )
                                    ) {
                                        Text(
                                            text = selectedOption.typeBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = currency.format(selectedOption.balance),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                                }
                            }
                        }

                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            paymentOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = option.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Text(
                                                    text = option.typeBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            Text(
                                                text = currency.format(option.balance),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedPayment = option.selection
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Dynamic Real Cost Impact Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = KartaWarning.copy(alpha = 0.10f),
                    border = BorderStroke(KartaHairlineBorderWidth, KartaWarning.copy(alpha = 0.38f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sel = selectedOption.selection
                        if (sel is ImpulsePaymentSelection.Cash) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Safe-to-Spend Today",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ImpactPillBadge(text = daysBadgeLabel)
                            }

                            BeforeAfterStack(
                                currentLabel = "Current",
                                currentValue = currency.format(currentDaily),
                                deltaText = "-${currency.format(dailyDrop)} / day impact",
                                afterLabel = "After buying",
                                afterValue = currency.format(afterDaily)
                            )
                        } else if (sel is ImpulsePaymentSelection.Card && !sel.isDebit) {
                            val currentLimit = selectedOption.balance
                            val afterLimit = max(0.0, currentLimit - item.price)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedOption.name} Limit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                ImpactPillBadge(text = "Credit Card")
                            }

                            BeforeAfterStack(
                                currentLabel = "Current available",
                                currentValue = currency.format(currentLimit),
                                deltaText = "-${currency.format(item.price)} from credit limit",
                                afterLabel = "After buying",
                                afterValue = currency.format(afterLimit)
                            )

                            Text(
                                text = "Does not deduct from today's Cash, but adds to your card statement.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            // E-Wallet or Debit Card: show selected account's actual balance
                            val accountBalance = selectedOption.balance
                            val isInsufficient = item.price > accountBalance
                            val afterAccountBalance = max(0.0, accountBalance - item.price)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedOption.name} Balance",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                ImpactPillBadge(text = selectedOption.typeBadge)
                            }

                            BeforeAfterStack(
                                currentLabel = "Current",
                                currentValue = currency.format(accountBalance),
                                deltaText = "-${currency.format(item.price)} from balance",
                                afterLabel = "After buying",
                                afterValue = if (isInsufficient) {
                                    "Insufficient (${currency.format(0.0)})"
                                } else {
                                    currency.format(afterAccountBalance)
                                },
                                afterValueColor = if (isInsufficient) KartaError else MaterialTheme.colorScheme.onSurface
                            )

                            if (isInsufficient) {
                                Text(
                                    text = "Exceeds ${selectedOption.name} balance (${currency.format(accountBalance)}).",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = KartaError
                                )
                            }

                            Text(
                                text = "Safe-to-Spend: -${currency.format(dailyDrop)} / day for next $daysLabel",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (noSpendStreakDays > 0) {
                            HorizontalDivider(
                                thickness = KartaHairlineBorderWidth,
                                color = KartaWarning.copy(alpha = 0.25f)
                            )
                            Text(
                                text = "Buying now breaks your ${noSpendStreakDays}d No-Spend Streak.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = KartaWarning
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val emerald = Color(0xFF1B6B46)
                    Button(
                        onClick = onKeepWaiting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = emerald.copy(alpha = 0.14f),
                            contentColor = emerald
                        ),
                        border = BorderStroke(KartaHairlineBorderWidth, emerald.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                    ) {
                        Text(
                            text = waitLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    TextButton(
                        onClick = { onBuyAnyway(selectedOption.selection) },
                        contentPadding = PaddingValues(vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 36.dp)
                    ) {
                        Text(
                            text = "Buy Anyway",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BeforeAfterStack(
    currentLabel: String,
    currentValue: String,
    deltaText: String,
    afterLabel: String,
    afterValue: String,
    afterValueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = currentLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = currentValue,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = null,
                tint = KartaWarning,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = deltaText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = KartaWarning,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = afterLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = afterValue,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = afterValueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ImpactPillBadge(text: String) {
    Surface(
        shape = CircleShape,
        color = KartaWarning.copy(alpha = 0.18f),
        border = BorderStroke(
            KartaHairlineBorderWidth,
            KartaWarning.copy(alpha = 0.45f)
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = KartaWarning,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}
