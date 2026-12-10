package com.dragselectcompose.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performMultiModalInput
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

    private fun ComposeUiTest.shiftClick(at: Offset) {
        onNodeWithTag("grid").performMultiModalInput {
            key { keyDown(Key.ShiftLeft) }
            mouse { click(at) }
            key { keyUp(Key.ShiftLeft) }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.longPressAndRelease(index: Int) {
        val grid = onNodeWithTag("grid")
        grid.longPress(this, center(index))
        grid.performTouchInput { up() }
        waitForIdle()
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
    fun shiftClickSelectsRangeFromLongPressAnchor() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            longPressAndRelease(1)
            shiftClick(center(7))

            state.selected.toSet() shouldBe (1..7).toSet()
        }

    @Test
    fun shiftClickExtendsBackwards() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            longPressAndRelease(8)
            shiftClick(center(3))

            state.selected.toSet() shouldBe (3..8).toSet()
        }

    @Test
    fun shiftClickChainsFromLastTarget() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            longPressAndRelease(1)
            shiftClick(center(4))
            shiftClick(center(9))

            state.selected.toSet() shouldBe (1..9).toSet()
        }

    @Test
    fun shiftClickOutsideSelectionModeDoesNothing() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            shiftClick(center(5))

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe false
        }

    @Test
    fun plainMouseClickDoesNotSelectRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            longPressAndRelease(1)
            onNodeWithTag("grid").performMouseInput { click(center(7)) }
            waitForIdle()

            state.selected shouldBe listOf(1)
        }
}
