package com.karta.budget.ui.overview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles

@Composable
fun AffordabilityCheckSheet(
    availableCash: Double,
    eWallets: List<EWalletWithSpend>,
    cards: List<CardSummary>,
    upcomingSubscriptionsTotal: Double,
    safeToSpend: SafeToSpendSummary = SafeToSpendSummary(),
    onLogAsExpense: (amount: Double, itemName: String, selectedPayment: ImpulsePaymentSelection) -> Unit = { _, _, _ -> },
    onPutOnHold: (amount: Double, itemName: String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val currency = LocalAppCurrency.current
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp

    var amountInput by remember { mutableStateOf("") }
    var itemNameInput by remember { mutableStateOf("") }
    var showItemNameField by remember { mutableStateOf(false) }
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var showAllWalletsSheet by remember { mutableStateOf(false) }

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0

    val result = remember(
        parsedAmount,
        availableCash,
        eWallets,
        cards,
        upcomingSubscriptionsTotal
    ) {
        AffordabilityCalculator.simulateAffordability(
            amount = parsedAmount,
            availableCash = availableCash,
            eWallets = eWallets,
            cards = cards,
            upcomingSubscriptionsTotal = upcomingSubscriptionsTotal
        )
    }

    val bestCoveringId = remember(result) {
        result.sortedResults.firstOrNull { it.canAfford }?.id
    }

    // Auto-select #1 covering Debit/Cash/E-Wallet (or top sorted account) when amount becomes > 0
    LaunchedEffect(parsedAmount) {
        if (parsedAmount > 0.0) {
            val stillExists = result.sortedResults.any { it.id == selectedAccountId }
            if (selectedAccountId == null || !stillExists) {
                selectedAccountId = (result.sortedResults.firstOrNull {
                    it.canAfford && it.kind != AffordabilityAccountKind.CREDIT_CARD
                } ?: result.sortedResults.firstOrNull { it.canAfford }
                    ?: result.sortedResults.firstOrNull())?.id
            }
        } else {
            selectedAccountId = null
        }
    }

    val selectedAccount = remember(selectedAccountId, result) {
        result.sortedResults.firstOrNull { it.id == selectedAccountId }
            ?: result.sortedResults.firstOrNull()
    }

    val evaluation = remember(parsedAmount, selectedAccount, result, safeToSpend, cards) {
        if (parsedAmount > 0.0 && selectedAccount != null) {
            AffordabilityVerdictEvaluator.evaluateForWallet(
                amount = parsedAmount,
                selectedWallet = selectedAccount,
                simulation = result,
                safeToSpend = safeToSpend,
                cards = cards
            )
        } else {
            null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxDialogHeight)
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Minimal header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Can I Afford This?",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Borderless Hero Amount Input + expandable "+ Add item name"
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${currency.symbol} ",
                                style = KartaNumericTextStyles.heroAmount.copy(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BasicTextField(
                                value = amountInput,
                                onValueChange = { input ->
                                    amountInput = InputSanitizers.sanitizeDecimalAmount(input)
                                },
                                singleLine = true,
                                visualTransformation = remember { ThousandsVisualTransformation() },
                                textStyle = KartaNumericTextStyles.heroAmount.copy(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = if (showItemNameField) ImeAction.Next else ImeAction.Done
                                ),
                                decorationBox = { innerTextField ->
                                    if (amountInput.isEmpty()) {
                                        Text(
                                            text = "0",
                                            style = KartaNumericTextStyles.heroAmount.copy(
                                                fontSize = 34.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        )
                                    }
                                    innerTextField()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (!showItemNameField) {
                            Text(
                                text = "+ Add item name",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showItemNameField = true }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            )
                        }

                        AnimatedVisibility(visible = showItemNameField) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                BasicTextField(
                                    value = itemNameInput,
                                    onValueChange = { input ->
                                        itemNameInput = InputSanitizers.sanitizeExpenseTitle(input)
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    decorationBox = { innerTextField ->
                                        if (itemNameInput.isEmpty()) {
                                            Text(
                                                text = "Item name (optional)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }
                                        innerTextField()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    if (evaluation != null && selectedAccount != null) {
                        WalletSelectorRow(
                            accounts = result.sortedResults,
                            selectedAccountId = selectedAccount.id,
                            onSelectAccount = { selectedAccountId = it.id },
                            onViewAllClick = { showAllWalletsSheet = true }
                        )

                        AffordabilityVerdictCard(evaluation = evaluation)
                    }
                }

                // Clean pinned bottom action bar
                if (evaluation != null && selectedAccount != null) {
                    val trimmedName = itemNameInput.trim()
                    val selectedPayment = selectedAccount.toPaymentSelection()

                    HorizontalDivider(
                        thickness = KartaHairlineBorderWidth,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (evaluation.level == AffordabilityVerdictLevel.SAFE) {
                            Button(
                                onClick = {
                                    onLogAsExpense(parsedAmount, trimmedName, selectedPayment)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text(
                                    text = "Log as Expense",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                            OutlinedButton(
                                onClick = { onPutOnHold(parsedAmount, trimmedName) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = "Put on 24h Hold",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            val emerald = Color(0xFF1B6B46)
                            Button(
                                onClick = { onPutOnHold(parsedAmount, trimmedName) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = emerald.copy(alpha = 0.14f),
                                    contentColor = emerald
                                ),
                                border = BorderStroke(KartaHairlineBorderWidth, emerald.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text(
                                    text = "Put on 24h Hold",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    onLogAsExpense(parsedAmount, trimmedName, selectedPayment)
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = "Log as Expense",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAllWalletsSheet) {
        AllWalletsPickerSheet(
            accounts = result.sortedResults,
            selectedAccountId = selectedAccount?.id,
            bestCoveringId = bestCoveringId,
            onSelectAccount = { selectedAccountId = it.id },
            onDismiss = { showAllWalletsSheet = false }
        )
    }
}

private fun MethodAffordability.toPaymentSelection(): ImpulsePaymentSelection {
    return when (kind) {
        AffordabilityAccountKind.CASH -> ImpulsePaymentSelection.Cash
        AffordabilityAccountKind.EWALLET -> ImpulsePaymentSelection.EWallet(id.removePrefix("ewallet_"))
        AffordabilityAccountKind.DEBIT_CARD -> {
            val cardId = id.removePrefix("card_").toLongOrNull()
            if (cardId != null) ImpulsePaymentSelection.Card(cardId, isDebit = true) else ImpulsePaymentSelection.Cash
        }
        AffordabilityAccountKind.CREDIT_CARD -> {
            val cardId = id.removePrefix("card_").toLongOrNull()
            if (cardId != null) ImpulsePaymentSelection.Card(cardId, isDebit = false) else ImpulsePaymentSelection.Cash
        }
    }
}

private class ThousandsVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        val dotIndex = raw.indexOf('.')
        val integerPart = if (dotIndex >= 0) raw.substring(0, dotIndex) else raw
        val decimalPart = if (dotIndex >= 0) raw.substring(dotIndex) else ""

        val formattedInt = StringBuilder()
        val origToTrans = IntArray(raw.length + 1)
        val transToOrigList = mutableListOf<Int>()

        for (i in integerPart.indices) {
            val remaining = integerPart.length - i
            if (i > 0 && remaining % 3 == 0) {
                formattedInt.append(',')
                transToOrigList.add(i)
            }
            origToTrans[i] = formattedInt.length
            formattedInt.append(integerPart[i])
            transToOrigList.add(i)
        }
        origToTrans[integerPart.length] = formattedInt.length

        for (j in decimalPart.indices) {
            val origIdx = integerPart.length + j
            origToTrans[origIdx] = formattedInt.length + j
            transToOrigList.add(origIdx)
        }
        val totalTransLen = formattedInt.length + decimalPart.length
        origToTrans[raw.length] = totalTransLen
        transToOrigList.add(raw.length)

        val transformed = formattedInt.toString() + decimalPart
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, raw.length)]

            override fun transformedToOriginal(offset: Int): Int =
                transToOrigList[offset.coerceIn(0, totalTransLen)]
        }

        return TransformedText(AnnotatedString(transformed), mapping)
    }
}
