package com.karta.budget.ui.cards

import com.karta.budget.ui.settings.LocalAppCurrency

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.ui.overview.AffordabilityCalculator
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.KartaSuccess
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CardsScreen(
    summaries: List<CardSummary>,
    showAddDialog: Boolean,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onCardClick: (Long) -> Unit,
    onAddCard: (
        cardName: String,
        lastFourDigits: String,
        spendingLimit: Double,
        accentHex: String,
        expirationDate: String,
        cardType: String,
        cutOffDay: Int?,
        dueDay: Int?
    ) -> Unit,
    onDeleteCard: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var cardPendingDelete by remember { mutableStateOf<CardSummary?>(null) }
    val configuration = LocalConfiguration.current

    val combinedLimit = summaries.sumOf { it.card.spendingLimit }
    val totalSpent = summaries.sumOf { it.totalSpent }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoColumn = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            maxWidth >= 600.dp
        val columns = if (isTwoColumn) 2 else 1

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(columns) }, key = "cards_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Cards Vault",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Spending limits & connected renewals",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(span = { GridItemSpan(columns) }, key = "cards_summary") {
                val bestCard = remember(summaries) {
                    AffordabilityCalculator.findBestCardToday(summaries)
                }
                val debitCards = summaries.filter { it.card.isDebit }
                val creditCards = summaries.filter { !it.card.isDebit }
                val debitAvailable = debitCards.sumOf { it.remainingLimit }
                val creditAvailable = creditCards.sumOf { it.remainingLimit }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardsSummaryHeader(
                        totalCards = summaries.size,
                        combinedLimit = combinedLimit,
                        totalSpent = totalSpent,
                        debitAvailable = debitAvailable,
                        debitCount = debitCards.size,
                        creditAvailable = creditAvailable,
                        creditCount = creditCards.size
                    )
                    bestCard?.let { best ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = KartaSuccess.copy(alpha = 0.12f),
                            border = BorderStroke(KartaHairlineBorderWidth, KartaSuccess.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "Best card today: ${best.card.cardName} (longest grace period)",
                                style = MaterialTheme.typography.labelMedium,
                                color = KartaSuccess,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            if (summaries.isEmpty()) {
                item(span = { GridItemSpan(columns) }, key = "cards_empty") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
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
                                text = "No cards in your vault",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap + to add a card with a spending limit and track remaining balance locally.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = onOpenAddDialog,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                            ) {
                                Text("Add your first card")
                            }
                        }
                    }
                }
            } else {
                items(
                    items = summaries,
                    key = { summary -> summary.card.id }
                ) { summary ->
                    CardLimitTile(
                        summary = summary,
                        onClick = { onCardClick(summary.card.id) },
                        onDeleteClick = { cardPendingDelete = summary }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddCardDialog(
            onDismiss = onDismissAddDialog,
            onConfirm = { name, digits, limit, hex, expiration, cardType, cutOffDay, dueDay ->
                onAddCard(name, digits, limit, hex, expiration, cardType, cutOffDay, dueDay)
                onDismissAddDialog()
            }
        )
    }

    cardPendingDelete?.let { summary ->
        AlertDialog(
            onDismissRequest = { cardPendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Delete card?") },
            text = {
                Text(
                    "${summary.card.cardName} (•••• ${summary.card.lastFourDigits}) will be removed from your vault. Past expenses will be kept as Cash."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCard(summary.card.id)
                        cardPendingDelete = null
                    }
                ) {
                    Text("Delete", color = KartaError)
                }
            },
            dismissButton = {
                TextButton(onClick = { cardPendingDelete = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun CardsSummaryHeader(
    totalCards: Int,
    combinedLimit: Double,
    totalSpent: Double,
    debitAvailable: Double,
    debitCount: Int,
    creditAvailable: Double,
    creditCount: Int
) {
    val currency = LocalAppCurrency.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetric(
                    label = "Total Cards",
                    value = totalCards.toString(),
                    modifier = Modifier.weight(0.68f)
                )
                SummaryMetric(
                    label = "Combined Limit",
                    value = currency.format(combinedLimit),
                    modifier = Modifier.weight(1.22f)
                )
                SummaryMetric(
                    label = "Total Spent",
                    value = currency.format(totalSpent),
                    modifier = Modifier.weight(1.10f)
                )
            }

            HorizontalDivider(
                thickness = KartaHairlineBorderWidth,
                color = MaterialTheme.colorScheme.outline
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryMetric(
                    label = "Debit Available",
                    value = currency.format(debitAvailable),
                    caption = if (debitCount == 1) "1 debit card" else "$debitCount debit cards",
                    modifier = Modifier.weight(1f)
                )
                SummaryMetric(
                    label = "Credit Available",
                    value = currency.format(creditAvailable),
                    caption = if (creditCount == 1) "1 credit card" else "$creditCount credit cards",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    caption: String? = null,
    modifier: Modifier = Modifier
) {
    val valueStyle = when {
        value.length >= 13 -> KartaNumericTextStyles.rowAmount.copy(fontSize = 11.5.sp)
        value.length >= 10 -> KartaNumericTextStyles.rowAmount.copy(fontSize = 13.sp)
        else -> KartaNumericTextStyles.rowAmount
    }

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = valueStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (caption != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
