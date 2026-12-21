package com.karta.budget.ui.cash

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.ui.components.ExpenseListItem
import com.karta.budget.ui.components.ListCardSkeleton
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.KartaSuccess
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CashDateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d · h:mm a", Locale.US)

private enum class CashFilter(val label: String) {
    ALL("All"),
    CASH_IN("Cash In"),
    EXPENSES("Expenses")
}

@Composable
fun CashScreen(
    uiState: CashUiState,
    onOpenAddCash: () -> Unit,
    onDeleteCashEntry: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var entryPendingDelete by remember { mutableStateOf<CashEntryEntity?>(null) }
    var selectedTimelineItem by remember { mutableStateOf<CashTimelineItem?>(null) }
    var selectedFilter by remember { mutableStateOf(CashFilter.ALL) }
    val filteredItems = remember(uiState.timelineItems, selectedFilter) {
        when (selectedFilter) {
            CashFilter.ALL -> uiState.timelineItems
            CashFilter.CASH_IN -> uiState.timelineItems.filterIsInstance<CashTimelineItem.CashIn>()
            CashFilter.EXPENSES -> uiState.timelineItems.filterIsInstance<CashTimelineItem.CashExpense>()
        }
    }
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
                Column(
                    modifier = Modifier.weight(0.45f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CashHeader()
                    CashSummaryCard(
                        availableBalance = uiState.availableBalance,
                        totalCashAdded = uiState.totalCashAdded,
                        totalCashSpent = uiState.totalCashSpent
                    )
                    CashFilterChipsRow(
                        selectedFilter = selectedFilter,
                        onFilterSelected = { selectedFilter = it }
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.isLoading) {
                        item(key = "cash_loading_land") {
                            ListCardSkeleton(count = 4)
                        }
                    } else if (filteredItems.isEmpty()) {
                        item(key = "cash_empty_land") {
                            CashEmptyState(
                                filter = selectedFilter,
                                onOpenAddCash = onOpenAddCash
                            )
                        }
                    } else {
                        items(
                            items = filteredItems,
                            key = { it.key }
                        ) { item ->
                            when (item) {
                                is CashTimelineItem.CashIn -> CashEntryListItem(
                                    entry = item.entry,
                                    onClick = { selectedTimelineItem = item },
                                    onDeleteClick = { entryPendingDelete = item.entry }
                                )

                                is CashTimelineItem.CashExpense -> ExpenseListItem(
                                    expense = item.expense,
                                    cardTag = "Cash",
                                    onClick = { selectedTimelineItem = item }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "cash_header") {
                    CashHeader()
                }

                item(key = "cash_summary") {
                    CashSummaryCard(
                        availableBalance = uiState.availableBalance,
                        totalCashAdded = uiState.totalCashAdded,
                        totalCashSpent = uiState.totalCashSpent
                    )
                }

                item(key = "cash_filters") {
                    CashFilterChipsRow(
                        selectedFilter = selectedFilter,
                        onFilterSelected = { selectedFilter = it }
                    )
                }

                if (uiState.isLoading) {
                    item(key = "cash_loading") {
                        ListCardSkeleton(count = 4)
                    }
                } else if (filteredItems.isEmpty()) {
                    item(key = "cash_empty") {
                        CashEmptyState(
                            filter = selectedFilter,
                            onOpenAddCash = onOpenAddCash
                        )
                    }
                } else {
                    items(
                        items = filteredItems,
                        key = { it.key }
                    ) { item ->
                        when (item) {
                            is CashTimelineItem.CashIn -> CashEntryListItem(
                                entry = item.entry,
                                onClick = { selectedTimelineItem = item },
                                onDeleteClick = { entryPendingDelete = item.entry }
                            )

                            is CashTimelineItem.CashExpense -> ExpenseListItem(
                                expense = item.expense,
                                cardTag = "Cash",
                                onClick = { selectedTimelineItem = item }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedTimelineItem?.let { detailItem ->
        CashEntryDetailSheet(
            item = detailItem,
            onDismiss = { selectedTimelineItem = null },
            onDeleteCashIn = if (detailItem is CashTimelineItem.CashIn) {
                {
                    selectedTimelineItem = null
                    entryPendingDelete = detailItem.entry
                }
            } else {
                null
            }
        )
    }

    entryPendingDelete?.let { entry ->
        val currency = LocalAppCurrency.current
        val sourceLabel = entry.source?.takeIf { it.isNotBlank() } ?: "Cash Added"
        AlertDialog(
            onDismissRequest = { entryPendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete cash entry?") },
            text = {
                Text(
                    text = "Remove $sourceLabel (${currency.format(entry.amount)}) from your cash history?",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCashEntry(entry.id)
                        entryPendingDelete = null
                    }
                ) {
                    Text("Delete", color = KartaError)
                }
            },
            dismissButton = {
                TextButton(onClick = { entryPendingDelete = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun CashHeader() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Cash",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Cash on hand & cash-in history",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CashSummaryCard(
    availableBalance: Double,
    totalCashAdded: Double,
    totalCashSpent: Double
) {
    val currency = LocalAppCurrency.current
    val balanceColor = if (availableBalance < 0.0) KartaError else MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Available Cash Balance",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = currency.format(availableBalance),
                    style = KartaNumericTextStyles.heroAmount,
                    color = balanceColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CashMetric(
                    label = "Total Cash Added",
                    value = currency.format(totalCashAdded),
                    valueColor = KartaSuccess,
                    modifier = Modifier.weight(1f)
                )
                CashMetric(
                    label = "Total Cash Spent",
                    value = currency.format(totalCashSpent),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CashMetric(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = KartaNumericTextStyles.rowAmount,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CashEntryListItem(
    entry: CashEntryEntity,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = LocalAppCurrency.current
    val sourceLabel = entry.source?.takeIf { it.isNotBlank() } ?: "Cash Added"
    val formattedAmount = "+${currency.format(entry.amount)}"
    val formattedDateTime = Instant.ofEpochMilli(entry.timestamp)
        .atZone(ZoneId.systemDefault())
        .format(CashDateTimeFormatter)

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(KartaSuccess.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = KartaSuccess,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Cash In",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDateTime,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = formattedAmount,
                style = KartaNumericTextStyles.rowAmount,
                color = KartaSuccess,
                maxLines = 1,
                softWrap = false
            )

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete $sourceLabel",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CashFilterChipsRow(
    selectedFilter: CashFilter,
    onFilterSelected: (CashFilter) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CashFilter.entries.forEach { filter ->
            val isSelected = filter == selectedFilter
            Surface(
                onClick = { onFilterSelected(filter) },
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = if (isSelected) null else BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 38.dp)
                    .semantics { selected = isSelected }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CashEmptyState(
    filter: CashFilter,
    onOpenAddCash: () -> Unit
) {
    val (title, subtitle, showAddCashButton) = when (filter) {
        CashFilter.ALL -> Triple(
            "No cash activity yet",
            "Add cash inflows like salary, allowance, or gifts to track your available cash on hand.",
            true
        )
        CashFilter.CASH_IN -> Triple(
            "No cash inflows yet",
            "Tap + to add cash inflows like salary, allowance, or gifts.",
            true
        )
        CashFilter.EXPENSES -> Triple(
            "No cash expenses yet",
            "Expenses paid using Cash will appear here.",
            false
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (showAddCashButton) {
                Button(
                    onClick = onOpenAddCash,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Add Cash")
                }
            }
        }
    }
}
