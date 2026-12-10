package com.dragselectcompose.core.internal

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.floor

/**
 * The bounds of a visible item, split into main axis and cross axis.
 *
 * Main axis values are relative to the start of the content, after the before content padding, in the scrolling
 * direction. Cross axis values are relative to the start of the content on the other axis.
 */
internal class DragSelectItemBounds(
    val index: Int,
    val mainStart: Int,
    val mainSize: Int,
    val crossStart: Int = 0,
    val crossSize: Int = Int.MAX_VALUE,
) {
    fun contains(
        main: Int,
        cross: Int,
    ): Boolean =
        main >= mainStart &&
            main - mainStart < mainSize &&
            cross >= crossStart &&
            cross - crossStart < crossSize
}

/**
 * A snapshot of a lazy layout that drag select can hit-test and scroll.
 *
 * It hides the differences between lazy grids and lazy lists, so the gesture code works for both.
 */
internal interface DragSelectLayout {
    /**
     * Whether the main axis is vertical.
     */
    val isVertical: Boolean

    /**
     * Whether items are laid out from the end of the main axis, as with `reverseLayout` or a horizontal layout in a
     * right-to-left layout direction.
     */
    val isMainAxisReversed: Boolean

    /**
     * The content padding before the first item on the main axis, in pixels.
     */
    val beforeContentPadding: Int

    /**
     * The content padding before the first item on the cross axis, in pixels. Layout info does not expose it, so it
     * comes from the `contentPadding` passed to the modifier.
     */
    val beforeContentPaddingCross: Int

    /**
     * The size of the viewport on the main axis, in pixels.
     */
    val viewportMainSize: Int

    /**
     * The total number of items in the layout.
     */
    val totalItemsCount: Int

    /**
     * The bounds of the items that are currently visible.
     */
    val visibleItems: List<DragSelectItemBounds>

    /**
     * Scrolls the layout by [pixels] on the main axis. Positive values scroll towards later items.
     */
    suspend fun scrollBy(pixels: Float)
}

/**
 * A pointer position mapped into the content coordinates of a [DragSelectLayout].
 */
internal class ContentPosition(
    val main: Float,
    val cross: Float,
)

/**
 * Maps the [pointer] position, relative to the layout, into content coordinates.
 *
 * The main axis is mirrored when [DragSelectLayout.isMainAxisReversed] is true, then the before content padding is
 * removed. The cross axis has its before content padding removed.
 */
internal fun DragSelectLayout.toContentPosition(pointer: Offset): ContentPosition {
    val main = if (isVertical) pointer.y else pointer.x
    val cross = if (isVertical) pointer.x else pointer.y
    val logicalMain = if (isMainAxisReversed) viewportMainSize - main else main
    return ContentPosition(main = logicalMain - beforeContentPadding, cross = cross - beforeContentPaddingCross)
}

/**
 * Finds the index of the visible item under the [pointer], or null if there is none.
 */
internal fun DragSelectLayout.itemIndexAt(pointer: Offset): Int? {
    val position = toContentPosition(pointer)
    val main = floor(position.main).toInt()
    val cross = floor(position.cross).toInt()
    return visibleItems.firstOrNull { it.contains(main, cross) }?.index
}

/**
 * Finds the index of the visible item under the [pointer].
 *
 * When no item is hit, it returns the index of the last item if that item is visible and the pointer is past its
 * start on the main axis. Otherwise it returns null.
 */
internal fun DragSelectLayout.itemIndexOrLastAt(pointer: Offset): Int? {
    itemIndexAt(pointer)?.let { return it }

    val lastIndex = totalItemsCount - 1
    val lastItem = visibleItems.lastOrNull()?.takeIf { it.index == lastIndex } ?: return null
    return if (toContentPosition(pointer).main > lastItem.mainStart) lastIndex else null
}

/**
 * Calculates the auto-scroll speed for the [pointer] position.
 *
 * The speed grows as the pointer moves within [threshold] of a main axis edge. It is positive near the end of the
 * content, negative near the start, and zero elsewhere.
 */
internal fun DragSelectLayout.scrollSpeed(
    pointer: Offset,
    threshold: Float,
): Float {
    val main = if (isVertical) pointer.y else pointer.x
    val distanceFromStart = if (isMainAxisReversed) viewportMainSize - main else main
    val distanceFromEnd = viewportMainSize - distanceFromStart

    return when {
        distanceFromEnd < threshold -> threshold - distanceFromEnd
        distanceFromStart < threshold -> -(threshold - distanceFromStart)
        else -> 0f
    }
}

/**
 * Creates a [DragSelectLayout] from the current layout info of this [LazyGridState].
 */
internal fun LazyGridState.toDragSelectLayout(
    layoutDirection: LayoutDirection,
    contentPadding: PaddingValues,
    density: Density,
): DragSelectLayout = GridDragSelectLayout(this, layoutInfo, layoutDirection, contentPadding, density)

/**
 * Creates a [DragSelectLayout] from the current layout info of this [LazyListState].
 */
internal fun LazyListState.toDragSelectLayout(layoutDirection: LayoutDirection): DragSelectLayout =
    ListDragSelectLayout(this, layoutInfo, layoutDirection)

/**
 * Converts the cross axis start padding of [contentPadding] to pixels.
 *
 * Vertical layouts report physical x offsets, so the left padding applies. Horizontal layouts use the top padding.
 */
private fun crossStartPadding(
    isVertical: Boolean,
    contentPadding: PaddingValues,
    layoutDirection: LayoutDirection,
    density: Density,
): Int =
    with(density) {
        if (isVertical) {
            contentPadding.calculateLeftPadding(layoutDirection).roundToPx()
        } else {
            contentPadding.calculateTopPadding().roundToPx()
        }
    }

private fun isMainAxisReversed(
    isVertical: Boolean,
    reverseLayout: Boolean,
    layoutDirection: LayoutDirection,
): Boolean {
    // Horizontal lazy layouts are placed relative to the layout direction, which mirrors the main axis in RTL.
    val isRtlRow = !isVertical && layoutDirection == LayoutDirection.Rtl
    return reverseLayout != isRtlRow
}

private class GridDragSelectLayout(
    private val state: LazyGridState,
    layoutInfo: LazyGridLayoutInfo,
    layoutDirection: LayoutDirection,
    contentPadding: PaddingValues,
    density: Density,
) : DragSelectLayout {
    override val isVertical: Boolean = layoutInfo.orientation == Orientation.Vertical
    override val isMainAxisReversed: Boolean =
        isMainAxisReversed(isVertical, layoutInfo.reverseLayout, layoutDirection)
    override val beforeContentPadding: Int = layoutInfo.beforeContentPadding
    override val beforeContentPaddingCross: Int =
        crossStartPadding(isVertical, contentPadding, layoutDirection, density)
    override val viewportMainSize: Int =
        if (isVertical) layoutInfo.viewportSize.height else layoutInfo.viewportSize.width
    override val totalItemsCount: Int = layoutInfo.totalItemsCount
    override val visibleItems: List<DragSelectItemBounds> by lazy {
        layoutInfo.visibleItemsInfo.map { info ->
            if (isVertical) {
                DragSelectItemBounds(
                    index = info.index,
                    mainStart = info.offset.y,
                    mainSize = info.size.height,
                    crossStart = info.offset.x,
                    crossSize = info.size.width,
                )
            } else {
                DragSelectItemBounds(
                    index = info.index,
                    mainStart = info.offset.x,
                    mainSize = info.size.width,
                    crossStart = info.offset.y,
                    crossSize = info.size.height,
                )
            }
        }
    }

    override suspend fun scrollBy(pixels: Float) {
        state.scrollBy(pixels)
    }
}

private class ListDragSelectLayout(
    private val state: LazyListState,
    layoutInfo: LazyListLayoutInfo,
    layoutDirection: LayoutDirection,
) : DragSelectLayout {
    override val isVertical: Boolean = layoutInfo.orientation == Orientation.Vertical
    override val isMainAxisReversed: Boolean =
        isMainAxisReversed(isVertical, layoutInfo.reverseLayout, layoutDirection)
    override val beforeContentPadding: Int = layoutInfo.beforeContentPadding

    // List items span the whole cross axis, so cross axis padding never changes which item is hit.
    override val beforeContentPaddingCross: Int = 0
    override val viewportMainSize: Int =
        if (isVertical) layoutInfo.viewportSize.height else layoutInfo.viewportSize.width
    override val totalItemsCount: Int = layoutInfo.totalItemsCount
    override val visibleItems: List<DragSelectItemBounds> by lazy {
        // List items span the whole cross axis, so only the main axis is checked.
        layoutInfo.visibleItemsInfo.map { info ->
            DragSelectItemBounds(index = info.index, mainStart = info.offset, mainSize = info.size)
        }
    }

    override suspend fun scrollBy(pixels: Float) {
        state.scrollBy(pixels)
    }
}
