package com.karta.budget.ui.add_expense

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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

    Dialog(
        onDismissRequest = {
            if (isDirty) {
                focusManager.clearFocus()
                keyboardController?.hide()
                showDiscardDialog = true
            } else {
                viewModel.reset()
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

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedContent(
                    targetState = state.step,
                    label = "add_expense_step"
                ) { step ->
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
