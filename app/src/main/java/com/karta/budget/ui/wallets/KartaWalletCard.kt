package com.karta.budget.ui.wallets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karta.budget.ui.theme.KartaNumericTextStyles

@Composable
fun KartaWalletCard(
    title: String,
    balanceText: String,
    typeBadge: String,
    theme: WalletCardTheme,
    hideBalance: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitleLeft: String? = null,
    balanceCaption: String = "Available"
) {
    val cardShape = RoundedCornerShape(20.dp)
    val displayAmount = if (hideBalance) "••••••" else balanceText

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(cardShape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = cardShape,
        color = Color.Transparent,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, theme.borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(colors = theme.gradientColors))
        ) {
            CardPatternCanvas(
                pattern = theme.pattern,
                accentColor = theme.accentColor,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top peek header: visible even when stacked behind another card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            ),
                            color = theme.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitleLeft.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitleLeft,
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.mutedContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = displayAmount,
                            style = KartaNumericTextStyles.rowAmount.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (displayAmount.length > 13) 14.sp else 16.sp
                            ),
                            color = theme.contentColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = balanceCaption,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = theme.mutedContentColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Bottom row: EMV chip + contactless on left, uppercase type badge on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmvChipGraphic(accentColor = theme.accentColor)
                        ContactlessWaveGraphic(tint = theme.mutedContentColor)
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = theme.badgeBackground
                    ) {
                        Text(
                            text = typeBadge.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp
                            ),
                            color = theme.contentColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardPatternCanvas(
    pattern: WalletCardPattern,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        when (pattern) {
            WalletCardPattern.RIPPLE_ARCS -> {
                val center = Offset(size.width * 0.88f, size.height * 0.82f)
                listOf(0.32f, 0.52f, 0.72f).forEach { factor ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = size.width * factor * 0.55f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            WalletCardPattern.RADIAL_GLOW -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.18f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.85f, size.height * 0.18f)
                )
            }

            WalletCardPattern.GEOMETRIC_GRID -> {
                val lineColor = accentColor.copy(alpha = 0.11f)
                val step = 28.dp.toPx()
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = lineColor,
                        start = Offset(x, size.height),
                        end = Offset(x + size.height * 0.75f, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                    x += step
                }
            }

            WalletCardPattern.WAVE -> {
                val path = Path().apply {
                    moveTo(0f, size.height * 0.72f)
                    cubicTo(
                        size.width * 0.30f, size.height * 0.52f,
                        size.width * 0.65f, size.height * 0.94f,
                        size.width, size.height * 0.62f
                    )
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path = path, color = accentColor.copy(alpha = 0.13f))
            }
        }
    }
}

@Composable
private fun EmvChipGraphic(accentColor: Color) {
    Canvas(modifier = Modifier.size(width = 32.dp, height = 22.dp)) {
        val stroke = Stroke(width = 1.dp.toPx())
        drawRoundRect(
            color = accentColor.copy(alpha = 0.32f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.72f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = stroke
        )
        drawLine(
            color = accentColor.copy(alpha = 0.55f),
            start = Offset(size.width * 0.35f, 0f),
            end = Offset(size.width * 0.35f, size.height),
            strokeWidth = 0.9.dp.toPx()
        )
        drawLine(
            color = accentColor.copy(alpha = 0.55f),
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 0.9.dp.toPx()
        )
    }
}

@Composable
private fun ContactlessWaveGraphic(tint: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val center = Offset(size.width * 0.15f, size.height * 0.5f)
        listOf(0.32f, 0.56f, 0.80f).forEach { factor ->
            val radius = size.width * factor
            drawArc(
                color = tint,
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
