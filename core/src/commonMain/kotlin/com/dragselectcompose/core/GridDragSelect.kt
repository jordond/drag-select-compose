package com.dragselectcompose.core

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.unit.dp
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
 * For a `LazyColumn` or `LazyRow`, use [listDragSelect] instead.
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
    )

/**
 * A [Modifier] that enables drag selection for a [LazyGridState].
 *
 * Kept for binary compatibility with callers compiled before `contentPadding` was added.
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
@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
public fun <Item> Modifier.gridDragSelect(
    items: List<Item>,
    state: DragSelectState<Item>,
    enableAutoScroll: Boolean = true,
    autoScrollThreshold: Float? = null,
    enableHaptics: Boolean = true,
    hapticFeedback: HapticFeedback? = null,
): Modifier =
    gridDragSelect(
        items = items,
        state = state,
        enableAutoScroll = enableAutoScroll,
        autoScrollThreshold = autoScrollThreshold,
        enableHaptics = enableHaptics,
        hapticFeedback = hapticFeedback,
        contentPadding = PaddingValues(0.dp),
    )
