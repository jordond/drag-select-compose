package com.dragselectcompose.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performMultiModalInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** The items shown by the grid test helpers. */
internal val gridTestItems: List<Int> = (0 until 12).toList()

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.setGrid(
    enableAutoScroll: Boolean = false,
    items: List<Int> = gridTestItems,
    horizontal: Boolean = false,
    reverseLayout: Boolean = false,
    initialSelection: List<Int> = emptyList(),
    outerModifier: Modifier = Modifier,
    width: Dp = if (horizontal) 200.dp else 150.dp,
    height: Dp = if (horizontal) 150.dp else 200.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalSpacing: Dp = 0.dp,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    persistSelectionMode: () -> Boolean = { false },
    onState: (DragSelectState<Int>) -> Unit,
) {
    setContent {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            val state =
                rememberDragSelectState<Int>(
                    initialSelection = initialSelection,
                    persistSelectionMode = persistSelectionMode(),
                )
            onState(state)
            val modifier =
                Modifier
                    .size(width, height)
                    .testTag("grid")
                    .then(outerModifier)
                    .gridDragSelect(
                        items = items,
                        state = state,
                        enableAutoScroll = enableAutoScroll,
                        enableHaptics = false,
                        contentPadding = contentPadding,
                    )
            val content: LazyGridScope.() -> Unit = {
                items(items) { item ->
                    Box(Modifier.size(50.dp).background(Color.Gray).testTag("item-$item"))
                }
            }
            if (horizontal) {
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(3),
                    state = state.gridState,
                    contentPadding = contentPadding,
                    modifier = modifier,
                    reverseLayout = reverseLayout,
                    content = content,
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = state.gridState,
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                    modifier = modifier,
                    reverseLayout = reverseLayout,
                    content = content,
                )
            }
        }
    }
}

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.bounds(index: Int): Rect = onNodeWithTag("item-$index").fetchSemanticsNode().boundsInRoot

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.setGridWithHeader(
    footer: Boolean = false,
    items: List<Int> = gridTestItems,
    onState: (DragSelectState<Int>) -> Unit,
) {
    setContent {
        val state = rememberDragSelectState<Int>()
        onState(state)
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = state.gridState,
            modifier =
                Modifier
                    .size(150.dp, 300.dp)
                    .testTag("grid")
                    .gridDragSelect(
                        items = items,
                        state = state,
                        key = { it },
                        enableAutoScroll = false,
                        enableHaptics = false,
                    ),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.size(150.dp, 50.dp).testTag("header"))
            }
            items(items, key = { it }) { item ->
                Box(Modifier.size(50.dp).background(Color.Gray).testTag("item-$item"))
            }
            if (footer) {
                item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.size(150.dp, 20.dp).testTag("footer"))
                }
            }
        }
    }
}

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.center(index: Int): Offset =
    onNodeWithTag("item-$index").fetchSemanticsNode().boundsInRoot.center

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.shiftClick(at: Offset) {
    onNodeWithTag("grid").performMultiModalInput {
        key { keyDown(Key.ShiftLeft) }
        mouse { click(at) }
        key { keyUp(Key.ShiftLeft) }
    }
    waitForIdle()
}

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.shiftLongPress(index: Int) {
    val grid = onNodeWithTag("grid")
    grid.performMultiModalInput {
        key { keyDown(Key.ShiftLeft) }
        mouse {
            moveTo(center(index))
            press()
        }
    }
    mainClock.advanceTimeBy(1_000)
    grid.performMultiModalInput {
        mouse { release() }
        key { keyUp(Key.ShiftLeft) }
    }
    waitForIdle()
}

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.longPressAndRelease(index: Int) {
    val grid = onNodeWithTag("grid")
    grid.longPress(this, center(index))
    grid.performTouchInput { up() }
    waitForIdle()
}

@OptIn(ExperimentalTestApi::class)
internal fun SemanticsNodeInteraction.longPress(
    test: ComposeUiTest,
    at: Offset,
) {
    performTouchInput { down(at) }
    test.mainClock.advanceTimeBy(1_000)
    // The first move after the long press only arms the drag; nudge inside the same item.
    performTouchInput { moveTo(at + Offset(1f, 1f)) }
}
