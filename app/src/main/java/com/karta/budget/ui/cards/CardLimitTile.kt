package com.karta.budget.ui.cards

import com.karta.budget.ui.settings.LocalAppCurrency

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.rule.CardLimitEvaluator
import com.karta.budget.domain.rule.CardThresholdLevel
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.KartaSuccess
import com.karta.budget.ui.theme.KartaWarning
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CardLimitTile(
    summary: CardSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleteClick: (() -> Unit)? = null
) {
    val currency = LocalAppCurrency.current
    val evaluation = CardLimitEvaluator.evaluate(
        spendingLimit = summary.card.spendingLimit,
        totalSpent = summary.totalSpent
    )

    val progressColor = when (evaluation.level) {
        CardThresholdLevel.OVER_LIMIT, CardThresholdLevel.CRITICAL -> KartaError
        CardThresholdLevel.WARNING -> KartaWarning
        CardThresholdLevel.HEALTHY -> KartaSuccess
    }

    val statusLabel = when (evaluation.level) {
        CardThresholdLevel.OVER_LIMIT -> "Over limit"
        CardThresholdLevel.CRITICAL -> "Critical"
        CardThresholdLevel.WARNING -> "75%+ used"
        CardThresholdLevel.HEALTHY -> null
    }

    val defaultAccent = MaterialTheme.colorScheme.primary
    val accentColor = runCatching {
        Color(android.graphics.Color.parseColor(summary.card.accentHex))
    }.getOrDefault(defaultAccent)

    val formattedRemaining = currency.format(summary.remainingLimit)
    val formattedSpent = currency.format(summary.totalSpent)
    val formattedLimit = currency.format(summary.card.spendingLimit)

    val subtitleText = buildString {
        append("•••• ${summary.card.lastFourDigits}")
        if (summary.card.expirationDate.isNotBlank()) {
            append(" · Exp ${summary.card.expirationDate}")
        }
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription =
                    "${summary.card.cardName} ending in ${summary.card.lastFourDigits}, $formattedRemaining remaining of $formattedLimit"
            },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = summary.card.cardName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (summary.card.isDebit) "Debit" else "Credit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (statusLabel != null) {
                    Surface(
                        shape = CircleShape,
                        color = progressColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = progressColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (onDeleteClick != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete ${summary.card.cardName}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { evaluation.usageRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = if (summary.card.isDebit) "Available Balance" else "Remaining Limit",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formattedRemaining,
                        style = KartaNumericTextStyles.rowAmount,
                        color = if (summary.remainingLimit < 0.0) KartaError else MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "$formattedSpent / $formattedLimit",
                    style = KartaNumericTextStyles.captionAmount,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
