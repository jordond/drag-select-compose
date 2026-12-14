package com.dragselectcompose.grid

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.unit.dp
import com.dragselectcompose.core.DragSelectState
import com.dragselectcompose.core.listDragSelect
import com.dragselectcompose.core.rememberDragSelectState

/**
 * A wrapper for [LazyRow] that provides drag selection functionality.
 *
 * You can use [LazyDragSelectListItemScope.SelectableItem] to wrap your item composable to
 * make it selectable via a long press, or when selected via the drag-select.
 *
 * Example usage:
 *
 * ```
 * @Composable
 * fun MyRow() {
 *     val items: List<Int> = List(100) { it }
 *     val dragSelectState = rememberDragSelectState<Int>()
 *
 *     LazyDragSelectRow(
 *         items = items,
 *         state = dragSelectState,
 *         horizontalArrangement = Arrangement.spacedBy(3.dp),
 *     ) {
 *         items { item ->
 *             SelectableItem(item = item, aspectRatio = 1f) { selected ->
 *
 *             }
 *         }
 *     }
 * }
 * ```
 *
 * @see LazyRow
 * @see LazyDragSelectListItemScope.SelectableItem
 * @param[Item] The type of item in the list.
 * @param[items] The items in the list. Each entry in [content] must map to the item at the same index.
 * @param[modifier] the modifier to apply to this layout.
 * @param[state] the [DragSelectState] that holds the selection. Its grid state is not used.
 * @param[listState] the state object to be used to control or observe the list's scroll state.
 * @param[contentPadding] specify a padding around the whole content.
 * @param[reverseLayout] reverse the direction of scrolling and layout. When `true`, items are laid out in the
 * reverse order and `LazyListState.firstVisibleItemIndex == 0` means that the row is scrolled to the end.
 * @param[horizontalArrangement] The horizontal arrangement of the layout's children.
 * @param[verticalAlignment] The vertical alignment applied to the items.
 * @param[flingBehavior] logic describing fling behavior.
 * @param[userScrollEnabled] whether the scrolling via the user gestures or accessibility actions
 * is allowed. You can still scroll programmatically using the state even when it is disabled.
 * @param[enableAutoScroll] whether to enable auto scroll when dragging near the edge of the row.
 * @param[autoScrollThreshold] the distance in pixels from the edge of the row to start auto scroll.
 * @param[enableHaptics] whether to enable haptic feedback when a drag selection starts.
 * @param[hapticFeedback] the haptic feedback to be played when a drag selection starts.
 * @param[content] the [LazyDragSelectListScope] which describes the content.
 */
@Composable
public fun <Item> LazyDragSelectRow(
    items: List<Item>,
    modifier: Modifier = Modifier,
    state: DragSelectState<Item> = rememberDragSelectState(),
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reverseLayout: Boolean = false,
    horizontalArrangement: Arrangement.Horizontal =
        if (!reverseLayout) Arrangement.Start else Arrangement.End,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    flingBehavior: FlingBehavior = ScrollableDefaults.flingBehavior(),
    userScrollEnabled: Boolean = true,
    enableAutoScroll: Boolean = true,
    autoScrollThreshold: Float? = null,
    enableHaptics: Boolean = true,
    hapticFeedback: HapticFeedback? = null,
    content: LazyDragSelectListScope<Item>.() -> Unit,
) {
    val dragSelectModifier =
        modifier.listDragSelect(
            items = items,
            state = state,
            listState = listState,
            enableAutoScroll = userScrollEnabled && enableAutoScroll,
            autoScrollThreshold = autoScrollThreshold,
            enableHaptics = enableHaptics,
            hapticFeedback = hapticFeedback,
        )

    LazyRow(
        modifier = dragSelectModifier,
        state = listState,
        contentPadding = contentPadding,
        reverseLayout = reverseLayout,
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = verticalAlignment,
        flingBehavior = flingBehavior,
        userScrollEnabled = userScrollEnabled,
        content = {
            val scope =
                DefaultLazyDragSelectListScope(
                    listScope = this,
                    items = items,
                    stateProvider = { state },
                )

            content(scope)
        },
    )
}
