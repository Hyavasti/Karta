package com.karta.budget.ui.wallets

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs

/**
 * Applies a lightweight 60fps scroll-through card animation using [LazyListState] layout info.
 * Cards smoothly scale, shift with subtle vertical parallax, and tilt slightly in 3D as they
 * approach or leave the viewport edges.
 */
fun Modifier.cardScrollCarouselEffect(
    listState: LazyListState,
    itemKey: Any
): Modifier = this.graphicsLayer {
    val layoutInfo = listState.layoutInfo
    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
        ?: return@graphicsLayer

    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
    val itemCenter = itemInfo.offset + (itemInfo.size / 2f)
    val viewportHalfHeight = ((layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset) / 2f)
        .coerceAtLeast(1f)

    val normalizedOffset = ((itemCenter - viewportCenter) / viewportHalfHeight).coerceIn(-1.2f, 1.2f)
    val distance = abs(normalizedOffset).coerceIn(0f, 1f)

    val scale = 1f - (distance * 0.045f)
    scaleX = scale
    scaleY = scale
    rotationX = -normalizedOffset * 5.5f
    translationY = normalizedOffset * 10f
    cameraDistance = 14f * density
}
