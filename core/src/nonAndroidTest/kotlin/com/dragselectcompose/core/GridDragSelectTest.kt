package com.dragselectcompose.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.unit.dp
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class GridDragSelectTest {
    private val items = (0 until 12).toList()

    private fun ComposeUiTest.setGrid(
        enableAutoScroll: Boolean = false,
        items: List<Int> = this@GridDragSelectTest.items,
        horizontal: Boolean = false,
        reverseLayout: Boolean = false,
        initialSelection: List<Int> = emptyList(),
        outerModifier: Modifier = Modifier,
        onState: (DragSelectState<Int>) -> Unit,
    ) {
        setContent {
            val state = rememberDragSelectState<Int>(initialSelection = initialSelection)
            onState(state)
            val modifier =
                Modifier
                    .size(if (horizontal) 200.dp else 150.dp, if (horizontal) 150.dp else 200.dp)
                    .testTag("grid")
                    .then(outerModifier)
                    .gridDragSelect(
                        items = items,
                        state = state,
                        enableAutoScroll = enableAutoScroll,
                        enableHaptics = false,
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
                    modifier = modifier,
                    reverseLayout = reverseLayout,
                    content = content,
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = state.gridState,
                    modifier = modifier,
                    reverseLayout = reverseLayout,
                    content = content,
                )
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

    private fun ComposeUiTest.shiftLongPress(index: Int) {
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

    @Test
    fun heldShiftClickOnUnselectedItemSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            longPressAndRelease(1)
            val grid = onNodeWithTag("grid")
            grid.performMultiModalInput {
                key { keyDown(Key.ShiftLeft) }
                mouse {
                    moveTo(center(7))
                    press()
                }
            }
            mainClock.advanceTimeBy(1_000)
            grid.performMultiModalInput {
                mouse { release() }
                key { keyUp(Key.ShiftLeft) }
            }
            waitForIdle()

            state.selected.toSet() shouldBe (1..7).toSet()
            state.dragState.isDragging shouldBe false
        }

    @Test
    fun shiftSecondaryClickDoesNotSelectRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            longPressAndRelease(1)
            onNodeWithTag("grid").performMultiModalInput {
                key { keyDown(Key.ShiftLeft) }
                mouse {
                    moveTo(center(7))
                    press(MouseButton.Secondary)
                    release(MouseButton.Secondary)
                }
                key { keyUp(Key.ShiftLeft) }
            }
            waitForIdle()

            state.selected shouldBe listOf(1)
        }

    @Test
    fun shiftDragPastTouchSlopDoesNotSelectRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            longPressAndRelease(1)
            onNodeWithTag("grid").performMultiModalInput {
                key { keyDown(Key.ShiftLeft) }
                mouse {
                    moveTo(center(7))
                    press()
                    moveTo(center(10))
                    release()
                }
                key { keyUp(Key.ShiftLeft) }
            }
            waitForIdle()

            state.selected shouldBe listOf(1)
        }

    @Test
    fun shiftClickSelectsRangeInReverseLayout() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(reverseLayout = true) { state = it }

            longPressAndRelease(2)
            shiftClick(center(9))

            state.selected.toSet() shouldBe (2..9).toSet()
        }

    @Test
    fun shiftClickSelectsRangeInReversedHorizontalGrid() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(horizontal = true, reverseLayout = true) { state = it }

            longPressAndRelease(1)
            shiftClick(center(8))

            state.selected.toSet() shouldBe (1..8).toSet()
        }

    @Test
    fun shiftClickSelectsRangeInHorizontalGrid() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(horizontal = true) { state = it }

            longPressAndRelease(1)
            shiftClick(center(8))

            state.selected.toSet() shouldBe (1..8).toSet()
        }

    @Test
    fun shiftClickRangesFromAnchorScrolledOffScreen() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(items = (0 until 60).toList()) { state = it }

            longPressAndRelease(1)
            runOnIdle { state.gridState.requestScrollToItem(45) }
            waitForIdle()
            shiftClick(center(47))

            state.selected.toSet() shouldBe (1..47).toSet()
        }

    @Test
    fun shiftClickOnEmptyGridDoesNothing() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(items = emptyList()) { state = it }
            runOnIdle { state.enableSelectionMode() }

            shiftClick(Offset(10f, 10f))

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe true
        }

    @Test
    fun shiftClickRangesFromInitialSelection() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(initialSelection = listOf(0, 2)) { state = it }

            shiftClick(center(5))

            state.selected.toSet() shouldBe setOf(0, 2, 3, 4, 5)
        }

    @Test
    fun shiftClickAfterSelectionEmptiedIgnoresOldAnchor() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            longPressAndRelease(1)
            runOnIdle {
                state.removeSelected(1)
                state.enableSelectionMode()
            }
            shiftClick(center(7))

            state.selected shouldBe listOf(7)
        }

    @Test
    fun cancelledShiftClickDoesNotSelectRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            // A cancelled gesture reaches the detector as a release that is already consumed, so consume the
            // release before the grid sees it to stand in for a cancel.
            val consumeRelease =
                Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change ->
                                if (change.changedToUpIgnoreConsumed()) change.consume()
                            }
                        }
                    }
                }
            setGrid(outerModifier = consumeRelease) { state = it }

            longPressAndRelease(1)
            shiftClick(center(7))

            state.selected shouldBe listOf(1)
            state.shiftClickInProgress shouldBe false
        }

    @Test
    fun shiftLongPressOnSelectedItemActsAsShiftClick() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            longPressAndRelease(1)
            shiftClick(center(5))
            shiftLongPress(3)

            state.selected.toSet() shouldBe (1..5).toSet()
            state.dragState.isDragging shouldBe false
            state.anchorKey shouldBe 3
        }

    @Test
    fun shiftLongPressOutsideSelectionModeStartsSelection() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            shiftLongPress(4)

            state.selected shouldBe listOf(4)
            state.inSelectionMode shouldBe true
        }
}
