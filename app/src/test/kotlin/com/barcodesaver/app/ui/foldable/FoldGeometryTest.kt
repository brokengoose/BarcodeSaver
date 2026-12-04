package com.barcodesaver.app.ui.foldable

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoldGeometryTest {

    @Test
    fun `returns SinglePane when fold is null`() {
        val container = Rect(0f, 120f, 1080f, 2200f)
        val result = computeFoldSplit(container, fold = null)
        assertEquals(FoldSplitLayout.SinglePane, result)
    }

    @Test
    fun `splits vertically on zero-width FLAT crease and avoids crossing fold`() {
        val container = Rect(0f, 100f, 1800f, 2000f)
        val fold = FoldGeometry(
            boundsInWindow = Rect(900f, 0f, 900f, 2200f),
            orientation = FoldOrientation.VERTICAL,
            isSeparating = false,
            isHalfOpened = false,
        )

        val result = computeFoldSplit(container, fold)
        assertTrue(result is FoldSplitLayout.VerticalSplit)
        val split = result as FoldSplitLayout.VerticalSplit
        assertEquals(900f, split.leftWidthPx, 0.01f)
        assertEquals(0f, split.hingeWidthPx, 0.01f)
        assertEquals(900f, split.rightWidthPx, 0.01f)
        assertEquals(container.width, split.leftWidthPx + split.hingeWidthPx + split.rightWidthPx, 0.01f)

        val barcodePane = if (split.barcodeOnLeft) {
            Rect(container.left, container.top, container.left + split.leftWidthPx, container.bottom)
        } else {
            Rect(container.right - split.rightWidthPx, container.top, container.right, container.bottom)
        }
        assertFalse(barcodePane.overlaps(fold.boundsInWindow))
    }

    @Test
    fun `splits vertically on non-zero HALF_OPENED hinge`() {
        val container = Rect(0f, 100f, 1840f, 2100f)
        val fold = FoldGeometry(
            boundsInWindow = Rect(900f, 0f, 940f, 2200f),
            orientation = FoldOrientation.VERTICAL,
            isSeparating = true,
            isHalfOpened = true,
        )

        val result = computeFoldSplit(container, fold)
        assertTrue(result is FoldSplitLayout.VerticalSplit)
        val split = result as FoldSplitLayout.VerticalSplit
        assertEquals(900f, split.leftWidthPx, 0.01f)
        assertEquals(40f, split.hingeWidthPx, 0.01f)
        assertEquals(900f, split.rightWidthPx, 0.01f)
        assertEquals(container.width, split.leftWidthPx + split.hingeWidthPx + split.rightWidthPx, 0.01f)
    }

    @Test
    fun `splits horizontally on tabletop fold`() {
        val container = Rect(0f, 120f, 1800f, 2120f)
        val fold = FoldGeometry(
            boundsInWindow = Rect(0f, 1100f, 1800f, 1140f),
            orientation = FoldOrientation.HORIZONTAL,
            isSeparating = true,
            isHalfOpened = true,
        )

        val result = computeFoldSplit(container, fold)
        assertTrue(result is FoldSplitLayout.HorizontalSplit)
        val split = result as FoldSplitLayout.HorizontalSplit
        assertEquals(980f, split.topHeightPx, 0.01f)
        assertEquals(40f, split.hingeHeightPx, 0.01f)
        assertEquals(980f, split.bottomHeightPx, 0.01f)
        assertTrue(split.barcodeOnTop)
        assertEquals(container.height, split.topHeightPx + split.hingeHeightPx + split.bottomHeightPx, 0.01f)
    }

    @Test
    fun `returns SinglePane when fold is outside container bounds`() {
        val container = Rect(1000f, 120f, 1800f, 2120f)
        val fold = FoldGeometry(
            boundsInWindow = Rect(900f, 0f, 920f, 2200f),
            orientation = FoldOrientation.VERTICAL,
            isSeparating = true,
            isHalfOpened = false,
        )

        val result = computeFoldSplit(container, fold)
        assertEquals(FoldSplitLayout.SinglePane, result)
    }
}
