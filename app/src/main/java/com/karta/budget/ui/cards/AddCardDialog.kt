package com.karta.budget.ui.cards

import com.karta.budget.ui.settings.LocalAppCurrency

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.DiscardChangesDialog
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.wallets.CardColorPickerSheet
import com.karta.budget.ui.wallets.WalletCardThemes

private val CardAccentOptions = listOf(
    "#6BA4E8",
    "#6BC48D",
    "#A98AE8",
    "#E58F65",
    "#E378A1",
    "#8E929B"
)

@Composable
fun AddCardDialog(
    onDismiss: () -> Unit,
    onConfirm: (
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
    ) -> Unit
) {
    var cardType by remember { mutableStateOf(CardEntity.TYPE_CREDIT) }
    var cardName by remember { mutableStateOf("") }
    var lastFour by remember { mutableStateOf("") }
    var expirationDigits by remember { mutableStateOf("") }
    var limitInput by remember { mutableStateOf("") }
    var cutOffInput by remember { mutableStateOf("") }
    var dueInput by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(CardAccentOptions.first()) }
    var customStartHex by remember { mutableStateOf<String?>(null) }
    var customEndHex by remember { mutableStateOf<String?>(null) }
    var useCustomColor by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var digitsError by remember { mutableStateOf<String?>(null) }
    var expirationError by remember { mutableStateOf<String?>(null) }
    var limitError by remember { mutableStateOf<String?>(null) }
    var cutOffError by remember { mutableStateOf<String?>(null) }
    var dueError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val isDebit = cardType == CardEntity.TYPE_DEBIT
    val isDirty = cardName.isNotBlank() ||
        lastFour.isNotBlank() ||
        expirationDigits.isNotBlank() ||
        limitInput.isNotBlank() ||
        cutOffInput.isNotBlank() ||
        dueInput.isNotBlank()

    Dialog(
        onDismissRequest = {
            if (isDirty) showDiscardDialog = true else onDismiss()
        }
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Add Card",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        CardEntity.TYPE_DEBIT to "Debit",
                        CardEntity.TYPE_CREDIT to "Credit"
                    ).forEach { (typeValue, label) ->
                        val isSelected = cardType == typeValue
                        Surface(
                            onClick = {
                                if (cardType != typeValue) {
                                    cardType = typeValue
                                    limitInput = ""
                                    limitError = null
                                    cutOffError = null
                                    dueError = null
                                }
                            },
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isSelected) null else BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                                .semantics { selected = isSelected }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = cardName,
                    onValueChange = { input ->
                        cardName = InputSanitizers.sanitizeCardName(input)
                        nameError = null
                    },
                    label = { Text("Card name") },
                    placeholder = { Text("Chase Sapphire, Daily Debit...") },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = {
                        Text(
                            text = nameError ?: "${cardName.length}/${InputSanitizers.MAX_CARD_NAME_LENGTH}",
                            color = if (nameError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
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
                        value = lastFour,
                        onValueChange = { input ->
                            lastFour = input.filter { it.isDigit() }.take(4)
                            digitsError = null
                        },
                        label = { Text("Last 4") },
                        placeholder = { Text("1234") },
                        singleLine = true,
                        isError = digitsError != null,
                        supportingText = digitsError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = KartaNumericTextStyles.rowAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = expirationDigits,
                        onValueChange = { input ->
                            expirationDigits = InputSanitizers.sanitizeExpiryDigits(input)
                            expirationError = null
                        },
                        label = { Text("Exp (MM/YY)") },
                        placeholder = { Text("00/00") },
                        visualTransformation = ExpirationDateVisualTransformation(),
                        singleLine = true,
                        isError = expirationError != null,
                        supportingText = expirationError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = KartaNumericTextStyles.rowAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { input ->
                        limitInput = if (isDebit) {
                            InputSanitizers.sanitizeDecimalAmount(input)
                        } else {
                            InputSanitizers.sanitizeWholeAmount(input)
                        }
                        limitError = null
                    },
                    label = { Text(if (isDebit) "Current Balance" else "Spending Limit") },
                    placeholder = { Text(if (isDebit) "1000.00" else "1500") },
                    prefix = {
                        val currency = LocalAppCurrency.current
                        Text(
                            text = "${currency.symbol} ",
                            style = KartaNumericTextStyles.rowAmount,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    isError = limitError != null,
                    supportingText = limitError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isDebit) KeyboardType.Decimal else KeyboardType.Number
                    ),
                    textStyle = KartaNumericTextStyles.rowAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(visible = !isDebit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = cutOffInput,
                            onValueChange = { input ->
                                cutOffInput = InputSanitizers.sanitizeDayOfMonth(input)
                                cutOffError = null
                            },
                            label = { Text("Cut-off day") },
                            placeholder = { Text("1–31") },
                            singleLine = true,
                            isError = cutOffError != null,
                            supportingText = cutOffError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = KartaNumericTextStyles.rowAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = dueInput,
                            onValueChange = { input ->
                                dueInput = InputSanitizers.sanitizeDayOfMonth(input)
                                dueError = null
                            },
                            label = { Text("Due day") },
                            placeholder = { Text("1–31") },
                            singleLine = true,
                            isError = dueError != null,
                            supportingText = dueError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = KartaNumericTextStyles.rowAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Accent color",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardAccentOptions.forEachIndexed { index, hex ->
                            val swatchColor = Color(android.graphics.Color.parseColor(hex))
                            val isSelected = hex == selectedHex
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { selectedHex = hex }
                                    .semantics {
                                        contentDescription = "Card accent option ${index + 1}"
                                    }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                OutlinedButton(
                    onClick = { showColorPicker = true },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp)
                ) {
                    Text(if (useCustomColor) "Customize Color (Custom)" else "Customize Color")
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            val trimmedName = cardName.trim()

                            nameError = when {
                                trimmedName.isBlank() -> "Card name is required"
                                trimmedName.length > InputSanitizers.MAX_CARD_NAME_LENGTH -> "Max ${InputSanitizers.MAX_CARD_NAME_LENGTH} characters"
                                else -> null
                            }
                            digitsError = if (lastFour.length != 4) "4 digits required" else null
                            expirationError = if (!ExpirationDateVisualTransformation.isValidMmYy(expirationDigits)) {
                                "Valid MM/YY required"
                            } else {
                                null
                            }
                            limitError = if (isDebit) {
                                InputSanitizers.validateDecimalAmount(
                                    input = limitInput,
                                    emptyMessage = "Balance is required"
                                )
                            } else {
                                InputSanitizers.validateWholeAmount(
                                    input = limitInput,
                                    emptyMessage = "Spending limit is required"
                                )
                            }
                            cutOffError = if (isDebit) null else InputSanitizers.validateOptionalDayOfMonth(cutOffInput)
                            dueError = if (isDebit) null else InputSanitizers.validateOptionalDayOfMonth(dueInput)

                            if (
                                nameError == null &&
                                digitsError == null &&
                                expirationError == null &&
                                limitError == null &&
                                cutOffError == null &&
                                dueError == null
                            ) {
                                val parsedAmount = if (isDebit) {
                                    limitInput.toDouble()
                                } else {
                                    limitInput.toLong().toDouble()
                                }
                                onConfirm(
                                    trimmedName,
                                    lastFour,
                                    parsedAmount,
                                    selectedHex,
                                    ExpirationDateVisualTransformation.formatMmYy(expirationDigits),
                                    cardType,
                                    if (isDebit) null else cutOffInput.toIntOrNull(),
                                    if (isDebit) null else dueInput.toIntOrNull(),
                                    customStartHex,
                                    customEndHex,
                                    useCustomColor
                                )
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Text("Save Card")
                    }
                }
            }
        }
    }

    if (showColorPicker) {
        val previewTitle = if (cardName.isNotBlank() && lastFour.length == 4) {
            "${cardName.trim()} •••• $lastFour"
        } else {
            cardName.trim().ifBlank { "Your Card" }
        }
        CardColorPickerSheet(
            cardTitle = previewTitle,
            cardBadge = if (isDebit) "DEBIT" else "CREDIT",
            presetTheme = WalletCardThemes.forCard(cardName, selectedHex),
            initialStartHex = customStartHex,
            initialEndHex = customEndHex,
            initialUseCustom = useCustomColor,
            onDismiss = { showColorPicker = false },
            onSave = { startHex, endHex, useCustom ->
                customStartHex = startHex
                customEndHex = endHex
                useCustomColor = useCustom
            }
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
