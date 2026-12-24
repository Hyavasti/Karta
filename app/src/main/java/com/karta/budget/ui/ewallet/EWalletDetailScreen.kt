package com.karta.budget.ui.ewallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.EWalletEntity
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.domain.model.EWalletDetail
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.AccountTransactionListItem
import com.karta.budget.ui.components.DiscardChangesDialog
import com.karta.budget.ui.components.EditableDetailRow
import com.karta.budget.ui.components.ExpenseListItem
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.wallets.CardColorPickerSheet
import com.karta.budget.ui.wallets.KartaWalletCard
import com.karta.budget.ui.wallets.WalletCardThemes
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val EWalletSubFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

@Composable
fun EWalletDetailScreen(
    detail: EWalletDetail?,
    onUpdateDetails: (
        walletWithSpend: EWalletWithSpend,
        provider: String,
        label: String?,
        newDisplayedBalance: Double,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) -> Unit,
    onDeleteEWallet: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (detail == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Loading e-wallet details...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val currency = LocalAppCurrency.current
    val wallet = detail.walletWithSpend.eWallet
    val initialBalance = remember(wallet.id, detail.walletWithSpend.availableBalance) {
        val safe = detail.walletWithSpend.availableBalance.coerceAtLeast(0.0)
        if (safe >= 1.0) BigDecimal.valueOf(safe).stripTrailingZeros().toPlainString() else ""
    }

    var isEditing by remember { mutableStateOf(false) }
    var editProvider by remember(wallet.id, isEditing) { mutableStateOf(wallet.provider) }
    var editLabel by remember(wallet.id, isEditing) { mutableStateOf(wallet.label.orEmpty()) }
    var editBalance by remember(wallet.id, isEditing) { mutableStateOf(initialBalance) }
    var editStartHex by remember(wallet.id, isEditing) { mutableStateOf(wallet.customColorStartHex) }
    var editEndHex by remember(wallet.id, isEditing) { mutableStateOf(wallet.customColorEndHex) }
    var editUseCustom by remember(wallet.id, isEditing) { mutableStateOf(wallet.useCustomColor) }
    var balanceError by remember { mutableStateOf<String?>(null) }

    var showColorPicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isDirty = isEditing && (
        editProvider != wallet.provider ||
            editLabel != wallet.label.orEmpty() ||
            editBalance != initialBalance ||
            editStartHex != wallet.customColorStartHex ||
            editEndHex != wallet.customColorEndHex ||
            editUseCustom != wallet.useCustomColor
        )

    fun handleBackOrCancelEdit() {
        if (isDirty) {
            showDiscardDialog = true
        } else if (isEditing) {
            isEditing = false
        } else {
            onBackClick()
        }
    }

    val activeProvider = if (isEditing) editProvider else wallet.provider
    val activeLabel = if (isEditing) editLabel.trim().takeIf { it.isNotEmpty() } else wallet.label
    val activeDisplayName = if (activeLabel.isNullOrBlank()) activeProvider else "$activeProvider • $activeLabel"
    val previewTheme = WalletCardThemes.forEWallet(
        provider = activeProvider,
        customColorStartHex = if (isEditing) editStartHex else wallet.customColorStartHex,
        customColorEndHex = if (isEditing) editEndHex else wallet.customColorEndHex,
        useCustomColor = if (isEditing) editUseCustom else wallet.useCustomColor
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "ewallet_top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = ::handleBackOrCancelEdit) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = wallet.displayName(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isEditing) "Editing E-Wallet" else "E-Wallet Details",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(
                    onClick = {
                        if (isEditing) {
                            handleBackOrCancelEdit()
                        } else {
                            isEditing = true
                        }
                    }
                ) {
                    if (!isEditing) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    Text(if (isEditing) "Cancel" else "Edit")
                }
            }
        }

        item(key = "ewallet_hero_card") {
            val spentHint = if (detail.walletWithSpend.totalSpent > 0.0) {
                "Spent ${currency.format(detail.walletWithSpend.totalSpent)}"
            } else {
                "Active wallet"
            }
            KartaWalletCard(
                title = activeDisplayName,
                balanceText = currency.format(detail.walletWithSpend.availableBalance),
                typeBadge = "E-WALLET",
                theme = previewTheme,
                hideBalance = false,
                subtitleLeft = spentHint,
                onClick = { if (isEditing) showColorPicker = true }
            )
        }

        if (isEditing) {
            item(key = "ewallet_edit_form") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Provider",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EWalletEntity.PROVIDERS.forEach { provider ->
                                val selected = editProvider == provider
                                Surface(
                                    onClick = { editProvider = provider },
                                    shape = CircleShape,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = if (selected) {
                                        null
                                    } else {
                                        BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .semantics { this.selected = selected }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = provider,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        EditableDetailRow(
                            label = "Account Name / Label",
                            value = editLabel,
                            onValueChange = { editLabel = it.take(30) },
                            placeholder = "e.g., Secondary, JR Saludo",
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            )
                        )

                        EditableDetailRow(
                            label = "Current Balance",
                            value = editBalance,
                            onValueChange = { raw ->
                                editBalance = InputSanitizers.sanitizeDecimalAmount(raw)
                                balanceError = null
                            },
                            error = balanceError,
                            prefix = {
                                Text(
                                    text = "${currency.symbol} ",
                                    style = KartaNumericTextStyles.rowAmount,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            textStyle = KartaNumericTextStyles.rowAmount,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            )
                        )

                        OutlinedButton(
                            onClick = { showColorPicker = true },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text(if (editUseCustom) "Customize Color (Custom)" else "Customize Color")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextButton(
                                onClick = ::handleBackOrCancelEdit,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Button(
                                onClick = {
                                    val error = InputSanitizers.validateDecimalAmount(
                                        input = editBalance,
                                        emptyMessage = "Balance is required"
                                    )
                                    if (error != null) {
                                        balanceError = error
                                        return@Button
                                    }
                                    onUpdateDetails(
                                        detail.walletWithSpend,
                                        editProvider,
                                        editLabel,
                                        editBalance.toDouble(),
                                        editStartHex,
                                        editEndHex,
                                        editUseCustom
                                    )
                                    isEditing = false
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Save Changes")
                            }
                        }
                    }
                }
            }

            item(key = "ewallet_delete_action") {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = CircleShape,
                    border = BorderStroke(KartaHairlineBorderWidth, KartaError.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 46.dp)
                ) {
                    Text("Delete E-Wallet", color = KartaError)
                }
            }
        } else {
            item(key = "ewallet_subscriptions_header") {
                Text(
                    text = "Connected Subscriptions (${detail.subscriptions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (detail.subscriptions.isEmpty()) {
                item(key = "ewallet_subscriptions_empty") {
                    EWalletEmptySectionCard("No recurring subscriptions attached to this e-wallet.")
                }
            } else {
                items(detail.subscriptions, key = { "sub_${it.id}" }) { subscription ->
                    EWalletSubscriptionRow(subscription = subscription)
                }
            }

            item(key = "ewallet_history_header") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Transaction History (${detail.transactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (detail.transactions.isEmpty()) {
                item(key = "ewallet_history_empty") {
                    EWalletEmptySectionCard("No transactions recorded on this e-wallet yet.")
                }
            } else {
                items(detail.transactions, key = { it.key }) { tx ->
                    AccountTransactionListItem(transaction = tx)
                }
            }
        }
    }

    if (showColorPicker) {
        CardColorPickerSheet(
            cardTitle = activeDisplayName,
            cardBadge = "E-WALLET",
            presetTheme = WalletCardThemes.forEWallet(activeProvider),
            initialStartHex = editStartHex,
            initialEndHex = editEndHex,
            initialUseCustom = editUseCustom,
            onDismiss = { showColorPicker = false },
            onSave = { startHex, endHex, useCustom ->
                editStartHex = startHex
                editEndHex = endHex
                editUseCustom = useCustom
            }
        )
    }

    if (showDiscardDialog) {
        DiscardChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                isEditing = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Delete e-wallet?") },
            text = {
                Text("${wallet.displayName()} will be removed. Past expenses will be kept in your history.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteEWallet(wallet.id)
                        onBackClick()
                    }
                ) {
                    Text("Delete", color = KartaError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun EWalletEmptySectionCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun EWalletSubscriptionRow(subscription: SubscriptionEntity) {
    val currency = LocalAppCurrency.current
    val nextDate = Instant.ofEpochMilli(subscription.nextBillingTimestamp)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(EWalletSubFormatter)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = subscription.serviceName,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Next bill: $nextDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = currency.format(subscription.amount),
                style = KartaNumericTextStyles.rowAmount,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
