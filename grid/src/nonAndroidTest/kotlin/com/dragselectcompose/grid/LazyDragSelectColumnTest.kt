package com.dragselectcompose.grid

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMultiModalInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.dragselectcompose.core.DragSelectState
import com.dragselectcompose.core.rememberDragSelectState
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class LazyDragSelectColumnTest {
    private val items = (0 until 12).toList()

    private fun ComposeUiTest.setColumn(onState: (DragSelectState<Int>) -> Unit) {
        setContent {
            val state = rememberDragSelectState<Int>()
            onState(state)
            LazyDragSelectColumn(
                items = items,
                state = state,
                enableAutoScroll = false,
                enableHaptics = false,
                modifier = Modifier.size(150.dp, 200.dp).testTag("list"),
            ) {
                items { item ->
                    SelectableItem(
                        item = item,
                        animateSelection = false,
                        selectedIcon = { Box(Modifier.testTag("selected-$item")) },
                        unselectedIcon = { Box(Modifier.testTag("unselected-$item")) },
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .background(Color.Gray)
                                .testTag("item-$item"),
                        )
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.center(index: Int): Offset =
        onNodeWithTag("item-$index", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center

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
    fun selectableItemTogglesOnClickInSelectionMode() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { state = it }

            onNodeWithTag("item-1", useUnmergedTree = true).performClick()
            waitForIdle()
            state.selected shouldBe emptyList()

            runOnIdle { state.enableSelectionMode() }
            onNodeWithTag("item-1", useUnmergedTree = true).performClick()
            waitForIdle()
            state.selected shouldBe listOf(1)

            onNodeWithTag("item-1", useUnmergedTree = true).performClick()
            waitForIdle()
            state.selected shouldBe emptyList()
        }

    @Test
    fun longPressAndDragSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { state = it }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            list.performTouchInput { moveTo(center(2)) }
            list.performTouchInput { up() }
            waitForIdle()

            state.selected.toSet() shouldBe (0..2).toSet()
        }

    @Test
    fun indicatorOnlyShowsInSelectionMode() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { state = it }

            onNodeWithTag("selected-0", useUnmergedTree = true).assertDoesNotExist()
            onNodeWithTag("unselected-0", useUnmergedTree = true).assertDoesNotExist()

            runOnIdle { state.addSelected(0) }
            waitForIdle()

            onNodeWithTag("selected-0", useUnmergedTree = true).assertExists()
            onNodeWithTag("unselected-1", useUnmergedTree = true).assertExists()
        }

    @Test
    fun lazyDragSelectRowSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setContent {
                state = rememberDragSelectState()
                LazyDragSelectRow(
                    items = items,
                    state = state,
                    enableAutoScroll = false,
                    enableHaptics = false,
                    modifier = Modifier.size(200.dp, 150.dp).testTag("list"),
                ) {
                    items { item ->
                        SelectableItem(item = item, animateSelection = false) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .width(50.dp)
                                    .background(Color.Gray)
                                    .testTag("item-$item"),
                            )
                        }
                    }
                }
            }

            val list = onNodeWithTag("list")
            list.longPress(this, center(1))
            list.performTouchInput { moveTo(center(3)) }
            list.performTouchInput { up() }
            waitForIdle()

            state.selected.toSet() shouldBe (1..3).toSet()
        }

    @Test
    fun shiftClickSelectsRangeWithoutTogglingClickedItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { state = it }

            val list = onNodeWithTag("list")
            list.longPress(this, center(1))
            list.performTouchInput { up() }
            waitForIdle()

            shiftClick("list", center(3))

            state.selected.toSet() shouldBe (1..3).toSet()
        }
}
