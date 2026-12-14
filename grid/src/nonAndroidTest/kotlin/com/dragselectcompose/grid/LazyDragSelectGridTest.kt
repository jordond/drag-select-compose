package com.dragselectcompose.grid

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMultiModalInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.dragselectcompose.core.DragSelectState
import com.dragselectcompose.core.rememberDragSelectState
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class LazyDragSelectGridTest {
    private val items = (0 until 12).toList()

    private fun ComposeUiTest.setGrid(
        header: Boolean,
        indexed: Boolean = false,
        footer: Boolean = false,
        items: List<Int> = this@LazyDragSelectGridTest.items,
        onState: (DragSelectState<Int>) -> Unit,
    ) {
        setContent {
            val state = rememberDragSelectState<Int>()
            onState(state)
            LazyDragSelectVerticalGrid(
                columns = GridCells.Fixed(3),
                items = items,
                state = state,
                enableAutoScroll = false,
                enableHaptics = false,
                modifier = Modifier.size(150.dp, 300.dp).testTag("grid"),
            ) {
                if (header) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.size(150.dp, 50.dp).testTag("header"))
                    }
                }
                if (indexed) {
                    itemsIndexed { _, item -> Cell(item) }
                } else {
                    items { item -> Cell(item) }
                }
                if (footer) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.size(150.dp, 20.dp).testTag("footer"))
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.setHorizontalGrid(onState: (DragSelectState<Int>) -> Unit) {
        setContent {
            val state = rememberDragSelectState<Int>()
            onState(state)
            LazyDragSelectHorizontalGrid(
                rows = GridCells.Fixed(3),
                items = items,
                state = state,
                enableAutoScroll = false,
                enableHaptics = false,
                modifier = Modifier.size(300.dp, 150.dp).testTag("grid"),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.size(50.dp, 150.dp).testTag("header"))
                }
                items { item -> Cell(item) }
            }
        }
    }

    @Composable
    private fun LazyDragSelectGridItemScope<Int>.Cell(item: Int) {
        SelectableItem(
            item = item,
            modifier = Modifier.size(50.dp).testTag("item-$item"),
            enableIconIndicator = false,
            animateSelection = false,
        ) {
            Box(Modifier.size(50.dp).background(Color.Gray))
        }
    }

    private fun ComposeUiTest.bounds(index: Int): Rect = onNodeWithTag("item-$index").fetchSemanticsNode().boundsInRoot

    private fun ComposeUiTest.longPressAndRelease(at: Offset) {
        val grid = onNodeWithTag("grid")
        grid.performTouchInput { down(at) }
        mainClock.advanceTimeBy(1_000)
        grid.performTouchInput { moveTo(at + Offset(1f, 1f)) }
        grid.performTouchInput { up() }
    }

    private fun ComposeUiTest.center(tag: String): Offset = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center

    private fun ComposeUiTest.center(index: Int): Offset = center("item-$index")

    private fun SemanticsNodeInteraction.longPress(
        test: ComposeUiTest,
        at: Offset,
    ) {
        performTouchInput { down(at) }
        test.mainClock.advanceTimeBy(1_000)
        // The first move after the long press only arms the drag; nudge inside the same item.
        performTouchInput { moveTo(at + Offset(1f, 1f)) }
    }

    private fun ComposeUiTest.shiftClick(
        tag: String,
        at: Offset,
    ) {
        onNodeWithTag(tag).performMultiModalInput {
            key { keyDown(Key.ShiftLeft) }
            mouse { click(at) }
            key { keyUp(Key.ShiftLeft) }
        }
        waitForIdle()
    }

    @Test
    fun longPressWithHeaderSelectsPressedItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(header = true) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(4))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(4)
        }

    @Test
    fun dragWithHeaderSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(header = true) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(center(7)) }
            waitForIdle()

            state.selected.toSet() shouldBe (1..7).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun dragWithHeaderAndIndexedItemsSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(header = true, indexed = true) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(2))
            grid.performTouchInput { moveTo(center(10)) }
            waitForIdle()

            state.selected.toSet() shouldBe (2..10).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun longPressOnHeaderDoesNotSelect() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(header = true) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center("header"))
            waitForIdle()

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe false
            grid.performTouchInput { up() }
        }

    @Test
    fun dragWithoutHeaderSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(header = false) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(center(7)) }
            waitForIdle()

            state.selected.toSet() shouldBe (1..7).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun dragOntoFooterSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(header = true, footer = true) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(9))
            grid.performTouchInput { moveTo(center("footer")) }
            waitForIdle()

            state.selected.toSet() shouldBe (9..11).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun horizontalGridWithHeaderSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setHorizontalGrid { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(center(7)) }
            waitForIdle()

            state.selected.toSet() shouldBe (1..7).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun longPressOnHeaderWithEmptyItemsDoesNotSelect() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(header = true, footer = true, items = emptyList()) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center("header"))
            grid.performTouchInput { moveTo(center("footer")) }
            waitForIdle()

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe false
            grid.performTouchInput { up() }
        }

    @Test
    fun verticalGridPassesContentPaddingToHitTesting() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setContent {
                val dragSelectState = rememberDragSelectState<Int>()
                state = dragSelectState
                LazyDragSelectVerticalGrid(
                    columns = GridCells.Fixed(3),
                    items = items,
                    state = dragSelectState,
                    contentPadding = PaddingValues(start = 30.dp),
                    enableAutoScroll = false,
                    enableHaptics = false,
                    modifier = Modifier.size(180.dp, 200.dp).testTag("grid"),
                ) {
                    items { item ->
                        Box(Modifier.size(50.dp).background(Color.Gray).testTag("item-$item"))
                    }
                }
            }

            // Near the right edge of item 1, which would hit item 2 if the start padding were ignored.
            longPressAndRelease(Offset(bounds(1).right - 3f, bounds(1).center.y))

            state.selected shouldBe listOf(1)
        }

    @Test
    fun horizontalGridPassesContentPaddingToHitTesting() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setContent {
                val dragSelectState = rememberDragSelectState<Int>()
                state = dragSelectState
                LazyDragSelectHorizontalGrid(
                    rows = GridCells.Fixed(3),
                    items = items,
                    state = dragSelectState,
                    contentPadding = PaddingValues(top = 30.dp),
                    enableAutoScroll = false,
                    enableHaptics = false,
                    modifier = Modifier.size(256.dp, 180.dp).testTag("grid"),
                ) {
                    items { item ->
                        Box(Modifier.size(50.dp).background(Color.Gray).testTag("item-$item"))
                    }
                }
            }

            // Near the bottom edge of item 1, which would hit item 2 if the top padding were ignored.
            longPressAndRelease(Offset(bounds(1).center.x, bounds(1).bottom - 3f))

            state.selected shouldBe listOf(1)
        }

    @Test
    fun shiftClickWithHeaderSelectsRangeAndIgnoresHeader() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(header = true) { state = it }

            longPressAndRelease(center(1))
            waitForIdle()
            shiftClick("grid", center(7))

            state.selected.toSet() shouldBe (1..7).toSet()

            shiftClick("grid", center("header"))

            state.selected.toSet() shouldBe (1..7).toSet()
        }
}
