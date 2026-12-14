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
class GridDragSelectTest {
    private val items = (0 until 12).toList()

    private fun ComposeUiTest.setGrid(
        enableAutoScroll: Boolean = false,
        items: List<Int> = this@GridDragSelectTest.items,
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

    private fun ComposeUiTest.setHorizontalGrid(
        contentPadding: PaddingValues,
        height: Dp = 150.dp,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        onState: (DragSelectState<Int>) -> Unit,
    ) {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                val state = rememberDragSelectState<Int>()
                onState(state)
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(3),
                    state = state.gridState,
                    contentPadding = contentPadding,
                    modifier =
                        Modifier
                            .size(256.dp, height)
                            .testTag("grid")
                            .gridDragSelect(
                                items = items,
                                state = state,
                                enableAutoScroll = false,
                                enableHaptics = false,
                                contentPadding = contentPadding,
                            ),
                ) {
                    items(items) { item ->
                        Box(Modifier.size(50.dp).background(Color.Gray).testTag("item-$item"))
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.setLayoutGrid(
        horizontal: Boolean,
        items: List<Int> = this@GridDragSelectTest.items,
        enableAutoScroll: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        reverseLayout: Boolean = false,
        contentPadding: PaddingValues = PaddingValues(0.dp),
        onState: (DragSelectState<Int>) -> Unit,
    ) {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                val state = rememberDragSelectState<Int>()
                onState(state)
                val modifier =
                    Modifier
                        .size(if (horizontal) 200.dp else 150.dp, if (horizontal) 150.dp else 200.dp)
                        .testTag("grid")
                        .gridDragSelect(
                            items = items,
                            state = state,
                            enableAutoScroll = enableAutoScroll,
                            enableHaptics = false,
                            contentPadding = contentPadding,
                        )
                if (horizontal) {
                    LazyHorizontalGrid(
                        rows = GridCells.Fixed(3),
                        state = state.gridState,
                        reverseLayout = reverseLayout,
                        contentPadding = contentPadding,
                        modifier = modifier,
                    ) {
                        items(items) { item ->
                            Box(Modifier.size(50.dp).background(Color.Gray).testTag("item-$item"))
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = state.gridState,
                        reverseLayout = reverseLayout,
                        contentPadding = contentPadding,
                        modifier = modifier,
                    ) {
                        items(items) { item ->
                            Box(Modifier.size(50.dp).background(Color.Gray).testTag("item-$item"))
                        }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.bounds(index: Int): Rect = onNodeWithTag("item-$index").fetchSemanticsNode().boundsInRoot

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
    fun longPressThenDeselectKeepsPersistedSelectionMode() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(persistSelectionMode = { true }) { state = it }

            onNodeWithTag("grid").longPress(this, center(4))
            onNodeWithTag("grid").performTouchInput { up() }
            runOnIdle { state.removeSelected(4) }

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe true
        }

    @Test
    fun longPressThenDeselectExitsSelectionModeByDefault() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            onNodeWithTag("grid").longPress(this, center(4))
            onNodeWithTag("grid").performTouchInput { up() }
            runOnIdle { state.removeSelected(4) }

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe false
        }

    @Test
    fun persistSelectionModeFollowsParameterChanges() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            var persist by mutableStateOf(false)
            setGrid(persistSelectionMode = { persist }) { state = it }
            runOnIdle { state.persistSelectionMode shouldBe false }

            persist = true
            runOnIdle { state.persistSelectionMode shouldBe true }

            onNodeWithTag("grid").longPress(this, center(4))
            onNodeWithTag("grid").performTouchInput { up() }
            runOnIdle { state.removeSelected(4) }
            state.inSelectionMode shouldBe true

            persist = false
            runOnIdle { state.persistSelectionMode shouldBe false }
        }

    @Test
    fun directPersistSelectionModeAssignmentSurvivesRecomposition() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            var persist by mutableStateOf(true)
            var tick by mutableStateOf(0)
            setGrid(persistSelectionMode = {
                tick
                persist
            }) { state = it }
            runOnIdle { state.persistSelectionMode shouldBe true }

            runOnIdle { state.persistSelectionMode = false }
            tick++
            runOnIdle { state.persistSelectionMode shouldBe false }

            persist = false
            runOnIdle { state.persistSelectionMode shouldBe false }
            persist = true
            runOnIdle { state.persistSelectionMode shouldBe true }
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
    fun longPressSelectsItemWithTopContentPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(height = 256.dp, contentPadding = PaddingValues(top = 56.dp)) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1) + Offset(0f, 20f))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun dragSelectsRangeWithTopContentPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(height = 256.dp, contentPadding = PaddingValues(top = 56.dp)) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(center(7)) }
            waitForIdle()

            state.selected.toSet() shouldBe (1..7).toSet()
            state.dragState shouldBe DragState(initial = 1, current = 7)
            grid.performTouchInput { up() }
        }

    @Test
    fun longPressSelectsItemInReverseLayoutWithPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(
                height = 256.dp,
                contentPadding = PaddingValues(bottom = 56.dp),
                reverseLayout = true,
            ) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1) - Offset(0f, 20f))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun longPressSelectsItemInHorizontalGridWithStartPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setHorizontalGrid(contentPadding = PaddingValues(start = 56.dp)) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1) + Offset(20f, 0f))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun dragPastLastItemWithContentPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(
                height = 336.dp,
                contentPadding = PaddingValues(top = 56.dp),
                verticalSpacing = 20.dp,
            ) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(center(7)) }
            waitForIdle()
            state.selected.toSet() shouldBe (1..7).toSet()

            // In the spacing gap above the last row, which must not count as past the last item.
            val gapY = onNodeWithTag("item-7").fetchSemanticsNode().boundsInRoot.bottom + 10f
            grid.performTouchInput { moveTo(Offset(center(7).x, gapY)) }
            waitForIdle()
            state.selected.toSet() shouldBe (1..7).toSet()

            // Below the last row, which selects through the last item.
            val belowY = onNodeWithTag("item-10").fetchSemanticsNode().boundsInRoot.bottom + 10f
            grid.performTouchInput { moveTo(Offset(center(10).x, belowY)) }
            waitForIdle()
            state.selected.toSet() shouldBe (1..11).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun longPressSelectsItemWithStartPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(width = 180.dp, contentPadding = PaddingValues(start = 30.dp)) { state = it }

            // Near the right edge of item 1, which would hit item 2 if the start padding were ignored.
            val grid = onNodeWithTag("grid")
            grid.longPress(this, Offset(bounds(1).right - 3f, center(1).y))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun dragSelectsRangeWithStartPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(width = 180.dp, contentPadding = PaddingValues(start = 30.dp)) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(0))
            grid.performTouchInput { moveTo(Offset(bounds(4).right - 3f, center(4).y)) }
            waitForIdle()

            state.selected.toSet() shouldBe (0..4).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun longPressSelectsItemInRtlWithStartPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(
                width = 180.dp,
                contentPadding = PaddingValues(start = 30.dp),
                layoutDirection = LayoutDirection.Rtl,
            ) { state = it }

            // In RTL the start padding is on the right, so the left edge of item 1 must not shift onto item 2.
            val grid = onNodeWithTag("grid")
            grid.longPress(this, Offset(bounds(1).left + 3f, center(1).y))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun longPressSelectsItemInRtlWithEndPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(
                width = 180.dp,
                contentPadding = PaddingValues(end = 30.dp),
                layoutDirection = LayoutDirection.Rtl,
            ) { state = it }

            // In RTL the end padding is on the left, so the right edge of item 1 would hit item 0 if ignored.
            val grid = onNodeWithTag("grid")
            grid.longPress(this, Offset(bounds(1).right - 3f, center(1).y))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun longPressSelectsItemInHorizontalGridWithTopPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setHorizontalGrid(contentPadding = PaddingValues(top = 30.dp), height = 180.dp) { state = it }

            // Near the bottom edge of item 1, which would hit item 2 if the top padding were ignored.
            val grid = onNodeWithTag("grid")
            grid.longPress(this, Offset(center(1).x, bounds(1).bottom - 3f))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(1)
        }

    @Test
    fun longPressSelectsItemInRtlHorizontalGridWithStartPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setHorizontalGrid(
                contentPadding = PaddingValues(start = 56.dp),
                layoutDirection = LayoutDirection.Rtl,
            ) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, Offset(bounds(3).left + 3f, center(3).y))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(3)
        }

    @Test
    fun longPressSelectsItemInScrolledGridWithPadding() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(
                width = 180.dp,
                height = 200.dp,
                contentPadding = PaddingValues(start = 30.dp, top = 56.dp),
            ) { state = it }

            runOnIdle { state.gridState.requestScrollToItem(3) }
            waitForIdle()
            state.gridState.firstVisibleItemIndex shouldBe 3

            // Bottom right corner of item 4, which would hit item 5 or item 8 if either padding were ignored.
            val grid = onNodeWithTag("grid")
            grid.longPress(this, Offset(bounds(4).right - 3f, bounds(4).bottom - 3f))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(4)
        }

    @Test
    fun contentPaddingHitTestsCorrectItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(contentPadding = PaddingValues(top = 25.dp)) { state = it }

            val grid = onNodeWithTag("grid")
            // Near the bottom edge of item 4, which would be item 7 without the padding.
            grid.longPress(this, Offset(center(4).x, center(4).y + 20f))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(4)
        }

    @Test
    fun horizontalGridAutoScrollsOnXAxis() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            val manyItems = (0 until 60).toList()
            setContent {
                state = rememberDragSelectState(lazyGridState = rememberLazyGridState())
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(3),
                    state = state.gridState,
                    modifier =
                        Modifier
                            .size(200.dp, 150.dp)
                            .testTag("grid")
                            .gridDragSelect(items = manyItems, state = state, enableHaptics = false),
                ) {
                    items(manyItems) { item ->
                        Box(Modifier.size(50.dp).background(Color.Gray).testTag("item-$item"))
                    }
                }
            }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(Offset(right - 2f, center(1).y)) }
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            state.gridState.firstVisibleItemIndex shouldBeGreaterThan 0
            grid.performTouchInput { up() }
        }

    @Test
    fun horizontalGridDoesNotAutoScrollNearCrossAxisEdge() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(horizontal = true, items = (0 until 60).toList(), enableAutoScroll = true) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(0))
            // Bottom edge, but in the middle of the main axis.
            grid.performTouchInput { moveTo(Offset(centerX, bottom - 2f)) }
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            state.autoScrollSpeed.value shouldBe 0f
            state.gridState.firstVisibleItemIndex shouldBe 0
            grid.performTouchInput { up() }
        }

    @Test
    fun horizontalGridInRtlAutoScrollsTowardsLeftEdge() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(
                horizontal = true,
                items = (0 until 60).toList(),
                enableAutoScroll = true,
                layoutDirection = LayoutDirection.Rtl,
            ) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(1))
            grid.performTouchInput { moveTo(Offset(left + 2f, center(1).y)) }
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            state.gridState.firstVisibleItemIndex shouldBeGreaterThan 0
            grid.performTouchInput { up() }
        }

    @Test
    fun horizontalGridDragSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(horizontal = true) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(0))
            grid.performTouchInput { moveTo(center(5)) }
            waitForIdle()

            state.selected.toSet() shouldBe (0..5).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun horizontalGridInRtlDragSelectsRange() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(horizontal = true, layoutDirection = LayoutDirection.Rtl) { state = it }

            // Item 0 is on the right in RTL.
            center(0).x shouldBeGreaterThan center(3).x

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(0))
            grid.performTouchInput { moveTo(center(5)) }
            waitForIdle()

            state.selected.toSet() shouldBe (0..5).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun verticalGridInRtlHitTestsCrossAxis() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(horizontal = false, layoutDirection = LayoutDirection.Rtl) { state = it }

            // Item 0 is on the right in RTL, so item 5 is on the left of the second row.
            center(0).x shouldBeGreaterThan center(2).x

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(0))
            grid.performTouchInput { moveTo(center(5)) }
            waitForIdle()

            state.selected.toSet() shouldBe (0..5).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun horizontalGridDragPastLastItemSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(horizontal = true, items = (0 until 8).toList()) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(3))
            // The empty area after the last column.
            grid.performTouchInput { moveTo(Offset(center(7).x + 60f, center(1).y)) }
            waitForIdle()

            state.selected.toSet() shouldBe (3..7).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun horizontalGridInRtlDragPastLastItemSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(
                horizontal = true,
                items = (0 until 8).toList(),
                layoutDirection = LayoutDirection.Rtl,
            ) { state = it }

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(3))
            // The empty area after the last column, which is on the left in RTL.
            grid.performTouchInput { moveTo(Offset(center(7).x - 60f, center(1).y)) }
            waitForIdle()

            state.selected.toSet() shouldBe (3..7).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun reverseLayoutDragPastLastItemSelectsThroughLast() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(horizontal = false, items = (0 until 8).toList(), reverseLayout = true) { state = it }

            // The last row is at the top, so the empty area past it is above.
            center(7).y shouldBeLessThan center(0).y

            val grid = onNodeWithTag("grid")
            grid.longPress(this, center(3))
            grid.performTouchInput { moveTo(Offset(center(1).x, center(7).y - 60f)) }
            waitForIdle()

            state.selected.toSet() shouldBe (3..7).toSet()
            grid.performTouchInput { up() }
        }

    @Test
    fun reverseLayoutWithContentPaddingHitTestsCorrectItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(
                horizontal = false,
                reverseLayout = true,
                contentPadding = PaddingValues(top = 10.dp, bottom = 25.dp),
            ) { state = it }

            val grid = onNodeWithTag("grid")
            // Near the top edge of item 4, which would be item 7 if the bottom padding were ignored.
            grid.longPress(this, Offset(center(4).x, center(4).y - 20f))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(4)
        }

    @Test
    fun horizontalReverseLayoutWithContentPaddingHitTestsCorrectItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setLayoutGrid(
                horizontal = true,
                reverseLayout = true,
                contentPadding = PaddingValues(start = 10.dp, end = 25.dp),
            ) { state = it }

            val grid = onNodeWithTag("grid")
            // Near the left edge of item 4, which would be item 7 if the end padding were ignored.
            grid.longPress(this, Offset(center(4).x - 20f, center(4).y))
            grid.performTouchInput { up() }

            state.selected shouldBe listOf(4)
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
}
