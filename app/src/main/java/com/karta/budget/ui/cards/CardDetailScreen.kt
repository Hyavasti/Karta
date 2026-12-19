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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.domain.model.CardDetail
import com.karta.budget.ui.components.ExpenseListItem
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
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
