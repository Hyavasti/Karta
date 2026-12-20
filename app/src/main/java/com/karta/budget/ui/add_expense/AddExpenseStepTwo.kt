package com.karta.budget.ui.add_expense

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.accentColor

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseStepTwo(
    state: AddExpenseState,
    onCategorySelected: (ExpenseCategory) -> Unit,
    onCustomCategoryChange: (String) -> Unit,
    onCardSelected: (Long?) -> Unit,
    onEWalletSelected: (String?) -> Unit,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpenseCategory.entries.forEach { category ->
                    SelectablePill(
                        label = category.displayName,
                        dotColor = category.accentColor(),
                        isSelected = state.selectedCategory == category,
                        onClick = { onCategorySelected(category) }
                    )
                }
            }

            AnimatedVisibility(
                visible = state.selectedCategory == ExpenseCategory.OTHER,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                OutlinedTextField(
                    value = state.customCategoryInput,
                    onValueChange = onCustomCategoryChange,
                    placeholder = { Text("Specify category, e.g., Pet Care, Gifts") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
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
                        .padding(top = 6.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Payment method",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            var paymentMenuExpanded by remember { mutableStateOf(false) }
            val selectedCard = state.availableCards.firstOrNull { it.id == state.selectedCardId }
            val selectedWallet = state.availableEWallets.firstOrNull { it.eWallet.id == state.selectedEWalletId }
            val selectedPaymentLabel = when {
                selectedWallet != null -> selectedWallet.eWallet.displayName()
                selectedCard != null -> "${selectedCard.cardName} • ${selectedCard.lastFourDigits}"
                else -> "Cash"
            }

            ExposedDropdownMenuBox(
                expanded = paymentMenuExpanded,
                onExpandedChange = { paymentMenuExpanded = !paymentMenuExpanded }
            ) {
                OutlinedTextField(
                    value = selectedPaymentLabel,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentMenuExpanded)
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
                    expanded = paymentMenuExpanded,
                    onDismissRequest = { paymentMenuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    DropdownMenuItem(
                        text = { Text("Cash") },
                        onClick = {
                            onCardSelected(null)
                            paymentMenuExpanded = false
                        }
                    )
                    state.availableCards.forEach { card ->
                        DropdownMenuItem(
                            text = { Text("${card.cardName} • ${card.lastFourDigits}") },
                            onClick = {
                                onCardSelected(card.id)
                                paymentMenuExpanded = false
                            }
                        )
                    }
                    state.availableEWallets.forEach { walletWithSpend ->
                        DropdownMenuItem(
                            text = { Text(walletWithSpend.eWallet.displayName()) },
                            onClick = {
                                onEWalletSelected(walletWithSpend.eWallet.id)
                                paymentMenuExpanded = false
                            }
                        )
                    }
                }
            }

            val currency = LocalAppCurrency.current
            val balanceCaption = when {
                selectedWallet != null -> "Available: ${currency.format(selectedWallet.availableBalance)}"
                state.selectedCardId != null -> {
                    val remaining = state.cardSummaries
                        .firstOrNull { it.card.id == state.selectedCardId }
                        ?.remainingLimit ?: 0.0
                    "Remaining limit: ${currency.format(remaining)}"
                }
                else -> "Available: ${currency.format(state.availableCashBalance)}"
            }
            Text(
                text = balanceCaption,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.saveError != null) {
            Text(
                text = state.saveError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onBackClick,
                enabled = !state.isSaving,
                shape = CircleShape,
                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = "Back",
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Button(
                onClick = onSaveClick,
                enabled = !state.isSaving,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1.6f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = if (state.isSaving) "Saving..." else "Save Expense",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    dotColor: Color?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        border = if (isSelected) null else BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .semantics { selected = isSelected }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
