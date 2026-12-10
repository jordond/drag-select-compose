package com.dragselectcompose.core

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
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
 * When the grid is in selection mode, holding shift while clicking an item (with a mouse or trackpad on desktop
 * and web, or a hardware keyboard on mobile) selects every item between the last selected item and the clicked
 * one. The existing selection is kept, and the clicked item's own click handler is not invoked.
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

        pointerInput(Unit) {
            detectShiftClick(state) { currentItems }
        }.pointerInput(Unit) {
            detectDragGesturesAfterLongPress(
                onDragStart = { offset ->
                    if (state.shiftClickInProgress) return@detectDragGesturesAfterLongPress

                    state.gridState.itemIndexAtPosition(offset)?.let { startIndex ->
                        val item = currentItems.getOrNull(startIndex)
                        if (item != null && state.selected.contains(item).not()) {
                            haptics?.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.startDrag(item, startIndex)
                        }
                    }
                },
                onDragCancel = state::stopDrag,
                onDragEnd = state::stopDrag,
                onDrag = { change, _ ->
                    state.whenDragging { dragState ->
                        autoScrollSpeed.value = gridState.calculateScrollSpeed(change, scrollThreshold)

                        val itemPosition =
                            gridState.getItemPosition(change.position)
                                ?: return@whenDragging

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
 * Detects a click on an item while shift is held and the grid is in selection mode, then selects the range
 * from the anchor to the clicked item with [DragSelectState.selectRange].
 *
 * Events are read and consumed in [PointerEventPass.Initial], so child click handlers such as `toggleable` do not
 * also react to the click. Clicks without shift, outside selection mode, not on an item, or with a mouse button
 * other than the primary one are left untouched. A shift press on an item in selection mode is handled here until
 * release, however long it is held, and [DragSelectState.shiftClickInProgress] keeps the long-press drag from
 * starting meanwhile. A shift long-press therefore behaves like a shift click, even on an item that is already
 * selected. The range is only selected when the pointer is released within touch slop of where it went down, and
 * not when the gesture is cancelled.
 *
 * @param[state] The [DragSelectState] to update.
 * @param[items] Provides the current list of items in the grid.
 */
private suspend fun <Item> PointerInputScope.detectShiftClick(
    state: DragSelectState<Item>,
    items: () -> List<Item>,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val event = currentEvent
        if (!event.keyboardModifiers.isShiftPressed || !state.inSelectionMode) return@awaitEachGesture
        if (down.type == PointerType.Mouse && !event.buttons.isPrimaryPressed) return@awaitEachGesture

        val index = state.gridState.itemIndexAtPosition(down.position) ?: return@awaitEachGesture
        down.consume()
        state.shiftClickInProgress = true

        try {
            var isClick = true
            do {
                val next = awaitPointerEvent(PointerEventPass.Initial)
                next.changes.forEach { change ->
                    val moved = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                    // A cancelled gesture arrives as a release that is already consumed.
                    val cancelled = change.changedToUpIgnoreConsumed() && change.isConsumed
                    if (moved || cancelled) {
                        isClick = false
                    }
                    change.consume()
                }
            } while (next.changes.any { it.pressed })

            if (isClick) {
                state.selectRange(items(), index)
            }
        } finally {
            state.shiftClickInProgress = false
        }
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
 * Gets the index of the item that was hit by the drag.
 *
 * @param[hitPoint] The point where the drag hit the grid.
 * @return The index of the item that was hit by the drag.
 */
private fun LazyGridState.itemIndexAtPosition(hitPoint: Offset): Int? {
    val layoutPoint = toLayoutPosition(hitPoint).round()
    val found =
        layoutInfo.visibleItemsInfo.find { itemInfo ->
            itemInfo.size.toIntRect().contains(layoutPoint - itemInfo.offset)
        }

    return found?.index
}

/**
 * Gets the index of the item that was hit by the drag.
 *
 * @param[hitPoint] The point where the drag hit the grid.
 * @return The index of the item that was hit by the drag, or the index of the last item if the
 * drag has gone past the last item.
 */
private fun LazyGridState.getItemPosition(hitPoint: Offset): Int? =
    itemIndexAtPosition(hitPoint)
        ?: if (isPastLastItem(hitPoint)) layoutInfo.totalItemsCount - 1 else null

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
    return toLayoutPosition(hitPoint).y > lastItem.offset.y
}

/**
 * Converts a point in the grid's visual space to the space used by [LazyGridState.layoutInfo] item offsets.
 *
 * With [androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo.reverseLayout], item offsets are still
 * measured from the start of the main axis, so the main axis coordinate is mirrored across the viewport.
 *
 * @param[hitPoint] The point in the grid's visual space.
 * @return The point in the item offset space.
 */
private fun LazyGridState.toLayoutPosition(hitPoint: Offset): Offset {
    if (!layoutInfo.reverseLayout) return hitPoint

    val viewport = layoutInfo.viewportSize
    return when (layoutInfo.orientation) {
        Orientation.Vertical -> hitPoint.copy(y = viewport.height - hitPoint.y)
        Orientation.Horizontal -> hitPoint.copy(x = viewport.width - hitPoint.x)
    }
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
