package com.karta.budget.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.karta.budget.domain.model.TimeRangeFilter
import com.karta.budget.ui.theme.KartaHairlineBorderWidth

@Composable
fun TimeFilterChips(
    selectedRange: TimeRangeFilter,
    onRangeSelected: (TimeRangeFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(TimeRangeFilter.entries, key = { it.name }) { range ->
            val isSelected = range == selectedRange
            Surface(
                onClick = { onRangeSelected(range) },
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = if (isSelected) {
                    null
                } else {
                    BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .semantics { selected = isSelected }
            ) {
                Text(
                    text = range.chipLabel(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

private fun TimeRangeFilter.chipLabel(): String = when (this) {
    TimeRangeFilter.TODAY -> "Today"
    TimeRangeFilter.LAST_3_DAYS -> "Last 3 Days"
    TimeRangeFilter.LAST_7_DAYS -> "Last Week"
    TimeRangeFilter.LAST_30_DAYS -> "Last Month"
}
