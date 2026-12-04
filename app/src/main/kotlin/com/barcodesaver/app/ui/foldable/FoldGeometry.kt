package com.barcodesaver.app.ui.foldable

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/**
 * Orientation of a physical fold or hinge on a foldable device.
 */
enum class FoldOrientation {
    VERTICAL,
    HORIZONTAL,
}

/**
 * Window-space description of a detected [FoldingFeature].
 */
data class FoldGeometry(
    val boundsInWindow: Rect,
    val orientation: FoldOrientation,
    val isSeparating: Boolean,
    val isHalfOpened: Boolean,
)

/**
 * Computed layout strategy for displaying a barcode without crossing a folding area.
 */
sealed interface FoldSplitLayout {
    data object SinglePane : FoldSplitLayout

    data class VerticalSplit(
        val leftWidthPx: Float,
        val hingeWidthPx: Float,
        val rightWidthPx: Float,
        val barcodeOnLeft: Boolean,
    ) : FoldSplitLayout

    data class HorizontalSplit(
        val topHeightPx: Float,
        val hingeHeightPx: Float,
        val bottomHeightPx: Float,
        val barcodeOnTop: Boolean,
    ) : FoldSplitLayout
}

/**
 * Computes how [containerBounds] (in window coordinates) should split around [fold] so that
 * the barcode graphic never crosses the folding area. Splits on both FLAT creases and
 * HALF_OPENED hinges whenever [fold] intersects [containerBounds] with viable panes.
 */
fun computeFoldSplit(
    containerBounds: Rect,
    fold: FoldGeometry?,
    minPaneSizePx: Float = 160f,
): FoldSplitLayout {
    if (fold == null || containerBounds.width <= 0f || containerBounds.height <= 0f) {
        return FoldSplitLayout.SinglePane
    }

    return when (fold.orientation) {
        FoldOrientation.VERTICAL -> {
            val overlapsVertically =
                fold.boundsInWindow.bottom > containerBounds.top &&
                    fold.boundsInWindow.top < containerBounds.bottom
            val insideHorizontally =
                fold.boundsInWindow.left > containerBounds.left &&
                    fold.boundsInWindow.right < containerBounds.right
            if (!overlapsVertically || !insideHorizontally) {
                return FoldSplitLayout.SinglePane
            }
            val leftWidth = fold.boundsInWindow.left - containerBounds.left
            val hingeWidth = (fold.boundsInWindow.right - fold.boundsInWindow.left).coerceAtLeast(0f)
            val rightWidth = containerBounds.right - fold.boundsInWindow.right
            if (leftWidth >= minPaneSizePx && rightWidth >= minPaneSizePx) {
                FoldSplitLayout.VerticalSplit(
                    leftWidthPx = leftWidth,
                    hingeWidthPx = hingeWidth,
                    rightWidthPx = rightWidth,
                    barcodeOnLeft = leftWidth >= rightWidth - 1f,
                )
            } else {
                FoldSplitLayout.SinglePane
            }
        }

        FoldOrientation.HORIZONTAL -> {
            val overlapsHorizontally =
                fold.boundsInWindow.right > containerBounds.left &&
                    fold.boundsInWindow.left < containerBounds.right
            val insideVertically =
                fold.boundsInWindow.top > containerBounds.top &&
                    fold.boundsInWindow.bottom < containerBounds.bottom
            if (!overlapsHorizontally || !insideVertically) {
                return FoldSplitLayout.SinglePane
            }
            val topHeight = fold.boundsInWindow.top - containerBounds.top
            val hingeHeight = (fold.boundsInWindow.bottom - fold.boundsInWindow.top).coerceAtLeast(0f)
            val bottomHeight = containerBounds.bottom - fold.boundsInWindow.bottom
            if (topHeight >= minPaneSizePx && bottomHeight >= minPaneSizePx) {
                FoldSplitLayout.HorizontalSplit(
                    topHeightPx = topHeight,
                    hingeHeightPx = hingeHeight,
                    bottomHeightPx = bottomHeight,
                    barcodeOnTop = topHeight >= minPaneSizePx,
                )
            } else {
                FoldSplitLayout.SinglePane
            }
        }
    }
}

/**
 * Observes the current window's [FoldingFeature] via Jetpack WindowManager and exposes it as
 * Compose state. Returns null when not on a foldable/spanned display or in preview contexts.
 */
@Composable
fun rememberFoldGeometry(): FoldGeometry? {
    val activity = LocalContext.current.findActivity()
    val foldGeometry by produceState<FoldGeometry?>(initialValue = null, key1 = activity) {
        if (activity == null) {
            value = null
            return@produceState
        }
        WindowInfoTracker.getOrCreate(activity)
            .windowLayoutInfo(activity)
            .collect { layoutInfo ->
                val feature = layoutInfo.displayFeatures
                    .filterIsInstance<FoldingFeature>()
                    .firstOrNull()
                value = feature?.toFoldGeometry()
            }
    }
    return foldGeometry
}

private fun FoldingFeature.toFoldGeometry(): FoldGeometry {
    val composeRect = Rect(
        left = bounds.left.toFloat(),
        top = bounds.top.toFloat(),
        right = bounds.right.toFloat(),
        bottom = bounds.bottom.toFloat(),
    )
    val foldOrientation = if (orientation == FoldingFeature.Orientation.VERTICAL) {
        FoldOrientation.VERTICAL
    } else {
        FoldOrientation.HORIZONTAL
    }
    return FoldGeometry(
        boundsInWindow = composeRect,
        orientation = foldOrientation,
        isSeparating = isSeparating,
        isHalfOpened = state == FoldingFeature.State.HALF_OPENED,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
