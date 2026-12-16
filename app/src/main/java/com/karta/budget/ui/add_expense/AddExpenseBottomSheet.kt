package com.karta.budget.ui.add_expense

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseBottomSheet(
    viewModel: AddExpenseViewModel,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = {
            viewModel.reset()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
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
                            onCardSelected = viewModel::onCardSelected,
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
