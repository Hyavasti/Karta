package com.karta.budget.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.KartaSuccess
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SplitAddedDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

private sealed interface MarkPaidFlowStep {
    data class Choice(val split: SplitEntity) : MarkPaidFlowStep
    data class PartialAmount(val split: SplitEntity) : MarkPaidFlowStep
    data class SelectAccount(
        val split: SplitEntity,
        val amount: Double
    ) : MarkPaidFlowStep
    data class Confirm(
        val split: SplitEntity,
        val amount: Double,
        val paidToType: String,
        val paidToId: String?,
        val destinationLabel: String
    ) : MarkPaidFlowStep
}

@Composable
fun OwedToMeSheet(
    unpaidSplits: List<SplitEntity>,
    eWallets: List<EWalletWithSpend>,
    cards: List<CardSummary> = emptyList(),
    onMarkPaid: (split: SplitEntity, paidToType: String, paidToId: String?, paidAmount: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val currency = LocalAppCurrency.current
    val totalOwed = unpaidSplits.sumOf { it.owedAmount }
    var flowStep by remember { mutableStateOf<MarkPaidFlowStep?>(null) }
    val maxDialogHeight = LocalConfiguration.current.screenHeightDp.dp * 0.78f

    Dialog(
        onDismissRequest = onDismiss,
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
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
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
                    // Pinned header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Owed to Me",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${unpaidSplits.size} pending",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = currency.format(totalOwed),
                            style = KartaNumericTextStyles.rowAmount,
                            color = KartaSuccess,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Scrollable body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (unpaidSplits.isEmpty()) {
                            Text(
                                text = "All split bills have been settled.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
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
                                            .padding(end = 10.dp)
                                    ) {
                                        val addedDate = Instant.ofEpochMilli(split.updatedAt.coerceAtLeast(split.createdAt))
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDate()
                                            .format(SplitAddedDateFormatter)
                                        Text(
                                            text = split.personName,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = currency.format(split.owedAmount),
                                            style = KartaNumericTextStyles.rowAmount,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Updated $addedDate",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                            maxLines = 1
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { flowStep = MarkPaidFlowStep.Choice(split) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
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

                    Spacer(modifier = Modifier.height(16.dp))

                    // Pinned footer
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }

    when (val step = flowStep) {
        is MarkPaidFlowStep.Choice -> {
            MarkPaidChoiceDialog(
                split = step.split,
                onFullyPaidSelected = {
                    flowStep = MarkPaidFlowStep.SelectAccount(
                        split = step.split,
                        amount = step.split.owedAmount
                    )
                },
                onPartiallyPaidSelected = {
                    flowStep = MarkPaidFlowStep.PartialAmount(step.split)
                },
                onDismiss = { flowStep = null }
            )
        }

        is MarkPaidFlowStep.PartialAmount -> {
            PartialPaymentDialog(
                split = step.split,
                onContinue = { enteredAmount ->
                    flowStep = MarkPaidFlowStep.SelectAccount(
                        split = step.split,
                        amount = enteredAmount
                    )
                },
                onDismiss = { flowStep = null }
            )
        }

        is MarkPaidFlowStep.SelectAccount -> {
            RepaymentAccountPickerDialog(
                split = step.split,
                amountToReceive = step.amount,
                eWallets = eWallets,
                cards = cards,
                onAccountSelected = { paidToType, paidToId, label ->
                    flowStep = MarkPaidFlowStep.Confirm(
                        split = step.split,
                        amount = step.amount,
                        paidToType = paidToType,
                        paidToId = paidToId,
                        destinationLabel = label
                    )
                },
                onDismiss = { flowStep = null }
            )
        }

        is MarkPaidFlowStep.Confirm -> {
            RepaymentConfirmDialog(
                split = step.split,
                amountToReceive = step.amount,
                destinationLabel = step.destinationLabel,
                onConfirm = {
                    onMarkPaid(step.split, step.paidToType, step.paidToId, step.amount)
                    flowStep = null
                },
                onDismiss = { flowStep = null }
            )
        }

        null -> Unit
    }
}
