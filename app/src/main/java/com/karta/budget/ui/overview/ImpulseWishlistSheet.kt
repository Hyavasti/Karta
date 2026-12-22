package com.karta.budget.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.DiscardChangesDialog
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import java.util.Locale

private enum class ImpulseCoolingTab {
    COOLING,
    ADD_NEW
}

@Composable
fun ImpulseWishlistSheet(
    items: List<WishlistEntity>,
    savedByWaitingTotal: Double,
    safeToSpend: SafeToSpendSummary = SafeToSpendSummary(),
    noSpendStreakDays: Int = 0,
    availableCashBalance: Double = 0.0,
    eWalletsWithSpend: List<EWalletWithSpend> = emptyList(),
    cardSummaries: List<CardSummary> = emptyList(),
    defaultPaymentSelection: ImpulsePaymentSelection = ImpulsePaymentSelection.Cash,
    initialItemName: String? = null,
    initialPrice: Double? = null,
    onAddCoolingItem: (itemName: String, price: Double, category: String, reasonTag: String?) -> Unit,
    onBuyNow: (WishlistEntity, ImpulsePaymentSelection?) -> Unit,
    onSkipIt: (WishlistEntity) -> Unit,
    onRestoreSkippedItem: (WishlistEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val currency = LocalAppCurrency.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val coolingItems = remember(items) {
        items.filter { it.status == WishlistEntity.STATUS_COOLING }
    }

    var selectedTab by remember(initialItemName, initialPrice) {
        mutableStateOf(
            if (initialItemName != null || initialPrice != null || coolingItems.isEmpty()) {
                ImpulseCoolingTab.ADD_NEW
            } else {
                ImpulseCoolingTab.COOLING
            }
        )
    }
    var itemNameInput by remember(initialItemName) {
        mutableStateOf(InputSanitizers.sanitizeExpenseTitle(initialItemName.orEmpty()))
    }
    var priceInput by remember(initialPrice) {
        mutableStateOf(
            initialPrice?.let {
                InputSanitizers.sanitizeDecimalAmount(String.format(Locale.US, "%.2f", it.coerceAtLeast(1.0)))
            }.orEmpty()
        )
    }
    var selectedReasonTag by remember { mutableStateOf<String?>(null) }
    var itemNameError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var itemPendingBypass by remember { mutableStateOf<WishlistEntity?>(null) }

    val isDirty = itemNameInput.isNotBlank() || priceInput.isNotBlank() || selectedReasonTag != null

    val handleDismissRequest = {
        if (isDirty) {
            focusManager.clearFocus()
            keyboardController?.hide()
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = handleDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "24h Impulse Cooling",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${currency.format(savedByWaitingTotal)} saved by waiting",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = "Cooling History",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = handleDismissRequest,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Segmented 2-tab toggle: Cooling (N) | + Add New
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            ImpulseCoolingTab.COOLING to "Cooling (${coolingItems.size})",
                            ImpulseCoolingTab.ADD_NEW to "+ Add New"
                        )
                        tabs.forEach { (tab, label) ->
                            val isSelected = selectedTab == tab
                            Surface(
                                onClick = { selectedTab = tab },
                                shape = CircleShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 36.dp)
                                    .semantics { selected = isSelected }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                when (selectedTab) {
                    ImpulseCoolingTab.COOLING -> {
                        if (coolingItems.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "No active holds",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tap + Add New to cool an impulse purchase for 24 hours.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            val now = System.currentTimeMillis()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                coolingItems.forEach { item ->
                                    ImpulseHoldItemCard(
                                        item = item,
                                        nowMillis = now,
                                        onSkipIt = onSkipIt,
                                        onBuyNow = { target ->
                                            if (target.unlockAt > System.currentTimeMillis()) {
                                                itemPendingBypass = target
                                            } else {
                                                onBuyNow(target, defaultPaymentSelection)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    ImpulseCoolingTab.ADD_NEW -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = itemNameInput,
                                onValueChange = { input ->
                                    itemNameInput = InputSanitizers.sanitizeExpenseTitle(input)
                                    itemNameError = null
                                },
                                label = { Text("Item Name") },
                                placeholder = { Text("Mechanical keyboard, sneakers...") },
                                singleLine = true,
                                isError = itemNameError != null,
                                supportingText = {
                                    Text(
                                        text = itemNameError ?: "${itemNameInput.length}/${InputSanitizers.MAX_EXPENSE_TITLE_LENGTH}",
                                        color = if (itemNameError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = priceInput,
                                onValueChange = { input ->
                                    priceInput = InputSanitizers.sanitizeDecimalAmount(input)
                                    priceError = null
                                },
                                label = { Text("Price") },
                                placeholder = { Text("1500.00") },
                                prefix = {
                                    Text(
                                        text = "${currency.symbol} ",
                                        style = KartaNumericTextStyles.rowAmount,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                singleLine = true,
                                isError = priceError != null,
                                supportingText = priceError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            ImpulseReasonChips(
                                selectedTag = selectedReasonTag,
                                onTagSelected = { selectedReasonTag = it }
                            )

                            Button(
                                onClick = {
                                    val trimmed = itemNameInput.trim()
                                    val nameErr = if (trimmed.isBlank()) "Item name is required" else null
                                    val amtErr = InputSanitizers.validateDecimalAmount(
                                        input = priceInput,
                                        emptyMessage = "Price is required"
                                    )
                                    if (nameErr != null || amtErr != null) {
                                        itemNameError = nameErr
                                        priceError = amtErr
                                        return@Button
                                    }
                                    onAddCoolingItem(
                                        trimmed,
                                        priceInput.toDouble(),
                                        ExpenseCategory.SHOPPING.name,
                                        selectedReasonTag
                                    )
                                    itemNameInput = ""
                                    priceInput = ""
                                    selectedReasonTag = null
                                    selectedTab = ImpulseCoolingTab.COOLING
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 46.dp)
                            ) {
                                Text("Cool for 24h")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        DiscardChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                onDismiss()
            }
        )
    }

    if (showHistorySheet) {
        ImpulseHistorySheet(
            items = items,
            onRestoreSkippedItem = onRestoreSkippedItem,
            onDismiss = { showHistorySheet = false }
        )
    }

    itemPendingBypass?.let { pendingItem ->
        ImpulseBypassDialog(
            item = pendingItem,
            safeToSpend = safeToSpend,
            noSpendStreakDays = noSpendStreakDays,
            availableCashBalance = availableCashBalance,
            eWalletsWithSpend = eWalletsWithSpend,
            cardSummaries = cardSummaries,
            initialPaymentSelection = defaultPaymentSelection,
            onKeepWaiting = { itemPendingBypass = null },
            onBuyAnyway = { selectedPayment ->
                itemPendingBypass = null
                onBuyNow(pendingItem, selectedPayment)
            }
        )
    }
}
