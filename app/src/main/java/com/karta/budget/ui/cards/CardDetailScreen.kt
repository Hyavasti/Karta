package com.karta.budget.ui.cards

import com.karta.budget.ui.settings.LocalAppCurrency

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.domain.model.CardDetail
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.ExpenseListItem
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SubscriptionDueFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

@Composable
fun CardDetailScreen(
    detail: CardDetail?,
    onUpdateDebitBalance: (CardSummary, Double) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (detail == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Loading card details...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val cardTag = "${detail.summary.card.cardName} • ${detail.summary.card.lastFourDigits}"
    val configuration = LocalConfiguration.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            maxWidth >= 600.dp

        if (isTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "detail_top_bar") {
                        CardDetailTopBar(detail = detail, onBackClick = onBackClick)
                    }
                    item(key = "detail_limit_summary") {
                        CardLimitTile(summary = detail.summary, onClick = {})
                    }
                    if (detail.summary.card.isDebit) {
                        item(key = "debit_balance_editor_land") {
                            DebitBalanceEditorCard(
                                summary = detail.summary,
                                onSaveBalance = { newBalance ->
                                    onUpdateDebitBalance(detail.summary, newBalance)
                                }
                            )
                        }
                    } else if (detail.summary.card.cutOffDay != null || detail.summary.card.dueDay != null) {
                        item(key = "credit_cycle_info_land") {
                            CreditCycleInfoCard(summary = detail.summary)
                        }
                    }
                    item(key = "subscriptions_header") {
                        Text(
                            text = "Connected Subscriptions (${detail.subscriptions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (detail.subscriptions.isEmpty()) {
                        item(key = "subscriptions_empty") {
                            SectionEmptyCard("No recurring subscriptions attached to this card.")
                        }
                    } else {
                        items(detail.subscriptions, key = { "sub_${it.id}" }) { subscription ->
                            ConnectedSubscriptionRow(subscription = subscription)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "history_header") {
                        Text(
                            text = "Expense History (${detail.expenses.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (detail.expenses.isEmpty()) {
                        item(key = "history_empty") {
                            SectionEmptyCard("No expenses recorded on this card yet.")
                        }
                    } else {
                        items(detail.expenses, key = { "exp_${it.id}" }) { expense ->
                            ExpenseListItem(expense = expense, cardTag = cardTag)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "detail_top_bar") {
                    CardDetailTopBar(detail = detail, onBackClick = onBackClick)
                }

                item(key = "detail_limit_summary") {
                    CardLimitTile(summary = detail.summary, onClick = {})
                }

                if (detail.summary.card.isDebit) {
                    item(key = "debit_balance_editor") {
                        DebitBalanceEditorCard(
                            summary = detail.summary,
                            onSaveBalance = { newBalance ->
                                onUpdateDebitBalance(detail.summary, newBalance)
                            }
                        )
                    }
                } else if (detail.summary.card.cutOffDay != null || detail.summary.card.dueDay != null) {
                    item(key = "credit_cycle_info") {
                        CreditCycleInfoCard(summary = detail.summary)
                    }
                }

                item(key = "subscriptions_header") {
                    Text(
                        text = "Connected Subscriptions (${detail.subscriptions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (detail.subscriptions.isEmpty()) {
                    item(key = "subscriptions_empty") {
                        SectionEmptyCard("No recurring subscriptions attached to this card.")
                    }
                } else {
                    items(
                        items = detail.subscriptions,
                        key = { sub -> "sub_${sub.id}" }
                    ) { subscription ->
                        ConnectedSubscriptionRow(subscription = subscription)
                    }
                }

                item(key = "history_header") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Expense History (${detail.expenses.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (detail.expenses.isEmpty()) {
                    item(key = "history_empty") {
                        SectionEmptyCard("No expenses recorded on this card yet.")
                    }
                } else {
                    items(
                        items = detail.expenses,
                        key = { expense -> "exp_${expense.id}" }
                    ) { expense ->
                        ExpenseListItem(
                            expense = expense,
                            cardTag = cardTag
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebitBalanceEditorCard(
    summary: CardSummary,
    onSaveBalance: (Double) -> Unit
) {
    val currency = LocalAppCurrency.current
    val initialBalance = remember(summary.card.id, summary.remainingLimit) {
        val safe = summary.remainingLimit.coerceAtLeast(0.0)
        if (safe >= 1.0) BigDecimal.valueOf(safe).stripTrailingZeros().toPlainString() else ""
    }
    var isEditing by remember(summary.card.id) { mutableStateOf(false) }
    var balanceInput by remember(summary.card.id, initialBalance) { mutableStateOf(initialBalance) }
    var balanceError by remember(summary.card.id) { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Debit Card Balance",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Available: ${currency.format(summary.remainingLimit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isEditing) {
                    OutlinedButton(
                        onClick = {
                            balanceInput = initialBalance
                            balanceError = null
                            isEditing = true
                        },
                        shape = CircleShape,
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                    ) {
                        Text("Edit Balance", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            if (isEditing) {
                OutlinedTextField(
                    value = balanceInput,
                    onValueChange = { input ->
                        balanceInput = InputSanitizers.sanitizeDecimalAmount(input)
                        balanceError = null
                    },
                    label = { Text("Current Balance") },
                    placeholder = { Text("1000.00") },
                    prefix = {
                        Text(
                            text = "${currency.symbol} ",
                            style = KartaNumericTextStyles.rowAmount,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = KartaNumericTextStyles.rowAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    isError = balanceError != null,
                    supportingText = balanceError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            isEditing = false
                            balanceError = null
                        },
                        shape = CircleShape,
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 42.dp)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                    Button(
                        onClick = {
                            val err = InputSanitizers.validateDecimalAmount(
                                input = balanceInput,
                                emptyMessage = "Balance is required"
                            )
                            if (err != null) {
                                balanceError = err
                                return@Button
                            }
                            onSaveBalance(balanceInput.toDouble())
                            isEditing = false
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 42.dp)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditCycleInfoCard(summary: CardSummary) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            summary.card.cutOffDay?.let { day ->
                Column {
                    Text(
                        text = "Cut-Off Day",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Day $day",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            summary.card.dueDay?.let { day ->
                Column {
                    Text(
                        text = "Due Day",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Day $day",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun CardDetailTopBar(
    detail: CardDetail,
    onBackClick: () -> Unit
) {
    val subtitle = buildString {
        append("•••• ${detail.summary.card.lastFourDigits}")
        if (detail.summary.card.expirationDate.isNotBlank()) {
            append(" · Exp ${detail.summary.card.expirationDate}")
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = detail.summary.card.cardName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ConnectedSubscriptionRow(
    subscription: SubscriptionEntity
) {
    val formattedPrice = LocalAppCurrency.current.format(subscription.amount)
    val nextDue = Instant.ofEpochMilli(subscription.nextBillingTimestamp)
        .atZone(ZoneId.systemDefault())
        .format(SubscriptionDueFormatter)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subscription.serviceName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${subscription.billingCycle.displayName} · Next: $nextDue",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Reminder ${subscription.reminderDaysBefore}d before",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )
            }

            Text(
                text = formattedPrice,
                style = KartaNumericTextStyles.rowAmount,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SectionEmptyCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
