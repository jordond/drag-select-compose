package com.dragselectcompose.core

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toIntRect
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * A [Modifier] that enables drag selection for a [LazyGridState].
 *
 * Example usage:
 *
 * ```
 * val items: List<Int> = (0..100).map { it }
 *
 * LazyVerticalGrid(
 *     state = dragSelectState.lazyGridState,
 *     columns = GridCells.Adaptive(minSize = 128.dp),
 *     verticalArrangement = Arrangement.spacedBy(3.dp),
 *     horizontalArrangement = Arrangement.spacedBy(3.dp),
 *     modifier = modifier.gridDragSelect(
 *         items = items,
 *         state = dragSelectState,
 *     ),
 * ) {
 *    // Build your gird
 * }
 * ```
 *
 * The grid's lazy index is used as the position in [items], so the grid must contain only [items].
 * If the grid also has headers, footers or other items, every lazy index after them is shifted and
 * the wrong item is selected. Use the overload that takes a `key` for those grids.
 *
 * @param[Item] The type of item in the grid.
 * @param[items] The list of items in the grid.
 * @param[state] The [DragSelectState] for maintaining state
 * @param[enableAutoScroll] Whether to enable auto-scrolling when dragging near the edge of the grid.
 * @param[autoScrollThreshold] The distance from the edge of the grid to start auto-scrolling.
 * @param[enableHaptics] Whether to enable haptic feedback when dragging.
 * @param[hapticFeedback] The [HapticFeedback] to use, defaults to [GridDragSelectDefaults.hapticsFeedback].
 * @return A [Modifier] that enables drag selection for a [LazyGridState].
 */
public fun <Item> Modifier.gridDragSelect(
    items: List<Item>,
    state: DragSelectState<Item>,
    enableAutoScroll: Boolean = true,
    autoScrollThreshold: Float? = null,
    enableHaptics: Boolean = true,
    hapticFeedback: HapticFeedback? = null,
): Modifier =
    gridDragSelectImpl(
        items = items,
        state = state,
        enableAutoScroll = enableAutoScroll,
        autoScrollThreshold = autoScrollThreshold,
        enableHaptics = enableHaptics,
        hapticFeedback = hapticFeedback,
        resolveIndex = { info -> info.index },
    )

/**
 * A [Modifier] that enables drag selection for a [LazyGridState] whose content has items that are
 * not part of [items], such as headers or footers.
 *
 * Pass the same [key] that is given to the grid's `items(key = ...)` call. A hit on a grid item is
 * mapped to its position in [items] by looking up the item's key. Grid items whose key is not
 * produced by [key], like a header added with `item(key = "header")`, are ignored and can not
 * start a selection. Dragging onto one leaves the selection unchanged, except for a trailing grid
 * item like a footer, which extends the selection to the last item.
 *
 * If the grid's `items` call has no `key`, the grid uses its own default keys. They never match
 * [key], so nothing can be selected.
 *
 * The key is looked up in the current contents of [items] when a gesture hits a grid item, so a list
 * that is changed in place, such as a `SnapshotStateList`, is always matched against its latest
 * contents. Each lookup scans [items] until the key is found.
 *
 * Example usage:
 *
 * ```
 * LazyVerticalGrid(
 *     state = dragSelectState.gridState,
 *     columns = GridCells.Adaptive(minSize = 128.dp),
 *     modifier = modifier.gridDragSelect(
 *         items = items,
 *         state = dragSelectState,
 *         key = { it.id },
 *     ),
 * ) {
 *     item(key = "header", span = { GridItemSpan(maxLineSpan) }) { Header() }
 *     items(items, key = { it.id }) { item -> Item(item) }
 * }
 * ```
 *
 * @param[Item] The type of item in the grid.
 * @param[items] The list of items in the grid.
 * @param[state] The [DragSelectState] for maintaining state
 * @param[key] Returns the grid key for an item. Must match the key used when adding [items] to the
 * grid.
 * @param[enableAutoScroll] Whether to enable auto-scrolling when dragging near the edge of the grid.
 * @param[autoScrollThreshold] The distance from the edge of the grid to start auto-scrolling.
 * @param[enableHaptics] Whether to enable haptic feedback when dragging.
 * @param[hapticFeedback] The [HapticFeedback] to use, defaults to [GridDragSelectDefaults.hapticsFeedback].
 * @return A [Modifier] that enables drag selection for a [LazyGridState].
 */
public fun <Item> Modifier.gridDragSelect(
    items: List<Item>,
    state: DragSelectState<Item>,
    key: (item: Item) -> Any,
    enableAutoScroll: Boolean = true,
    autoScrollThreshold: Float? = null,
    enableHaptics: Boolean = true,
    hapticFeedback: HapticFeedback? = null,
): Modifier =
    gridDragSelectImpl(
        items = items,
        state = state,
        enableAutoScroll = enableAutoScroll,
        autoScrollThreshold = autoScrollThreshold,
        enableHaptics = enableHaptics,
        hapticFeedback = hapticFeedback,
        resolveIndex = { info -> items.indexOfKey(info.key, key) },
    )

/**
 * A [Modifier] that enables drag selection for a [LazyGridState], using [itemIndexForLazyIndex] to
 * map a grid item index to a position in [items].
 *
 * This is used by the `LazyDragSelect*Grid` wrappers, which know which grid items come from [items].
 * When [itemIndexForLazyIndex] returns `null` the grid item is not selectable.
 *
 * @param[Item] The type of item in the grid.
 * @param[items] The list of items in the grid.
 * @param[state] The [DragSelectState] for maintaining state
 * @param[enableAutoScroll] Whether to enable auto-scrolling when dragging near the edge of the grid.
 * @param[autoScrollThreshold] The distance from the edge of the grid to start auto-scrolling.
 * @param[enableHaptics] Whether to enable haptic feedback when dragging.
 * @param[hapticFeedback] The [HapticFeedback] to use, defaults to [GridDragSelectDefaults.hapticsFeedback].
 * @param[itemIndexForLazyIndex] Maps a grid item index to a position in [items], or `null` if the
 * grid item is not one of [items].
 * @return A [Modifier] that enables drag selection for a [LazyGridState].
 */
@InternalDragSelectApi
public fun <Item> Modifier.gridDragSelectInternal(
    items: List<Item>,
    state: DragSelectState<Item>,
    enableAutoScroll: Boolean,
    autoScrollThreshold: Float?,
    enableHaptics: Boolean,
    hapticFeedback: HapticFeedback?,
    itemIndexForLazyIndex: (lazyIndex: Int) -> Int?,
): Modifier =
    gridDragSelectImpl(
        items = items,
        state = state,
        enableAutoScroll = enableAutoScroll,
        autoScrollThreshold = autoScrollThreshold,
        enableHaptics = enableHaptics,
        hapticFeedback = hapticFeedback,
        resolveIndex = { info -> itemIndexForLazyIndex(info.index) },
    )

/**
 * Finds the position of the item whose key matches [gridKey].
 *
 * @param[gridKey] The key of the grid item that was hit.
 * @param[key] Returns the grid key for an item.
 * @return The position of the matching item, or `null` if no item has that key.
 */
private fun <Item> List<Item>.indexOfKey(
    gridKey: Any,
    key: (item: Item) -> Any,
): Int? = indexOfFirst { key(it) == gridKey }.takeIf { it >= 0 }

private fun <Item> Modifier.gridDragSelectImpl(
    items: List<Item>,
    state: DragSelectState<Item>,
    enableAutoScroll: Boolean,
    autoScrollThreshold: Float?,
    enableHaptics: Boolean,
    hapticFeedback: HapticFeedback?,
    resolveIndex: (LazyGridItemInfo) -> Int?,
): Modifier =
    composed {
        val scrollThreshold: Float = autoScrollThreshold ?: GridDragSelectDefaults.autoScrollThreshold
        if (enableAutoScroll) {
            LaunchedEffect(state.autoScrollSpeed.value) {
                if (state.autoScrollSpeed.value == 0f) return@LaunchedEffect

                while (isActive) {
                    state.gridState.scrollBy(state.autoScrollSpeed.value)
                    delay(10)
                }
            }
        }

        val haptics: HapticFeedback? =
            if (!enableHaptics) {
                null
            } else {
                hapticFeedback ?: GridDragSelectDefaults.hapticsFeedback
            }

        val currentItems by rememberUpdatedState(items)
        val currentResolveIndex by rememberUpdatedState(resolveIndex)

        pointerInput(Unit) {
            detectDragGesturesAfterLongPress(
                onDragStart = onDragStart@{ offset ->
                    val startIndex =
                        state.gridState
                            .itemAtPosition(offset)
                            ?.let(currentResolveIndex)
                            ?: return@onDragStart
                    val item = currentItems.getOrNull(startIndex)
                    if (item != null && state.selected.contains(item).not()) {
                        haptics?.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.startDrag(item, startIndex)
                    }
                },
                onDragCancel = state::stopDrag,
                onDragEnd = state::stopDrag,
                onDrag = { change, _ ->
                    state.whenDragging { dragState ->
                        autoScrollSpeed.value = gridState.calculateScrollSpeed(change, scrollThreshold)

                        val itemPosition =
                            gridState.getItemPosition(
                                hitPoint = change.position,
                                lastItemIndex = currentItems.lastIndex,
                                resolveIndex = currentResolveIndex,
                            ) ?: return@whenDragging

                        val newSelection =
                            currentItems.getSelectedItems(itemPosition, dragState, state::isSelected)

                        updateDrag(current = itemPosition)
                        updateSelected(newSelection)
                    }
                },
            )
        }
    }

/**
 * Calculates the auto-scroll speed based on the current drag position.
 *
 * @param[change] The [PointerInputChange] for the current drag position.
 * @param[scrollThreshold] The distance from the edge of the grid to start auto-scrolling.
 * @return The auto-scroll speed.
 */
private fun LazyGridState.calculateScrollSpeed(
    change: PointerInputChange,
    scrollThreshold: Float,
): Float {
    val distanceFromTop: Float = change.position.y
    val distanceFromBottom: Float = layoutInfo.viewportSize.height - distanceFromTop

    return when {
        distanceFromBottom < scrollThreshold -> scrollThreshold - distanceFromBottom
        distanceFromTop < scrollThreshold -> -(scrollThreshold - distanceFromTop)
        else -> 0f
    }
}

/**
 * Gets the grid item that was hit by the drag.
 *
 * @param[hitPoint] The point where the drag hit the grid.
 * @return The [LazyGridItemInfo] of the grid item that was hit by the drag, or `null` if none was hit.
 */
private fun LazyGridState.itemAtPosition(hitPoint: Offset): LazyGridItemInfo? =
    layoutInfo.visibleItemsInfo.find { itemInfo ->
        itemInfo.size.toIntRect().contains(hitPoint.round() - itemInfo.offset)
    }

/**
 * Gets the position in the items list of the item that was hit by the drag.
 *
 * @param[hitPoint] The point where the drag hit the grid.
 * @param[lastItemIndex] The index of the last item in the items list.
 * @param[resolveIndex] Maps a grid item to its position in the items list, or `null` if it is not
 * selectable.
 * @return The position of the item that was hit by the drag, [lastItemIndex] if the drag has gone
 * past the last grid item or hit a trailing grid item like a footer, or `null` if no selectable item
 * was hit.
 */
private fun LazyGridState.getItemPosition(
    hitPoint: Offset,
    lastItemIndex: Int,
    resolveIndex: (LazyGridItemInfo) -> Int?,
): Int? {
    if (lastItemIndex < 0) return null

    val hit = itemAtPosition(hitPoint)
    val resolved = hit?.let(resolveIndex)
    return when {
        resolved != null -> resolved
        isPastLastItem(hitPoint) -> lastItemIndex
        else -> null
    }
}

/**
 * Determines if the drag has gone past the last item in the list.
 *
 * @param[hitPoint] The point where the drag hit the grid.
 * @return True if the drag has gone past the last item in the list, false otherwise.
 */
private fun LazyGridState.isPastLastItem(hitPoint: Offset): Boolean {
    // Get the last item in the list
    val lastItem =
        layoutInfo.visibleItemsInfo
            .lastOrNull()
            ?.takeIf { it.index == layoutInfo.totalItemsCount - 1 }
            ?: return false

    // Determine if we have dragged past the last item in the list
    return hitPoint.y > lastItem.offset.y
}

/**
 * Gets a list of items that are selected based on the current drag state.
 *
 * @receiver The list of items in the grid.
 * @param[itemPosition] The position of the item that was hit by the drag.
 * @param[dragState] The current drag state.
 * @param[isSelected] A function to determine if an item is selected.
 * @return A list of items that are selected based on the current drag state.
 */
private fun <Item> List<Item>.getSelectedItems(
    itemPosition: Int,
    dragState: DragState,
    isSelected: (Item) -> Boolean,
): List<Item> {
    val (initial, current) = dragState.run { initial to current }
    return filterIndexed { index, item ->
        // Determine if the item is within the drag range
        val withinRange = index in initial..itemPosition || index in itemPosition..initial

        // Determine if the item was previously selected and is still within the drag range
        val selected = isSelected(item)
        val previouslySelectedInRange =
            selected && index !in initial..current && index !in current..initial

        withinRange || previouslySelectedInRange
    }
}
