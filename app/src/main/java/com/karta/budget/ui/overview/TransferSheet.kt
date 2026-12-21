package com.karta.budget.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import com.karta.budget.data.auth.BiometricAuthHelper
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.DiscardChangesDialog
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles

private data class TransferEndpoint(
    val type: String,
    val id: String?,
    val label: String,
    val availableBalance: Double? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferSheet(
    availableCash: Double,
    eWallets: List<EWalletWithSpend>,
    cards: List<CardSummary>,
    transfers: List<TransferEntity>,
    isBiometricEnabled: Boolean,
    onVerifyPin: suspend (String) -> Result<Unit>,
    onDismiss: () -> Unit,
    onConfirmTransfer: (
        fromType: String,
        fromId: String?,
        toType: String,
        toId: String?,
        amount: Double,
        feeAmount: Double,
        note: String?
    ) -> Unit
) {
    val currency = LocalAppCurrency.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val fromOptions = remember(availableCash, eWallets) {
        buildList {
            add(TransferEndpoint(TransferEntity.TYPE_CASH, null, "Cash", availableCash))
            eWallets.forEach { w ->
                add(
                    TransferEndpoint(
                        type = TransferEntity.TYPE_EWALLET,
                        id = w.eWallet.id,
                        label = w.eWallet.displayName(),
                        availableBalance = w.availableBalance
                    )
                )
            }
        }
    }

    val toOptions = remember(eWallets, cards) {
        buildList {
            add(TransferEndpoint(TransferEntity.TYPE_CASH, null, "Cash"))
            eWallets.forEach { w ->
                add(
                    TransferEndpoint(
                        type = TransferEntity.TYPE_EWALLET,
                        id = w.eWallet.id,
                        label = w.eWallet.displayName()
                    )
                )
            }
            cards.forEach { c ->
                add(
                    TransferEndpoint(
                        type = TransferEntity.TYPE_CARD,
                        id = c.card.id.toString(),
                        label = "${c.card.cardName} • ${c.card.lastFourDigits}"
                    )
                )
            }
        }
    }

    var selectedFrom by remember(fromOptions) { mutableStateOf(fromOptions.first()) }
    val filteredToOptions = remember(toOptions, selectedFrom) {
        toOptions.filter { it.type != selectedFrom.type || it.id != selectedFrom.id }
    }
    var selectedTo by remember(filteredToOptions) {
        mutableStateOf(filteredToOptions.firstOrNull() ?: toOptions.first())
    }
    var amountInput by remember { mutableStateOf("") }
    var feeInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }

    var amountError by remember { mutableStateOf<String?>(null) }
    var destinationError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var pendingDraft by remember { mutableStateOf<TransferDraft?>(null) }
    var showPinDialog by remember { mutableStateOf(false) }
    var insufficientFundsData by remember { mutableStateOf<Triple<Double, String, Double>?>(null) }

    val isDirty = amountInput.isNotBlank() || feeInput.isNotBlank() || noteInput.isNotBlank()

    Dialog(
        onDismissRequest = {
            if (isDirty) {
                focusManager.clearFocus()
                keyboardController?.hide()
                showDiscardDialog = true
            } else {
                onDismiss()
            }
        },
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Wallet Transfer",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Transfer History",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // From selector
                var fromExpanded by remember { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = fromExpanded,
                        onExpandedChange = { fromExpanded = !fromExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedFrom.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("From") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = fromExpanded,
                            onDismissRequest = { fromExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            fromOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        selectedFrom = option
                                        if (selectedTo.type == option.type && selectedTo.id == option.id) {
                                            val nextValid = toOptions.firstOrNull {
                                                it.type != option.type || it.id != option.id
                                            }
                                            if (nextValid != null) selectedTo = nextValid
                                        }
                                        destinationError = null
                                        fromExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    selectedFrom.availableBalance?.let { bal ->
                        Text(
                            text = "Available: ${currency.format(bal)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // To selector
                var toExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = toExpanded,
                    onExpandedChange = { toExpanded = !toExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedTo.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("To") },
                        isError = destinationError != null,
                        supportingText = destinationError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = toExpanded,
                        onDismissRequest = { toExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        filteredToOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    selectedTo = option
                                    destinationError = null
                                    toExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        amountInput = InputSanitizers.sanitizeDecimalAmount(input)
                        amountError = null
                    },
                    label = { Text("Amount") },
                    placeholder = { Text("500.00") },
                    prefix = {
                        Text(
                            text = "${currency.symbol} ",
                            style = KartaNumericTextStyles.heroAmount,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = KartaNumericTextStyles.heroAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = amountError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = feeInput,
                        onValueChange = { input ->
                            feeInput = InputSanitizers.sanitizeDecimalAmount(input)
                        },
                        label = { Text("Fee (Optional)") },
                        placeholder = { Text("15") },
                        prefix = {
                            Text(
                                text = "${currency.symbol} ",
                                style = KartaNumericTextStyles.rowAmount,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.weight(0.45f)
                    )

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { input ->
                            noteInput = InputSanitizers.sanitizeExpenseTitle(input)
                        },
                        label = { Text("Note (Optional)") },
                        placeholder = { Text("InstaPay") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.weight(0.55f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isDirty) {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                showDiscardDialog = true
                            } else {
                                onDismiss()
                            }
                        },
                        shape = CircleShape,
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }

                    Button(
                        onClick = {
                            val amtErr = InputSanitizers.validateDecimalAmount(
                                input = amountInput,
                                emptyMessage = "Amount is required"
                            )
                            val sameDest = selectedFrom.type == selectedTo.type && selectedFrom.id == selectedTo.id
                            if (amtErr != null || sameDest) {
                                amountError = amtErr
                                destinationError = if (sameDest) "Choose a different destination" else null
                                return@Button
                            }

                            val amount = amountInput.toDouble()
                            val fee = feeInput.toDoubleOrNull() ?: 0.0
                            val sourceBal = selectedFrom.availableBalance ?: 0.0
                            if (amount + fee > sourceBal) {
                                insufficientFundsData = Triple(
                                    amount + fee,
                                    "${selectedFrom.label} balance",
                                    sourceBal
                                )
                                return@Button
                            }

                            pendingDraft = TransferDraft(
                                fromType = selectedFrom.type,
                                fromId = selectedFrom.id,
                                fromLabel = selectedFrom.label,
                                toType = selectedTo.type,
                                toId = selectedTo.id,
                                toLabel = selectedTo.label,
                                amount = amount,
                                feeAmount = fee,
                                note = noteInput.trim().takeIf { it.isNotEmpty() }
                            )
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp)
                    ) {
                        Text("Transfer")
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

    insufficientFundsData?.let { (needed, label, available) ->
        InsufficientFundsDialog(
            expenseAmount = needed,
            paymentMethodLabel = label,
            availableBalance = available,
            onDismiss = { insufficientFundsData = null }
        )
    }

    if (showHistorySheet) {
        TransferHistorySheet(
            transfers = transfers,
            eWallets = eWallets,
            cards = cards,
            onDismiss = { showHistorySheet = false }
        )
    }

    val activeDraft = pendingDraft
    if (activeDraft != null && !showPinDialog) {
        TransferConfirmDialog(
            draft = activeDraft,
            onEdit = { pendingDraft = null },
            onConfirmTransfer = {
                val activity = context as? FragmentActivity
                val canUseBiometric = isBiometricEnabled &&
                    activity != null &&
                    BiometricAuthHelper.isBiometricAvailable(activity)

                if (canUseBiometric && activity != null) {
                    BiometricAuthHelper.authenticate(
                        activity = activity,
                        title = "Approve Transfer",
                        subtitle = "Confirm moving ${currency.format(activeDraft.totalDeducted)}",
                        negativeButtonText = "Use MPIN",
                        onSuccess = {
                            onConfirmTransfer(
                                activeDraft.fromType,
                                activeDraft.fromId,
                                activeDraft.toType,
                                activeDraft.toId,
                                activeDraft.amount,
                                activeDraft.feeAmount,
                                activeDraft.note
                            )
                            pendingDraft = null
                            onDismiss()
                        },
                        onFallbackToPin = { showPinDialog = true },
                        onError = { showPinDialog = true }
                    )
                } else {
                    showPinDialog = true
                }
            }
        )
    }

    if (activeDraft != null && showPinDialog) {
        TransferPinVerificationDialog(
            totalDeductedFormatted = currency.format(activeDraft.totalDeducted),
            onVerifyPin = onVerifyPin,
            onVerified = {
                onConfirmTransfer(
                    activeDraft.fromType,
                    activeDraft.fromId,
                    activeDraft.toType,
                    activeDraft.toId,
                    activeDraft.amount,
                    activeDraft.feeAmount,
                    activeDraft.note
                )
                showPinDialog = false
                pendingDraft = null
                onDismiss()
            },
            onDismiss = {
                showPinDialog = false
                pendingDraft = null
            }
        )
    }
}
