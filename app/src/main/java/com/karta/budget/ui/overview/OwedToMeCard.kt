package com.karta.budget.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.KartaSuccess

@Composable
fun OwedToMeCard(
    unpaidSplits: List<SplitEntity>,
    eWallets: List<EWalletWithSpend>,
    onMarkPaid: (split: SplitEntity, paidToType: String, paidToId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (unpaidSplits.isEmpty()) return

    val currency = LocalAppCurrency.current
    val totalOwed = unpaidSplits.sumOf { it.owedAmount }
    var splitPendingPayment by remember { mutableStateOf<SplitEntity?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Owed to Me",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = currency.format(totalOwed),
                    style = KartaNumericTextStyles.rowAmount,
                    color = KartaSuccess
                )
            }

            unpaidSplits.forEachIndexed { index, split ->
                if (index > 0) {
                    HorizontalDivider(
                        thickness = KartaHairlineBorderWidth,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = split.personName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currency.format(split.owedAmount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = { splitPendingPayment = split },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.defaultMinSize(minHeight = 34.dp)
                    ) {
                        Text(
                            text = "Mark Paid",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    splitPendingPayment?.let { split ->
        AlertDialog(
            onDismissRequest = { splitPendingPayment = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Where did you receive ${currency.format(split.owedAmount)}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "From ${split.personName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            onMarkPaid(split, TransferEntity.TYPE_CASH, null)
                            splitPendingPayment = null
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cash")
                    }
                    eWallets.forEach { walletWithSpend ->
                        OutlinedButton(
                            onClick = {
                                onMarkPaid(split, TransferEntity.TYPE_EWALLET, walletWithSpend.eWallet.id)
                                splitPendingPayment = null
                            },
                            shape = CircleShape,
                            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(walletWithSpend.eWallet.displayName(), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { splitPendingPayment = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}
