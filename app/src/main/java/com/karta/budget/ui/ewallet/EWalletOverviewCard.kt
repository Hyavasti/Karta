package com.karta.budget.ui.ewallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles

@Composable
fun EWalletOverviewCard(
    totalWallets: Int,
    totalBalance: Double,
    totalSpent: Double,
    modifier: Modifier = Modifier
) {
    val currency = LocalAppCurrency.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EWalletOverviewMetric(
                label = "E-Wallets",
                value = totalWallets.toString(),
                modifier = Modifier.weight(0.75f)
            )
            EWalletOverviewMetric(
                label = "Total Balance",
                value = currency.format(totalBalance),
                modifier = Modifier.weight(1.2f)
            )
            EWalletOverviewMetric(
                label = "Total Spent",
                value = currency.format(totalSpent),
                modifier = Modifier.weight(1.05f)
            )
        }
    }
}

@Composable
private fun EWalletOverviewMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = KartaNumericTextStyles.rowAmount,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
