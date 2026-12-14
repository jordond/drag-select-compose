package com.dragselectcompose.core

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.unit.dp
import com.dragselectcompose.core.internal.DragSelectItemBounds
import com.dragselectcompose.core.internal.lazyDragSelect
import com.dragselectcompose.core.internal.toDragSelectLayout

/**
 * A [Modifier] that enables drag selection for a [LazyGridState].
 *
 * Example usage:
 *
 * ```
 * val items: List<Int> = (0..100).map { it }
 *
 * val padding = PaddingValues(16.dp)
 *
 * LazyVerticalGrid(
 *     state = dragSelectState.gridState,
 *     columns = GridCells.Adaptive(minSize = 128.dp),
 *     contentPadding = padding,
 *     verticalArrangement = Arrangement.spacedBy(3.dp),
 *     horizontalArrangement = Arrangement.spacedBy(3.dp),
 *     modifier = modifier.gridDragSelect(
 *         items = items,
 *         state = dragSelectState,
 *         contentPadding = padding,
 *     ),
 * ) {
 *    // Build your gird
 * }
 * ```
 *
 * Works with vertical and horizontal grids, and respects `reverseLayout`, right-to-left layout direction and the
 * content padding on both axes.
 *
 * The grid's lazy index is used as the position in [items], so the grid must contain only [items].
 * If the grid also has headers, footers or other items, every lazy index after them is shifted and
 * the wrong item is selected. Use the overload that takes a `key` for those grids.
 *
 * For a `LazyColumn` or `LazyRow`, use [listDragSelect] instead.
 *
 * When the grid is in selection mode, holding shift while clicking an item with a mouse or trackpad selects every
 * item between the last selected item and the clicked one. The existing selection is kept, and the clicked item's own
 * click handler is not invoked. A touch press made while a hardware keyboard's shift key is held is handled the same
 * way, so it does not scroll the grid.
 *
 * @param[Item] The type of item in the grid.
 * @param[items] The list of items in the grid.
 * @param[state] The [DragSelectState] for maintaining state
 * @param[enableAutoScroll] Whether to enable auto-scrolling when dragging near the edge of the grid.
 * @param[autoScrollThreshold] The distance from the edge of the grid to start auto-scrolling.
 * @param[enableHaptics] Whether to enable haptic feedback when dragging.
 * @param[hapticFeedback] The [HapticFeedback] to use, defaults to [GridDragSelectDefaults.hapticsFeedback].
 * @param[contentPadding] The `contentPadding` passed to the lazy grid. The main-axis padding is read from the grid's
 * layout info, but the cross-axis padding is not exposed there, so pass the same value here for touches to hit the
 * correct item when the grid has left and right padding (vertical grid) or top and bottom padding (horizontal grid).
 * @return A [Modifier] that enables drag selection for a [LazyGridState].
 */
public fun <Item> Modifier.gridDragSelect(
    items: List<Item>,
    state: DragSelectState<Item>,
    enableAutoScroll: Boolean = true,
    autoScrollThreshold: Float? = null,
    enableHaptics: Boolean = true,
    hapticFeedback: HapticFeedback? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
): Modifier =
    gridDragSelectImpl(
        items = items,
        state = state,
        enableAutoScroll = enableAutoScroll,
        autoScrollThreshold = autoScrollThreshold,
        enableHaptics = enableHaptics,
        hapticFeedback = hapticFeedback,
        contentPadding = contentPadding,
        resolveIndex = { bounds -> bounds.index },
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
 * Shift+click range selection works as in the overload without a `key`. Grid items whose key is not produced by
 * [key], such as headers, are ignored by it.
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
 * @param[contentPadding] The `contentPadding` passed to the lazy grid, see the overload without a `key`.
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
    contentPadding: PaddingValues = PaddingValues(0.dp),
): Modifier =
    gridDragSelectImpl(
        items = items,
        state = state,
        enableAutoScroll = enableAutoScroll,
        autoScrollThreshold = autoScrollThreshold,
        enableHaptics = enableHaptics,
        hapticFeedback = hapticFeedback,
        contentPadding = contentPadding,
        resolveIndex = { bounds -> items.indexOfKey(bounds.key, key) },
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
 * @param[contentPadding] The `contentPadding` passed to the lazy grid.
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
    contentPadding: PaddingValues,
    itemIndexForLazyIndex: (lazyIndex: Int) -> Int?,
): Modifier =
    gridDragSelectImpl(
        items = items,
        state = state,
        enableAutoScroll = enableAutoScroll,
        autoScrollThreshold = autoScrollThreshold,
        enableHaptics = enableHaptics,
        hapticFeedback = hapticFeedback,
        contentPadding = contentPadding,
        resolveIndex = { bounds -> itemIndexForLazyIndex(bounds.index) },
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
    contentPadding: PaddingValues,
    resolveIndex: (DragSelectItemBounds) -> Int?,
): Modifier =
    lazyDragSelect(
        items = items,
        state = state,
        layout = { layoutDirection, padding, density ->
            state.gridState.toDragSelectLayout(layoutDirection, padding, density)
        },
        contentPadding = contentPadding,
        enableAutoScroll = enableAutoScroll,
        autoScrollThreshold = autoScrollThreshold,
        enableHaptics = enableHaptics,
        hapticFeedback = hapticFeedback,
        resolveIndex = resolveIndex,
    )
