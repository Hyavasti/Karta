package com.karta.budget.ui.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletSelectorRow(
    accounts: List<MethodAffordability>,
    selectedAccountId: String?,
    onSelectAccount: (MethodAffordability) -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleAccounts = remember(accounts, selectedAccountId) {
        selectVisibleWallets(accounts = accounts, selectedAccountId = selectedAccountId, maxVisible = 3)
    }
    val hiddenCount = (accounts.size - visibleAccounts.size).coerceAtLeast(0)
    val pillLabelsById = remember(accounts) { formatWalletPillLabels(accounts) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Pay with",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleAccounts.forEach { account ->
                val isSelected = account.id == selectedAccountId
                val pillLabel = pillLabelsById[account.id] ?: account.label
                val statusColor = if (account.canAfford) KartaSuccess else KartaError

                val containerColor = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                }
                val border = if (isSelected) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else {
                    BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }

                Surface(
                    onClick = { onSelectAccount(account) },
                    shape = CircleShape,
                    color = containerColor,
                    border = border,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .semantics { selected = isSelected }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (account.canAfford) Icons.Rounded.Check else Icons.Rounded.PriorityHigh,
                                contentDescription = if (account.canAfford) "Covered" else "Short",
                                tint = statusColor,
                                modifier = Modifier.size(11.dp)
                            )
                        }

                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (hiddenCount > 0) {
                Surface(
                    onClick = onViewAllClick,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        KartaHairlineBorderWidth,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                ) {
                    Text(
                        text = "+$hiddenCount more",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

internal fun selectVisibleWallets(
    accounts: List<MethodAffordability>,
    selectedAccountId: String?,
    maxVisible: Int = 3
): List<MethodAffordability> {
    if (accounts.size <= maxVisible) return accounts
    val top = accounts.take(maxVisible).toMutableList()
    if (selectedAccountId != null && top.none { it.id == selectedAccountId }) {
        val selected = accounts.firstOrNull { it.id == selectedAccountId }
        if (selected != null && top.isNotEmpty()) {
            top[top.lastIndex] = selected
        }
    }
    return top
}

internal fun formatWalletPillLabels(
    accounts: List<MethodAffordability>
): Map<String, String> {
    val baseNames = accounts.associate { it.id to it.label.substringBefore(" • ").trim() }
    val counts = baseNames.values.groupingBy { it.lowercase() }.eachCount()

    return accounts.associate { account ->
        val base = baseNames[account.id] ?: account.label
        val isDuplicate = (counts[base.lowercase()] ?: 0) > 1
        val pillLabel = if (isDuplicate && account.label.contains(" • ")) {
            val suffix = account.label.substringAfter(" • ").trim()
            val shortSuffix = if (suffix.length > 8) suffix.take(8) else suffix
            "$base • $shortSuffix"
        } else {
            base
        }
        account.id to pillLabel
    }
}
