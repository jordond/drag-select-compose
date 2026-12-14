package com.dragselectcompose.grid

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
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
 * A wrapper for [LazyColumn] that provides drag selection functionality.
 *
 * You can use [LazyDragSelectListItemScope.SelectableItem] to wrap your item composable to
 * make it selectable via a long press, or when selected via the drag-select.
 *
 * Example usage:
 *
 * ```
 * @Composable
 * fun MyList() {
 *     val items: List<Int> = List(100) { it }
 *     val dragSelectState = rememberDragSelectState<Int>()
 *
 *     LazyDragSelectColumn(
 *         items = items,
 *         state = dragSelectState,
 *         verticalArrangement = Arrangement.spacedBy(3.dp),
 *     ) {
 *         items { item ->
 *             SelectableItem(item = item) { selected ->
 *
 *             }
 *         }
 *     }
 * }
 * ```
 *
 * @see LazyColumn
 * @see LazyDragSelectListItemScope.SelectableItem
 * @param[Item] The type of item in the list.
 * @param[items] The items in the list. Each entry in [content] must map to the item at the same index.
 * @param[modifier] the modifier to apply to this layout.
 * @param[state] the [DragSelectState] that holds the selection. Its grid state is not used.
 * @param[listState] the state object to be used to control or observe the list's scroll state.
 * @param[contentPadding] specify a padding around the whole content.
 * @param[reverseLayout] reverse the direction of scrolling and layout. When `true`, items are laid out in the
 * reverse order and `LazyListState.firstVisibleItemIndex == 0` means that the list is scrolled to the bottom.
 * @param[verticalArrangement] The vertical arrangement of the layout's children.
 * @param[horizontalAlignment] The horizontal alignment applied to the items.
 * @param[flingBehavior] logic describing fling behavior.
 * @param[userScrollEnabled] whether the scrolling via the user gestures or accessibility actions
 * is allowed. You can still scroll programmatically using the state even when it is disabled.
 * @param[enableAutoScroll] whether to enable auto scroll when dragging near the edge of the list.
 * @param[autoScrollThreshold] the distance in pixels from the edge of the list to start auto scroll.
 * @param[enableHaptics] whether to enable haptic feedback when a drag selection starts.
 * @param[hapticFeedback] the haptic feedback to be played when a drag selection starts.
 * @param[content] the [LazyDragSelectListScope] which describes the content.
 */
@Composable
public fun <Item> LazyDragSelectColumn(
    items: List<Item>,
    modifier: Modifier = Modifier,
    state: DragSelectState<Item> = rememberDragSelectState(),
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical =
        if (!reverseLayout) Arrangement.Top else Arrangement.Bottom,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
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

    LazyColumn(
        modifier = dragSelectModifier,
        state = listState,
        contentPadding = contentPadding,
        reverseLayout = reverseLayout,
        verticalArrangement = verticalArrangement,
        horizontalAlignment = horizontalAlignment,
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
