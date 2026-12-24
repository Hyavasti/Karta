package com.karta.budget.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.domain.SplitRepaymentCalculator
import com.karta.budget.ui.settings.LocalAppCurrency

@Composable
fun RepaymentConfirmDialog(
    split: SplitEntity,
    amountToReceive: Double,
    destinationLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val currency = LocalAppCurrency.current
    val evaluation = SplitRepaymentCalculator.evaluateRepayment(amountToReceive, split.owedAmount)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Confirm Repayment",
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (evaluation.isFullyPaid) {
                        "Add ${currency.format(evaluation.appliedAmount)} to $destinationLabel and mark ${split.personName} as fully paid?"
                    } else {
                        "Add ${currency.format(evaluation.appliedAmount)} to $destinationLabel as a partial payment from ${split.personName}?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!evaluation.isFullyPaid) {
                    Text(
                        text = "New remaining balance: ${currency.format(evaluation.newRemainingBalance)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
