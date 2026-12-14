package com.dragselectcompose.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMultiModalInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ListDragSelectTest {
    private fun ComposeUiTest.setColumn(
        items: List<Int> = (0 until 12).toList(),
        enableAutoScroll: Boolean = false,
        contentPadding: PaddingValues = PaddingValues(0.dp),
        reverseLayout: Boolean = false,
        onState: (DragSelectState<Int>, LazyListState) -> Unit,
    ) {
        setContent {
            val state = rememberDragSelectState<Int>()
            val listState = rememberLazyListState()
            onState(state, listState)
            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                reverseLayout = reverseLayout,
                modifier =
                    Modifier
                        .size(150.dp, 200.dp)
                        .testTag("list")
                        .listDragSelect(
                            items = items,
                            state = state,
                            listState = listState,
                            enableAutoScroll = enableAutoScroll,
                            enableHaptics = false,
                        ),
            ) {
                items(items) { item ->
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

    private fun ComposeUiTest.setRow(
        items: List<Int> = (0 until 12).toList(),
        enableAutoScroll: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        contentPadding: PaddingValues = PaddingValues(0.dp),
        reverseLayout: Boolean = false,
        onState: (DragSelectState<Int>, LazyListState) -> Unit,
    ) {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                val state = rememberDragSelectState<Int>()
                val listState = rememberLazyListState()
                onState(state, listState)
                LazyRow(
                    state = listState,
                    contentPadding = contentPadding,
                    reverseLayout = reverseLayout,
                    modifier =
                        Modifier
                            .size(200.dp, 150.dp)
                            .testTag("list")
                            .listDragSelect(
                                items = items,
                                state = state,
                                listState = listState,
                                enableAutoScroll = enableAutoScroll,
                                enableHaptics = false,
                            ),
                ) {
                    items(items) { item ->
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
            setColumn { s, _ -> state = s }

            onNodeWithTag("list").longPress(this, center(2))
            onNodeWithTag("list").performTouchInput { up() }

            state.selected shouldBe listOf(2)
            state.inSelectionMode shouldBe true
            state.dragState.isDragging shouldBe false
        }

    @Test
    fun dragAfterLongPressSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { s, _ -> state = s }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            list.performTouchInput { moveTo(center(1)) }
            list.performTouchInput { moveTo(center(3)) }
            waitForIdle()

            state.selected.toSet() shouldBe (0..3).toSet()
            state.dragState shouldBe DragState(initial = 0, current = 3)

            list.performTouchInput { up() }
            state.selected.toSet() shouldBe (0..3).toSet()
            state.dragState.isDragging shouldBe false
        }

    @Test
    fun draggingBackDeselectsTail() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { s, _ -> state = s }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            list.performTouchInput { moveTo(center(3)) }
            list.performTouchInput { moveTo(center(1)) }
            waitForIdle()

            state.selected.toSet() shouldBe (0..1).toSet()
            list.performTouchInput { up() }
        }

    @Test
    fun draggingBackwardsSelectsRangeBeforeStart() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { s, _ -> state = s }

            val list = onNodeWithTag("list")
            list.longPress(this, center(3))
            list.performTouchInput { moveTo(center(1)) }
            waitForIdle()

            state.selected.toSet() shouldBe (1..3).toSet()
            list.performTouchInput { up() }
        }

    @Test
    fun dragPastLastItemSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn(items = (0 until 2).toList()) { s, _ -> state = s }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            // Empty space below the last row.
            list.performTouchInput { moveTo(Offset(center(1).x, center(1).y + 60f)) }
            waitForIdle()

            state.selected.toSet() shouldBe setOf(0, 1)
            list.performTouchInput { up() }
        }

    @Test
    fun lazyRowDragSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            val items = (0 until 12).toList()
            setContent {
                state = rememberDragSelectState()
                val listState = rememberLazyListState()
                LazyRow(
                    state = listState,
                    modifier =
                        Modifier
                            .size(200.dp, 150.dp)
                            .testTag("list")
                            .listDragSelect(items, state, listState, enableAutoScroll = false, enableHaptics = false),
                ) {
                    items(items) { item ->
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

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            list.performTouchInput { moveTo(center(2)) }
            waitForIdle()

            state.selected.toSet() shouldBe (0..2).toSet()
            list.performTouchInput { up() }
        }

    @Test
    fun lazyRowInRtlDragSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            val items = (0 until 12).toList()
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    state = rememberDragSelectState()
                    val listState = rememberLazyListState()
                    LazyRow(
                        state = listState,
                        modifier =
                            Modifier
                                .size(200.dp, 150.dp)
                                .testTag("list")
                                .listDragSelect(
                                    items = items,
                                    state = state,
                                    listState = listState,
                                    enableAutoScroll = false,
                                    enableHaptics = false,
                                ),
                    ) {
                        items(items) { item ->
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
            waitForIdle()

            state.selected.toSet() shouldBe (1..3).toSet()
            list.performTouchInput { up() }
        }

    @Test
    fun contentPaddingHitTestsCorrectRow() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn(contentPadding = PaddingValues(top = 25.dp)) { s, _ -> state = s }

            val list = onNodeWithTag("list")
            // Near the bottom edge of item 1, which would be item 2 without the padding.
            list.longPress(this, Offset(center(1).x, center(1).y + 20f))
            list.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun reverseLayoutSelectsCorrectRows() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn(reverseLayout = true) { s, _ -> state = s }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            list.performTouchInput { moveTo(center(2)) }
            waitForIdle()

            state.selected.toSet() shouldBe (0..2).toSet()
            list.performTouchInput { up() }
        }

    @Test
    fun autoScrollScrollsListWhenDraggingNearEdge() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            lateinit var listState: LazyListState
            setColumn(items = (0 until 50).toList(), enableAutoScroll = true) { s, l ->
                state = s
                listState = l
            }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            list.performTouchInput { moveTo(Offset(center(0).x, bottom - 2f)) }
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            listState.firstVisibleItemIndex shouldBeGreaterThan 0
            list.performTouchInput { up() }
        }

    @Test
    fun longPressOnSelectedItemDoesNotRestartDrag() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { s, _ -> state = s }
            runOnIdle { state.addSelected(2) }

            val list = onNodeWithTag("list")
            list.longPress(this, center(2))
            waitForIdle()

            state.dragState.isDragging shouldBe false
            state.selected shouldBe listOf(2)
            list.performTouchInput { up() }
        }

    @Test
    fun lazyRowDragPastLastItemSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setRow(items = (0 until 2).toList()) { s, _ -> state = s }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            // Empty space after the last item.
            list.performTouchInput { moveTo(Offset(center(1).x + 60f, center(1).y)) }
            waitForIdle()

            state.selected.toSet() shouldBe setOf(0, 1)
            list.performTouchInput { up() }
        }

    @Test
    fun lazyRowInRtlDragPastLastItemSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setRow(items = (0 until 2).toList(), layoutDirection = LayoutDirection.Rtl) { s, _ -> state = s }

            // Items start on the right in RTL.
            center(0).x shouldBeGreaterThan center(1).x

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            // Empty space after the last item, which is on the left in RTL.
            list.performTouchInput { moveTo(Offset(center(1).x - 60f, center(1).y)) }
            waitForIdle()

            state.selected.toSet() shouldBe setOf(0, 1)
            list.performTouchInput { up() }
        }

    @Test
    fun reverseLayoutDragPastLastItemSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn(items = (0 until 2).toList(), reverseLayout = true) { s, _ -> state = s }

            // The last item is above the first one, so the empty space past it is at the top.
            center(1).y shouldBeLessThan center(0).y

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            list.performTouchInput { moveTo(Offset(center(1).x, center(1).y - 60f)) }
            waitForIdle()

            state.selected.toSet() shouldBe setOf(0, 1)
            list.performTouchInput { up() }
        }

    @Test
    fun reverseLayoutWithContentPaddingHitTestsCorrectRow() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn(
                reverseLayout = true,
                contentPadding = PaddingValues(top = 10.dp, bottom = 25.dp),
            ) { s, _ -> state = s }

            val list = onNodeWithTag("list")
            // Near the top edge of item 1, which would be item 2 if the bottom padding were ignored.
            list.longPress(this, Offset(center(1).x, center(1).y - 20f))
            list.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun reverseLazyRowInRtlWithContentPaddingHitTestsCorrectItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setRow(
                layoutDirection = LayoutDirection.Rtl,
                reverseLayout = true,
                contentPadding = PaddingValues(start = 10.dp, end = 25.dp),
            ) { s, _ -> state = s }

            // Reversed in RTL lays items out from the left again.
            center(0).x shouldBeLessThan center(1).x

            val list = onNodeWithTag("list")
            // Near the right edge of item 1, which would be item 2 if the end padding were ignored.
            list.longPress(this, Offset(center(1).x + 20f, center(1).y))
            list.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun lazyRowInRtlAutoScrollsTowardsLeftEdge() =
        runComposeUiTest {
            lateinit var listState: LazyListState
            setRow(
                items = (0 until 50).toList(),
                enableAutoScroll = true,
                layoutDirection = LayoutDirection.Rtl,
            ) { _, l -> listState = l }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            list.performTouchInput { moveTo(Offset(left + 2f, center(0).y)) }
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            listState.firstVisibleItemIndex shouldBeGreaterThan 0
            list.performTouchInput { up() }
        }

    @Test
    fun lazyRowDoesNotAutoScrollNearCrossAxisEdge() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            lateinit var listState: LazyListState
            setRow(items = (0 until 50).toList(), enableAutoScroll = true) { s, l ->
                state = s
                listState = l
            }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            // Bottom edge, but in the middle of the main axis.
            list.performTouchInput { moveTo(Offset(centerX, bottom - 2f)) }
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            state.autoScrollSpeed.value shouldBe 0f
            listState.firstVisibleItemIndex shouldBe 0
            list.performTouchInput { up() }
        }

    @Test
    fun reverseLayoutAutoScrollsTowardsTopEdge() =
        runComposeUiTest {
            lateinit var listState: LazyListState
            setColumn(items = (0 until 50).toList(), enableAutoScroll = true, reverseLayout = true) { _, l ->
                listState = l
            }

            val list = onNodeWithTag("list")
            list.longPress(this, center(0))
            list.performTouchInput { moveTo(Offset(center(0).x, top + 2f)) }
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            listState.firstVisibleItemIndex shouldBeGreaterThan 0
            list.performTouchInput { up() }
        }

    @Test
    fun shiftClickSelectsRangeInColumn() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { s, _ -> state = s }

            val list = onNodeWithTag("list")
            list.longPress(this, center(1))
            list.performTouchInput { up() }
            waitForIdle()

            list.performMultiModalInput {
                key { keyDown(Key.ShiftLeft) }
                mouse { click(center(3)) }
                key { keyUp(Key.ShiftLeft) }
            }
            waitForIdle()

            state.selected.toSet() shouldBe (1..3).toSet()
        }
}
