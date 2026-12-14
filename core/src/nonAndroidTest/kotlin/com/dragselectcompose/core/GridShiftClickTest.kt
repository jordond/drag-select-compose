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

@OptIn(ExperimentalTestApi::class)
class GridShiftClickTest {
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
    fun shiftClickAfterDeselectingAllWithPersistedModeSelectsOnlyClickedItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(persistSelectionMode = { true }) { state = it }

            longPressAndRelease(1)
            runOnIdle { state.removeSelected(1) }
            state.inSelectionMode shouldBe true
            shiftClick(center(7))

            state.selected shouldBe listOf(7)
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

    @Test
    fun shiftClickSelectsRangeWithTopContentPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(height = 256.dp, contentPadding = PaddingValues(top = 56.dp)) { state = it }

            longPressAndRelease(1)
            shiftClick(center(7))

            state.selected.toSet() shouldBe (1..7).toSet()
        }

    @Test
    fun shiftClickSelectsRangeInRtlWithStartPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(
                width = 180.dp,
                contentPadding = PaddingValues(start = 30.dp),
                layoutDirection = LayoutDirection.Rtl,
            ) { state = it }

            longPressAndRelease(1)
            // The left edge of item 4 would hit item 5 if the RTL padding were ignored.
            shiftClick(Offset(bounds(4).left + 3f, center(4).y))

            state.selected.toSet() shouldBe (1..4).toSet()
        }

    @Test
    fun shiftClickWithHeaderSelectsRangeAndIgnoresHeader() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGridWithHeader { state = it }

            longPressAndRelease(1)
            shiftClick(center(7))

            state.selected.toSet() shouldBe (1..7).toSet()

            shiftClick(onNodeWithTag("header").fetchSemanticsNode().boundsInRoot.center)

            state.selected.toSet() shouldBe (1..7).toSet()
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
    fun heldShiftClickRangesToPressedItemWhenListChanges() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            val stateItems = mutableStateListOf<Int>().apply { addAll(gridTestItems) }
            setGrid(items = stateItems) { state = it }

            longPressAndRelease(1)
            val grid = onNodeWithTag("grid")
            grid.performMultiModalInput {
                key { keyDown(Key.ShiftLeft) }
                mouse {
                    moveTo(center(4))
                    press()
                }
            }
            runOnIdle { stateItems.add(0, 100) }
            waitForIdle()
            grid.performMultiModalInput {
                mouse { release() }
                key { keyUp(Key.ShiftLeft) }
            }
            waitForIdle()

            state.selected.toSet() shouldBe (1..4).toSet()
        }

    @Test
    fun heldShiftClickDoesNothingWhenPressedItemIsRemoved() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            val stateItems = mutableStateListOf<Int>().apply { addAll(gridTestItems) }
            setGrid(items = stateItems) { state = it }

            longPressAndRelease(1)
            val grid = onNodeWithTag("grid")
            grid.performMultiModalInput {
                key { keyDown(Key.ShiftLeft) }
                mouse {
                    moveTo(center(4))
                    press()
                }
            }
            runOnIdle { stateItems.remove(4) }
            waitForIdle()
            grid.performMultiModalInput {
                mouse { release() }
                key { keyUp(Key.ShiftLeft) }
            }
            waitForIdle()

            state.selected shouldBe listOf(1)
        }
}
