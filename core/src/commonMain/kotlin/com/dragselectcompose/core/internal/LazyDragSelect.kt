package com.dragselectcompose.core.internal

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dragselectcompose.core.DragSelectState
import com.dragselectcompose.core.DragState
import com.dragselectcompose.core.GridDragSelectDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Adds the long press and drag gesture that selects [items] in any lazy layout described by [layout], and the
 * shift+click gesture that selects a range while in selection mode.
 *
 * The [contentPadding] is passed to [layout] for the cross axis start padding. The [layout] provider is called on
 * every gesture event, so it always sees the current layout info. [resolveIndex] maps a hit item to its position in
 * [items], or returns null if the item is not selectable.
 */
internal fun <Item> Modifier.lazyDragSelect(
    items: List<Item>,
    state: DragSelectState<Item>,
    layout: (LayoutDirection, PaddingValues, Density) -> DragSelectLayout,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    enableAutoScroll: Boolean,
    autoScrollThreshold: Float?,
    enableHaptics: Boolean,
    hapticFeedback: HapticFeedback?,
    resolveIndex: (DragSelectItemBounds) -> Int? = { it.index },
): Modifier =
    composed {
        val scrollThreshold: Float = autoScrollThreshold ?: GridDragSelectDefaults.autoScrollThreshold
        val layoutDirection = LocalLayoutDirection.current
        val density = LocalDensity.current
        val currentContentPadding by rememberUpdatedState(contentPadding)
        val currentLayout by rememberUpdatedState { layout(layoutDirection, currentContentPadding, density) }

        if (enableAutoScroll) {
            LaunchedEffect(state.autoScrollSpeed.value) {
                if (state.autoScrollSpeed.value == 0f) return@LaunchedEffect

                while (isActive) {
                    currentLayout().scrollBy(state.autoScrollSpeed.value)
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
            detectShiftClick(
                state = state,
                indexAt = { offset -> currentLayout().itemIndexAt(offset, currentResolveIndex) },
                items = { currentItems },
            )
        }.pointerInput(Unit) {
            detectDragGesturesAfterLongPress(
                onDragStart = onDragStart@{ offset ->
                    if (state.shiftClickInProgress) return@onDragStart

                    currentLayout().itemIndexAt(offset, currentResolveIndex)?.let { startIndex ->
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
                        val lazyLayout = currentLayout()
                        autoScrollSpeed.value = lazyLayout.scrollSpeed(change.position, scrollThreshold)

                        val itemPosition =
                            lazyLayout.itemIndexOrLastAt(
                                pointer = change.position,
                                lastItemIndex = currentItems.lastIndex,
                                resolveIndex = currentResolveIndex,
                            )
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
 * Detects a click on an item while shift is held and the layout is in selection mode, then selects the range
 * from the anchor to the clicked item with [DragSelectState.selectRange].
 *
 * Events are read and consumed in [PointerEventPass.Initial], so child click handlers such as `toggleable` do not
 * also react to the click. Clicks without shift, outside selection mode, not on a selectable item, or with a mouse
 * button other than the primary one are left untouched. A shift press on an item in selection mode is handled here
 * until release, however long it is held, and [DragSelectState.shiftClickInProgress] keeps the long-press drag from
 * starting meanwhile. A shift long-press therefore behaves like a shift click, even on an item that is already
 * selected. The range is not selected if any pointer moves further than touch slop from where the first pointer
 * went down at any point before release, or if the gesture is cancelled.
 *
 * The clicked item is captured on press and looked up again in the current items on release, so a list that changes
 * while the click is held still ranges to the clicked item. If the item is gone by then, nothing is selected.
 *
 * @param[state] The [DragSelectState] to update.
 * @param[indexAt] Returns the position in the items list of the selectable item under a pointer, or `null`.
 * @param[items] Provides the current list of items in the layout.
 */
private suspend fun <Item> PointerInputScope.detectShiftClick(
    state: DragSelectState<Item>,
    indexAt: (Offset) -> Int?,
    items: () -> List<Item>,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val event = currentEvent
        if (!event.keyboardModifiers.isShiftPressed || !state.inSelectionMode) return@awaitEachGesture
        if (down.type == PointerType.Mouse && !event.buttons.isPrimaryPressed) return@awaitEachGesture

        val target = indexAt(down.position)?.let { items().getOrNull(it) } ?: return@awaitEachGesture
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
                val currentItems = items()
                val targetKey = state.compareSelector(target)
                val index = currentItems.indexOfFirst { state.compareSelector(it) == targetKey }
                if (index >= 0) state.selectRange(currentItems, index)
            }
        } finally {
            state.shiftClickInProgress = false
        }
    }
}

/**
 * Gets a list of items that are selected based on the current drag state.
 *
 * @receiver The list of items in the layout.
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
