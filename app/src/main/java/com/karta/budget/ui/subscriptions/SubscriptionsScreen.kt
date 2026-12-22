package com.karta.budget.ui.subscriptions

import com.karta.budget.ui.settings.LocalAppCurrency

import android.content.res.Configuration
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.domain.model.BillingCycle
import com.karta.budget.ui.components.skeleton.SubscriptionsSkeleton
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SubscriptionNextDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

@Composable
fun SubscriptionsScreen(
    uiState: SubscriptionsUiState,
    onUpdateSubscription: (SubscriptionEntity) -> Unit,
    onDeleteSubscription: (Long) -> Unit,
    isInitialSyncing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    var selectedSubscription by remember { mutableStateOf<SubscriptionEntity?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoColumn = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            maxWidth >= 600.dp
        val columns = if (isTwoColumn) 2 else 1
        val gridState = rememberLazyGridState()

        LaunchedEffect(Unit) {
            gridState.scrollToItem(0)
        }

        Crossfade(targetState = isInitialSyncing, label = "subs_loading_crossfade") { loading ->
        if (loading) {
            SubscriptionsSkeleton(
                count = 4,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        } else {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(columns) }, key = "subscriptions_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Subscriptions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Recurring charges & local renewal alerts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.subscriptions.isEmpty()) {
                item(span = { GridItemSpan(columns) }, key = "subscriptions_empty") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No subscriptions tracked",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap + to add a recurring subscription and receive local reminders before renewal.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.subscriptions,
                    key = { sub -> sub.id }
                ) { subscription ->
                    val cardTag = subscription.eWalletId?.let { id ->
                        uiState.eWalletTagsById[id]
                    } ?: subscription.cardId?.let { id ->
                        uiState.cardTagsById[id]
                    } ?: "Cash"

                    SubscriptionCardTile(
                        subscription = subscription,
                        cardTag = cardTag,
                        onClick = { selectedSubscription = subscription },
                        onDelete = { onDeleteSubscription(subscription.id) }
                    )
                }
            }
        }
        }
        }
    }

    selectedSubscription?.let { subscription ->
        val paymentMethodLabel = subscription.eWalletId?.let { id ->
            uiState.eWalletTagsById[id]
        } ?: subscription.cardId?.let { id ->
            uiState.cardTagsById[id]
        } ?: "Cash"
        SubscriptionDetailSheet(
            subscription = subscription,
            paymentMethodLabel = paymentMethodLabel,
            onDismiss = { selectedSubscription = null },
            onSave = onUpdateSubscription
        )
    }
}

@Composable
private fun SubscriptionCardTile(
    subscription: SubscriptionEntity,
    cardTag: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val formattedPrice = LocalAppCurrency.current.format(subscription.amount)
    val nextDue = Instant.ofEpochMilli(subscription.nextBillingTimestamp)
        .atZone(ZoneId.systemDefault())
        .format(SubscriptionNextDateFormatter)

    val cycleText = if (subscription.billingCycle == BillingCycle.CUSTOM) {
        "Every ${subscription.customIntervalDays ?: 30} days"
    } else {
        subscription.billingCycle.displayName
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subscription.serviceName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$cycleText · $cardTag",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Next: $nextDue · Remind ${subscription.reminderDaysBefore}d before",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = formattedPrice,
                style = KartaNumericTextStyles.rowAmount,
                color = MaterialTheme.colorScheme.onSurface
            )

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete ${subscription.serviceName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
