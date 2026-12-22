package com.karta.budget.ui.components

import com.karta.budget.ui.settings.LocalAppCurrency

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karta.budget.domain.model.CategoryTotal
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.accentColor
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ExpenseDonutChart(
    totalAmount: Double,
    breakdown: List<CategoryTotal>,
    selectedCategory: ExpenseCategory?,
    modifier: Modifier = Modifier,
    chartSize: Dp = 220.dp,
    strokeWidth: Dp = 22.dp
) {
    val currency = LocalAppCurrency.current
    val formattedTotal = currency.format(totalAmount)
    val centerAmountText = formatDonutCenterAmount(totalAmount, currency.symbol, formattedTotal)
    val innerMaxWidth = (chartSize - (strokeWidth * 2) - 20.dp).coerceAtLeast(80.dp)
    val positiveSlices = breakdown.filter { it.totalAmount > 0.0 }
    val sliceTotal = positiveSlices.sumOf { it.totalAmount }
    val trackColor = MaterialTheme.colorScheme.outline

    val sweepProgress by animateFloatAsState(
        targetValue = if (sliceTotal > 0.0) 1f else 0f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "donut_sweep"
    )

    Box(
        modifier = modifier
            .size(chartSize)
            .semantics(mergeDescendants = true) {
                contentDescription = "Expenses total $formattedTotal"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val arcDiameter = size.minDimension - strokePx
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            val arcSize = Size(arcDiameter, arcDiameter)
            val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Butt)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = strokeStyle
            )

            if (sliceTotal > 0.0 && positiveSlices.isNotEmpty()) {
                val gapDegrees = if (positiveSlices.size > 1) 3f else 0f
                val availableDegrees = (360f - (gapDegrees * positiveSlices.size)) * sweepProgress
                var startAngle = -90f

                positiveSlices.forEach { item ->
                    val fraction = (item.totalAmount / sliceTotal).toFloat()
                    val sweep = (fraction * availableDegrees).coerceAtLeast(0f)
                    val isDimmed = selectedCategory != null && selectedCategory != item.category
                    val segmentColor = item.category.accentColor().copy(
                        alpha = if (isDimmed) 0.25f else 1f
                    )

                    if (sweep > 0f) {
                        drawArc(
                            color = segmentColor,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = strokeStyle
                        )
                    }
                    startAngle += sweep + gapDegrees
                }
            }
        }

        Column(
            modifier = Modifier.widthIn(max = innerMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "EXPENSES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = centerAmountText,
                style = KartaNumericTextStyles.heroAmount.copy(
                    fontSize = when {
                        centerAmountText.length > 12 -> 18.sp
                        centerAmountText.length > 9 -> 22.sp
                        else -> 26.sp
                    }
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun formatDonutCenterAmount(
    amount: Double,
    symbol: String,
    fullFormatted: String
): String {
    val absAmount = kotlin.math.abs(amount)
    return when {
        absAmount >= 1_000_000_000.0 -> String.format(Locale.US, "%s%.2fB", symbol, amount / 1_000_000_000.0)
        absAmount >= 1_000_000.0 -> String.format(Locale.US, "%s%.2fM", symbol, amount / 1_000_000.0)
        else -> fullFormatted
    }
}
