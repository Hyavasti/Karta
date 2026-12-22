package com.karta.budget.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaWarning

@Composable
fun AffordabilityVerdictCard(
    evaluation: AffordabilityVerdictEvaluation,
    modifier: Modifier = Modifier
) {
    val currency = LocalAppCurrency.current
    val (headline, accentColor, containerColor, icon) = when (evaluation.level) {
        AffordabilityVerdictLevel.SAFE -> VerdictVisuals(
            headline = "Safe to Buy",
            accentColor = Color(0xFF4ADE80),
            containerColor = Color(0xFF1B6B46).copy(alpha = 0.14f),
            icon = Icons.Rounded.CheckCircle
        )
        AffordabilityVerdictLevel.TIGHT -> VerdictVisuals(
            headline = "Tight",
            accentColor = KartaWarning,
            containerColor = KartaWarning.copy(alpha = 0.11f),
            icon = Icons.Rounded.Warning
        )
        AffordabilityVerdictLevel.NOT_RIGHT_NOW -> VerdictVisuals(
            headline = "Short ${currency.format(evaluation.shortfallAmount)}",
            accentColor = KartaError,
            containerColor = KartaError.copy(alpha = 0.11f),
            icon = Icons.Rounded.Error
        )
    }

    val beforeText = currency.format(evaluation.currentSafeToSpend)
    val afterText = currency.format(evaluation.afterSafeToSpend)
    val maxLen = maxOf(beforeText.length, afterText.length)
    val valueFontSize = when {
        maxLen > 17 -> 12.sp
        maxLen > 13 -> 13.5.sp
        else -> 16.sp
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "${evaluation.daysRemaining}d left",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // 2-column Safe-to-Spend Before / After
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Safe-to-Spend Before",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = beforeText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = valueFontSize,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "After",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = afterText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = valueFontSize,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (evaluation.isCreditSelected) {
                val dueNote = if (evaluation.creditCardDueDay != null && evaluation.creditCardDueDay > 0) {
                    "Adds to your next bill due on day ${evaluation.creditCardDueDay}."
                } else {
                    "Adds to your next card bill."
                }
                Text(
                    text = dueNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (evaluation.upcomingBillsShortfall > 0.0) {
                Surface(
                    shape = CircleShape,
                    color = KartaWarning.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "Cuts into upcoming subscriptions (${currency.format(evaluation.upcomingBillsShortfall)} short)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = KartaWarning,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

private data class VerdictVisuals(
    val headline: String,
    val accentColor: Color,
    val containerColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
