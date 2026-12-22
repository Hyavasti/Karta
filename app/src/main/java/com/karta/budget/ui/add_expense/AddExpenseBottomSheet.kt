package com.karta.budget.ui.add_expense

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karta.budget.ui.components.DiscardChangesDialog
import com.karta.budget.ui.components.PaymentMethodType
import com.karta.budget.ui.overview.InsufficientFundsDialog
import com.karta.budget.ui.theme.KartaHairlineBorderWidth

@Composable
fun AddExpenseBottomSheet(
    viewModel: AddExpenseViewModel,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isDirty = state.amountInput.isNotBlank() ||
        state.titleInput.isNotBlank() ||
        state.customCategoryInput.isNotBlank() ||
        state.selectedPaymentType != PaymentMethodType.CASH ||
        state.selectedCardId != null ||
        state.selectedEWalletId != null ||
        state.pendingWishlistItemId != null
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showDiscardDialog by remember { mutableStateOf(false) }

    val requestAttemptDismiss = {
        if (isDirty) {
            focusManager.clearFocus()
            keyboardController?.hide()
            showDiscardDialog = true
        } else {
            viewModel.reset()
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = requestAttemptDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = requestAttemptDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            val maxDialogHeight = LocalConfiguration.current.screenHeightDp.dp * 0.78f
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.step == AddExpenseStep.DETAILS) {
                                "New Expense"
                            } else {
                                "Category & Card"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (state.step == AddExpenseStep.DETAILS) "Step 1 of 2" else "Step 2 of 2",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    AnimatedContent(
                        targetState = state.step,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        label = "add_expense_step"
                    ) { step ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            when (step) {
                                AddExpenseStep.DETAILS -> {
                                    AddExpenseStepOne(
                                        state = state,
                                        onAmountChange = viewModel::onAmountChange,
                                        onTitleChange = viewModel::onTitleChange,
                                        onDateSelected = viewModel::onDateSelected,
                                        onNextClick = viewModel::proceedToStepTwo
                                    )
                                }

                                AddExpenseStep.CLASSIFY_AND_CARD -> {
                                    AddExpenseStepTwo(
                                        state = state,
                                        onCategorySelected = viewModel::onCategorySelected,
                                        onCustomCategoryChange = viewModel::onCustomCategoryChange,
                                        onPaymentTypeSelected = viewModel::onPaymentTypeSelected,
                                        onCardSelected = viewModel::onCardSelected,
                                        onEWalletSelected = viewModel::onEWalletSelected,
                                        onToggleSplit = viewModel::onToggleSplit,
                                        onSplitFriendNameChange = viewModel::onSplitFriendNameChange,
                                        onSplitFriendAmountChange = viewModel::onSplitFriendAmountChange,
                                        onAddSplitShare = viewModel::addSplitShare,
                                        onRemoveSplitShare = viewModel::removeSplitShare,
                                        onBackClick = viewModel::backToStepOne,
                                        onSaveClick = {
                                            viewModel.saveExpense {
                                                onDismiss()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (state.step == AddExpenseStep.DETAILS) {
                        Button(
                            onClick = viewModel::proceedToStepTwo,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = "Next",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = viewModel::backToStepOne,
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
                                onClick = {
                                    viewModel.saveExpense {
                                        onDismiss()
                                    }
                                },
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
            }
        }
    }

    if (showDiscardDialog) {
        DiscardChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                viewModel.reset()
                onDismiss()
            }
        )
    }

    state.insufficientFundsInfo?.let { info ->
        InsufficientFundsDialog(
            expenseAmount = info.expenseAmount,
            paymentMethodLabel = info.paymentMethodLabel,
            availableBalance = info.availableBalance,
            onDismiss = viewModel::dismissInsufficientFundsDialog
        )
    }
}
