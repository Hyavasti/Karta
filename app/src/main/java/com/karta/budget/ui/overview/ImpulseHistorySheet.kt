package com.karta.budget.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.KartaSuccess
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ImpulseTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.US)

private enum class ImpulseHistoryFilter(val label: String) {
    ALL("All"),
    SKIPPED("Skipped"),
    BOUGHT("Bought")
}

@Composable
fun ImpulseHistorySheet(
    items: List<WishlistEntity>,
    onRestoreSkippedItem: (WishlistEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val currency = LocalAppCurrency.current
    val allHistoryItems = remember(items) {
        items.filter {
            it.status == WishlistEntity.STATUS_SKIPPED || it.status == WishlistEntity.STATUS_BOUGHT
        }.sortedByDescending { it.updatedAt }
    }
    var selectedFilter by remember { mutableStateOf(ImpulseHistoryFilter.ALL) }
    val skippedCount = remember(allHistoryItems) {
        allHistoryItems.count { it.status == WishlistEntity.STATUS_SKIPPED }
    }
    val totalSaved = remember(allHistoryItems) {
        allHistoryItems
            .filter { it.status == WishlistEntity.STATUS_SKIPPED }
            .sumOf { it.price }
    }
    val boughtCount = remember(allHistoryItems) {
        allHistoryItems.count { it.status == WishlistEntity.STATUS_BOUGHT }
    }
    val historyItems = remember(allHistoryItems, selectedFilter) {
        when (selectedFilter) {
            ImpulseHistoryFilter.ALL -> allHistoryItems
            ImpulseHistoryFilter.SKIPPED -> allHistoryItems.filter { it.status == WishlistEntity.STATUS_SKIPPED }
            ImpulseHistoryFilter.BOUGHT -> allHistoryItems.filter { it.status == WishlistEntity.STATUS_BOUGHT }
        }
    }
    var itemPendingRestore by remember { mutableStateOf<WishlistEntity?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Cooling History",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                ImpulseSavedSummaryCard(
                    totalSaved = totalSaved,
                    skippedCount = skippedCount
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImpulseHistoryFilter.entries.forEach { filter ->
                        val isSelected = filter == selectedFilter
                        val chipText = when (filter) {
                            ImpulseHistoryFilter.ALL -> "All (${allHistoryItems.size})"
                            ImpulseHistoryFilter.SKIPPED -> "Skipped ($skippedCount)"
                            ImpulseHistoryFilter.BOUGHT -> "Bought ($boughtCount)"
                        }
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isSelected) null else BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 36.dp)
                                .semantics { selected = isSelected }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = chipText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (historyItems.isEmpty()) {
                    val (emptyTitle, emptySubtitle) = when (selectedFilter) {
                        ImpulseHistoryFilter.ALL -> "No cooling history yet" to "Items you skip or buy after cooling will appear here."
                        ImpulseHistoryFilter.SKIPPED -> "No skipped items yet" to "Items you skip after cooling will appear here."
                        ImpulseHistoryFilter.BOUGHT -> "No bought items yet" to "Items you buy after cooling will appear here."
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = emptyTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = emptySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            historyItems.forEachIndexed { index, item ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        thickness = KartaHairlineBorderWidth,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }

                                val isSkipped = item.status == WishlistEntity.STATUS_SKIPPED
                                val dateStr = Instant.ofEpochMilli(item.updatedAt)
                                    .atZone(ZoneId.systemDefault())
                                    .format(ImpulseTimeFormatter)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isSkipped) {
                                                Modifier.clickable { itemPendingRestore = item }
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.itemName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        )
                                        Text(
                                            text = currency.format(item.price),
                                            style = KartaNumericTextStyles.rowAmount,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isSkipped) "$dateStr · Tap to restore" else dateStr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        )

                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSkipped) {
                                                KartaSuccess.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            }
                                        ) {
                                            Text(
                                                text = if (isSkipped) "Skipped" else "Bought",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSkipped) KartaSuccess else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }

    itemPendingRestore?.let { item ->
        Dialog(
            onDismissRequest = { itemPendingRestore = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Add back to 24h Hold?",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Move \"${item.itemName}\" (${currency.format(item.price)}) back to your active cooling list. It will be subtracted from Saved by Waiting.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { itemPendingRestore = null },
                            shape = CircleShape,
                            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Button(
                            onClick = {
                                onRestoreSkippedItem(item)
                                itemPendingRestore = null
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Add Back",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
