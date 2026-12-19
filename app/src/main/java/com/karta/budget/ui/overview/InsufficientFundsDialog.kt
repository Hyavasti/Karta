package com.karta.budget.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth

@Composable
fun InsufficientFundsDialog(
    expenseAmount: Double,
    paymentMethodLabel: String,
    availableBalance: Double,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = LocalAppCurrency.current

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = "Insufficient Funds",
                style = MaterialTheme.typography.titleLarge,
                color = KartaError
            )
        },
        text = {
            Text(
                text = "This expense of ${currency.format(expenseAmount)} exceeds your remaining $paymentMethodLabel of ${currency.format(availableBalance)}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape,
                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Got it",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}
