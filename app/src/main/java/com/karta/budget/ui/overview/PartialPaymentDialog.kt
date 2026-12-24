package com.karta.budget.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.domain.SplitRepaymentCalculator
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.KartaSuccess

@Composable
fun PartialPaymentDialog(
    split: SplitEntity,
    onContinue: (amount: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val currency = LocalAppCurrency.current
    var amountInput by remember(split.id) { mutableStateOf("") }
    var amountError by remember(split.id) { mutableStateOf<String?>(null) }

    val parsedAmount = amountInput.toDoubleOrNull()
    val previewEvaluation = parsedAmount?.let {
        SplitRepaymentCalculator.evaluateRepayment(it, split.owedAmount)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Partial Payment",
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${split.personName} • Remaining: ${currency.format(split.owedAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw ->
                        amountInput = InputSanitizers.sanitizeDecimalAmount(
                            input = raw,
                            maxValue = split.owedAmount
                        )
                        amountError = null
                    },
                    label = { Text("Amount received") },
                    placeholder = { Text("0") },
                    prefix = {
                        Text(
                            text = "${currency.symbol} ",
                            style = KartaNumericTextStyles.rowAmount,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = KartaNumericTextStyles.rowAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = amountError?.let { err ->
                        { Text(text = err, color = MaterialTheme.colorScheme.error) }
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
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (previewEvaluation != null && parsedAmount >= 1.0 && parsedAmount <= split.owedAmount + 0.001) {
                    Text(
                        text = if (previewEvaluation.isFullyPaid) {
                            "Marks ${split.personName} as fully paid"
                        } else {
                            "Remaining after payment: ${currency.format(previewEvaluation.newRemainingBalance)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (previewEvaluation.isFullyPaid) KartaSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val error = SplitRepaymentCalculator.validatePartialAmount(
                        input = amountInput,
                        remainingBalance = split.owedAmount
                    )
                    if (error != null) {
                        amountError = error
                        return@Button
                    }
                    onContinue(amountInput.toDouble())
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Next")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
