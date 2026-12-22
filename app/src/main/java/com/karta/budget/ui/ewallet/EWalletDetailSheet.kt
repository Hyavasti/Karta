package com.karta.budget.ui.ewallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.DiscardChangesDialog
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.wallets.CardColorPickerSheet
import com.karta.budget.ui.wallets.WalletCardThemes
import java.math.BigDecimal

@Composable
fun EWalletDetailSheet(
    walletWithSpend: EWalletWithSpend,
    onDismiss: () -> Unit,
    onSaveBalance: (Double) -> Unit,
    onSaveColor: (startHex: String?, endHex: String?, useCustomColor: Boolean) -> Unit = { _, _, _ -> },
    onDeleteWallet: (() -> Unit)? = null
) {
    val currency = LocalAppCurrency.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val initialBalance = remember(walletWithSpend.eWallet.id, walletWithSpend.availableBalance) {
        val safe = walletWithSpend.availableBalance.coerceAtLeast(0.0)
        if (safe >= 1.0) {
            BigDecimal.valueOf(safe).stripTrailingZeros().toPlainString()
        } else {
            ""
        }
    }

    var balanceInput by remember(walletWithSpend.eWallet.id) { mutableStateOf(initialBalance) }
    var balanceError by remember(walletWithSpend.eWallet.id) { mutableStateOf<String?>(null) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val isDirty = balanceInput != initialBalance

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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = walletWithSpend.eWallet.displayName(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailInfoRow(label = "Provider", value = walletWithSpend.eWallet.provider)
                        walletWithSpend.eWallet.label?.let { customName ->
                            DetailInfoRow(label = "Account Name", value = customName)
                        }
                        DetailInfoRow(
                            label = "Available Balance",
                            value = currency.format(walletWithSpend.availableBalance)
                        )
                        DetailInfoRow(
                            label = "Total Spent",
                            value = currency.format(walletWithSpend.totalSpent)
                        )
                    }
                }

                OutlinedTextField(
                    value = balanceInput,
                    onValueChange = { input ->
                        balanceInput = InputSanitizers.sanitizeDecimalAmount(input)
                        balanceError = null
                    },
                    label = { Text("Update Balance") },
                    placeholder = { Text("1000.00") },
                    prefix = {
                        Text(
                            text = "${currency.symbol} ",
                            style = KartaNumericTextStyles.heroAmount,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = KartaNumericTextStyles.heroAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    isError = balanceError != null,
                    supportingText = balanceError?.let { error ->
                        { Text(text = error, color = MaterialTheme.colorScheme.error) }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showColorPicker = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                    ) {
                        Text("Customize Color", maxLines = 1)
                    }
                    if (onDeleteWallet != null) {
                        TextButton(
                            onClick = onDeleteWallet,
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text("Delete", color = KartaError)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = {
                            if (isDirty) {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                showDiscardDialog = true
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = {
                            val validationError = InputSanitizers.validateDecimalAmount(
                                input = balanceInput,
                                emptyMessage = "Balance is required"
                            )
                            if (validationError != null) {
                                balanceError = validationError
                                return@Button
                            }
                            onSaveBalance(balanceInput.toDouble())
                            onDismiss()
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
                        Text("Save Balance")
                    }
                }
            }
        }
    }

    if (showColorPicker) {
        CardColorPickerSheet(
            cardTitle = walletWithSpend.eWallet.displayName(),
            cardBadge = "E-WALLET",
            presetTheme = WalletCardThemes.forEWallet(walletWithSpend.eWallet.provider),
            initialStartHex = walletWithSpend.eWallet.customColorStartHex,
            initialEndHex = walletWithSpend.eWallet.customColorEndHex,
            initialUseCustom = walletWithSpend.eWallet.useCustomColor,
            onDismiss = { showColorPicker = false },
            onSave = onSaveColor
        )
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
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
