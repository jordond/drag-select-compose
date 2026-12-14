package com.dragselectcompose.core

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import com.dragselectcompose.core.internal.lazyDragSelect
import com.dragselectcompose.core.internal.toDragSelectLayout

/**
 * A [Modifier] that enables drag selection for a `LazyColumn` or `LazyRow` controlled by a [LazyListState].
 *
 * Pass the same [listState] to the lazy list. The [DragSelectState.gridState] is not used by this modifier.
 *
 * Example usage:
 *
 * ```
 * val items: List<Int> = (0..100).map { it }
 * val dragSelectState = rememberDragSelectState<Int>()
 * val listState = rememberLazyListState()
 *
 * LazyColumn(
 *     state = listState,
 *     modifier = Modifier.listDragSelect(
 *         items = items,
 *         state = dragSelectState,
 *         listState = listState,
 *     ),
 * ) {
 *    // Build your list
 * }
 * ```
 *
 * The index of each item in the list must match its index in [items], so do not mix in extra `item {}` entries or
 * sticky headers.
 *
 * When the list is in selection mode, holding shift while clicking an item with a mouse or trackpad selects every
 * item between the last selected item and the clicked one. The existing selection is kept, and the clicked item's own
 * click handler is not invoked. A touch press made while a hardware keyboard's shift key is held is handled the same
 * way, so it does not scroll the list.
 *
 * @param[Item] The type of item in the list.
 * @param[items] The list of items in the lazy list.
 * @param[state] The [DragSelectState] for maintaining state.
 * @param[listState] The [LazyListState] of the lazy list this modifier is applied to.
 * @param[enableAutoScroll] Whether to enable auto-scrolling when dragging near the edge of the list.
 * @param[autoScrollThreshold] The distance from the edge of the list to start auto-scrolling.
 * @param[enableHaptics] Whether to enable haptic feedback when dragging.
 * @param[hapticFeedback] The [HapticFeedback] to use, defaults to [GridDragSelectDefaults.hapticsFeedback].
 * @return A [Modifier] that enables drag selection for a [LazyListState].
 */
public fun <Item> Modifier.listDragSelect(
    items: List<Item>,
    state: DragSelectState<Item>,
    listState: LazyListState,
    enableAutoScroll: Boolean = true,
    autoScrollThreshold: Float? = null,
    enableHaptics: Boolean = true,
    hapticFeedback: HapticFeedback? = null,
): Modifier =
    lazyDragSelect(
        items = items,
        state = state,
        layout = { layoutDirection, _, _ -> listState.toDragSelectLayout(layoutDirection) },
        enableAutoScroll = enableAutoScroll,
        autoScrollThreshold = autoScrollThreshold,
        enableHaptics = enableHaptics,
        hapticFeedback = hapticFeedback,
    )
