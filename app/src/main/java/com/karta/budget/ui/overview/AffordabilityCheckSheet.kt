package com.karta.budget.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.KartaSuccess
import com.karta.budget.ui.theme.KartaWarning

@Composable
fun AffordabilityCheckSheet(
    availableCash: Double,
    eWallets: List<EWalletWithSpend>,
    cards: List<CardSummary>,
    upcomingSubscriptionsTotal: Double,
    onDismiss: () -> Unit
) {
    val currency = LocalAppCurrency.current
    var amountInput by remember { mutableStateOf("") }
    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0

    val result = remember(
        parsedAmount,
        availableCash,
        eWallets,
        cards,
        upcomingSubscriptionsTotal
    ) {
        AffordabilityCalculator.simulateAffordability(
            amount = parsedAmount,
            availableCash = availableCash,
            eWallets = eWallets,
            cards = cards,
            upcomingSubscriptionsTotal = upcomingSubscriptionsTotal
        )
    }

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
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Can I Afford This?",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Simulate a purchase across your accounts without saving",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        amountInput = InputSanitizers.sanitizeDecimalAmount(input)
                    },
                    label = { Text("Purchase amount") },
                    placeholder = { Text("500.00") },
                    prefix = {
                        Text(
                            text = "${currency.symbol} ",
                            style = KartaNumericTextStyles.heroAmount,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = KartaNumericTextStyles.heroAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (result.upcomingBillsShortfall > 0.0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = KartaWarning.copy(alpha = 0.14f),
                        border = BorderStroke(KartaHairlineBorderWidth, KartaWarning.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Caution: this leaves you ${currency.format(result.upcomingBillsShortfall)} short for upcoming subscriptions before payday.",
                            style = MaterialTheme.typography.labelMedium,
                            color = KartaWarning,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                if (parsedAmount > 0.0) {
                    Text(
                        text = "Sorted: Cash & E-Wallets first when covered",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val resultsScrollState = rememberScrollState()
                val scrollbarColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScrollbar(
                                scrollState = resultsScrollState,
                                color = scrollbarColor
                            )
                            .verticalScroll(resultsScrollState)
                            .padding(start = 14.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        result.sortedResults.forEachIndexed { index, item ->
                            if (index > 0) {
                                HorizontalDivider(
                                    thickness = KartaHairlineBorderWidth,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            AffordabilityRow(item = item)
                        }
                    }
                }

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

@Composable
private fun AffordabilityRow(item: MethodAffordability) {
    val currency = LocalAppCurrency.current
    val statusText = when {
        item.isCard && item.canAfford -> "Within limit (${currency.format(item.remainingOrShortfall)} remaining)"
        item.isCard && !item.canAfford -> "Exceeds limit by ${currency.format(item.remainingOrShortfall)}"
        item.canAfford -> "Covers it (${currency.format(item.remainingOrShortfall)} left)"
        else -> "Short by ${currency.format(item.remainingOrShortfall)}"
    }
    val statusColor = if (item.canAfford) KartaSuccess else KartaError
    val statusStyle = if (statusText.length >= 34) {
        MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp)
    } else {
        MaterialTheme.typography.bodySmall
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = statusText,
            style = statusStyle,
            color = statusColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun Modifier.verticalScrollbar(
    scrollState: ScrollState,
    color: Color
): Modifier = drawWithContent {
    drawContent()
    if (scrollState.maxValue > 0) {
        val viewportHeight = size.height
        val totalHeight = viewportHeight + scrollState.maxValue
        val thumbHeight = ((viewportHeight / totalHeight) * viewportHeight)
            .coerceAtLeast(24.dp.toPx())
            .coerceAtMost(viewportHeight)
        val scrollFraction = scrollState.value.toFloat() / scrollState.maxValue.toFloat()
        val thumbOffsetY = scrollFraction * (viewportHeight - thumbHeight)
        val barWidth = 3.5.dp.toPx()
        val rightInset = 4.dp.toPx()

        drawRoundRect(
            color = color,
            topLeft = Offset(x = size.width - barWidth - rightInset, y = thumbOffsetY),
            size = Size(width = barWidth, height = thumbHeight),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )
    }
}
