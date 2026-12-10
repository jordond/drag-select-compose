package com.dragselectcompose.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class GridDragSelectTest {
    private val items = (0 until 12).toList()

    private fun ComposeUiTest.setGrid(
        enableAutoScroll: Boolean = false,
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
                        .size(150.dp, 200.dp)
                        .testTag("grid")
                        .gridDragSelect(
                            items = items,
                            state = state,
                            enableAutoScroll = enableAutoScroll,
                            enableHaptics = false,
                        ),
            ) {
                items(items) { item ->
                    Box(Modifier.size(50.dp).background(Color.Gray).testTag("item-$item"))
                }
            }
        }
    }

    private fun ComposeUiTest.setGridWithHeader(
        footer: Boolean = false,
        items: List<Int> = this@GridDragSelectTest.items,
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

    private fun ComposeUiTest.center(index: Int): Offset =
        onNodeWithTag("item-$index").fetchSemanticsNode().boundsInRoot.center

    private fun SemanticsNodeInteraction.longPress(
        test: ComposeUiTest,
        at: Offset,
    ) {
        performTouchInput { down(at) }
        test.mainClock.advanceTimeBy(1_000)
        // The first move after the long press only arms the drag; nudge inside the same item.
        performTouchInput { moveTo(at + Offset(1f, 1f)) }
    }

    @Test
    fun longPressSelectsItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            onNodeWithTag("grid").longPress(this, center(4))
            onNodeWithTag("grid").performTouchInput { up() }

            state.selected shouldBe listOf(4)
            state.inSelectionMode shouldBe true
            state.dragState.isDragging shouldBe false
        }

    @Test
    fun dragAfterLongPressSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(center(2)) }
            grid.performTouchInput { moveTo(center(7)) }
            waitForIdle()

            state.selected.toSet() shouldBe (1..7).toSet()
            state.dragState shouldBe DragState(initial = 1, current = 7)

            grid.performTouchInput { up() }
            state.selected.toSet() shouldBe (1..7).toSet()
            state.dragState.isDragging shouldBe false
        }

    @Test
    fun draggingBackDeselectsTail() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(center(7)) }
            grid.performTouchInput { moveTo(center(3)) }
            waitForIdle()

            state.selected.toSet() shouldBe (1..3).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun draggingBackwardsSelectsRangeBeforeStart() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(8))
            grid.performTouchInput { moveTo(center(5)) }
            waitForIdle()

            state.selected.toSet() shouldBe (5..8).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun dragPastLastItemSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(9))
            // Right of the last item's row, in the (empty) trailing cell area below the last item row.
            grid.performTouchInput { moveTo(Offset(center(11).x, center(11).y + 20f)) }
            waitForIdle()

            state.selected.toSet() shouldBe (9..11).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun longPressOnSelectedItemDoesNotRestartDrag() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }
            runOnIdle { state.addSelected(4) }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(4))
            waitForIdle()

            state.dragState.isDragging shouldBe false
            state.selected shouldBe listOf(4)
            grid.performTouchInput { up() }
        }

    @Test
    fun shortTapDoesNotSelect() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            onNodeWithTag("grid").performTouchInput { click(center(2)) }
            waitForIdle()

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe false
        }

    @Test
    fun longPressWithHeaderSelectsPressedItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGridWithHeader { state = it }

            onNodeWithTag("grid").longPress(this, center(4))
            onNodeWithTag("grid").performTouchInput { up() }

            state.selected shouldBe listOf(4)
        }

    @Test
    fun dragWithHeaderSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGridWithHeader { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(center(7)) }
            waitForIdle()

            state.selected.toSet() shouldBe (1..7).toSet()
            state.dragState shouldBe DragState(initial = 1, current = 7)
            grid.performTouchInput { up() }
        }

    @Test
    fun longPressOnHeaderDoesNotSelect() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGridWithHeader { state = it }

            val header = onNodeWithTag("header").fetchSemanticsNode().boundsInRoot.center
            val grid = onNodeWithTag("grid")
            grid.longPress(this, header)
            waitForIdle()

            state.selected shouldBe emptyList()
            state.dragState.isDragging shouldBe false
            grid.performTouchInput { up() }
        }

    @Test
    fun dragOntoHeaderKeepsSelection() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGridWithHeader { state = it }

            val header = onNodeWithTag("header").fetchSemanticsNode().boundsInRoot.center
            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(4))
            grid.performTouchInput { moveTo(center(1)) }
            grid.performTouchInput { moveTo(header) }
            waitForIdle()

            state.selected.toSet() shouldBe (1..4).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun dragPastLastItemWithFooterSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGridWithHeader(footer = true) { state = it }

            val footer = onNodeWithTag("footer").fetchSemanticsNode().boundsInRoot
            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(9))
            grid.performTouchInput { moveTo(Offset(footer.center.x, footer.bottom + 10f)) }
            waitForIdle()

            state.selected.toSet() shouldBe (9..11).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun dragOntoFooterSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGridWithHeader(footer = true) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(9))
            grid.performTouchInput { moveTo(onNodeWithTag("footer").fetchSemanticsNode().boundsInRoot.center) }
            waitForIdle()

            state.selected.toSet() shouldBe (9..11).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun longPressAfterInPlaceListChangeSelectsPressedItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            val stateItems = mutableStateListOf<Int>().apply { addAll(items) }
            setGridWithHeader(items = stateItems) { state = it }

            runOnIdle { stateItems.add(0, 100) }
            waitForIdle()

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(4))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(4)
        }
}
