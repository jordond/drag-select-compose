package com.dragselectcompose.extensions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMultiModalInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.dragselectcompose.core.DragSelectState
import com.dragselectcompose.core.gridDragSelect
import com.dragselectcompose.core.rememberDragSelectState
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ToggleableItemTest {
    private val items = (0 until 6).toList()

    private fun ComposeUiTest.setGrid(
        withGridDragSelect: Boolean = false,
        persistSelectionMode: Boolean = false,
        onState: (DragSelectState<Int>) -> Unit,
    ) {
        setContent {
            val state = rememberDragSelectState<Int>(persistSelectionMode = persistSelectionMode)
            onState(state)
            val dragSelect =
                if (withGridDragSelect) {
                    Modifier.gridDragSelect(items = items, state = state, enableHaptics = false)
                } else {
                    Modifier
                }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = state.gridState,
                modifier = Modifier.size(150.dp, 100.dp).testTag("grid").then(dragSelect),
            ) {
                items(items) { item ->
                    Box(
                        Modifier
                            .size(50.dp)
                            .background(Color.Gray)
                            .testTag("item-$item")
                            .dragSelectToggleableItem(state, item),
                    )
                }
            }
        }
    }

    private fun ComposeUiTest.shiftClick(item: Int) {
        val at = onNodeWithTag("item-$item").fetchSemanticsNode().boundsInRoot.center
        onNodeWithTag("grid").performMultiModalInput {
            key { keyDown(Key.ShiftLeft) }
            mouse { click(at) }
            key { keyUp(Key.ShiftLeft) }
        }
        waitForIdle()
    }

    @Test
    fun tapOutsideSelectionModeDoesNothing() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            onNodeWithTag("item-1").performClick()
            waitForIdle()

            state.selected shouldBe emptyList()
        }

    @Test
    fun tapInSelectionModeTogglesItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }
            runOnIdle { state.addSelected(0) }

            onNodeWithTag("item-2").performClick()
            waitForIdle()
            state.selected shouldBe listOf(0, 2)

            onNodeWithTag("item-2").performClick()
            waitForIdle()
            state.selected shouldBe listOf(0)
        }

    @Test
    fun tappingLastSelectedItemLeavesSelectionMode() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }
            runOnIdle { state.addSelected(3) }

            onNodeWithTag("item-3").performClick()
            waitForIdle()

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe false
        }

    @Test
    fun tappingLastSelectedItemKeepsPersistedSelectionMode() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(persistSelectionMode = true) { state = it }
            runOnIdle { state.enableSelectionMode() }

            onNodeWithTag("item-3").performClick()
            waitForIdle()
            state.selected shouldBe listOf(3)

            onNodeWithTag("item-3").performClick()
            waitForIdle()
            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe true

            onNodeWithTag("item-1").performClick()
            waitForIdle()
            state.selected shouldBe listOf(1)
        }

    @Test
    fun tappingLastSelectedItemLeavesButtonEnteredSelectionModeByDefault() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }
            runOnIdle { state.enableSelectionMode() }

            onNodeWithTag("item-3").performClick()
            waitForIdle()
            onNodeWithTag("item-3").performClick()
            waitForIdle()

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe false
        }

    @Test
    fun tappingLastSelectedItemKeepsSelectionModeEnteredWithPersist() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }
            runOnIdle { state.enableSelectionMode(persist = true) }

            onNodeWithTag("item-3").performClick()
            waitForIdle()
            onNodeWithTag("item-3").performClick()
            waitForIdle()

            state.selected shouldBe emptyList()
            state.inSelectionMode shouldBe true
        }

    @Test
    fun longClickSemanticsActionSelectsItemOutsideSelectionMode() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }

            val node = onNodeWithTag("item-4")
            val action = node.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnLongClick)
            action?.label shouldBe "Select"

            node.performSemanticsAction(SemanticsActions.OnLongClick)
            waitForIdle()

            state.selected shouldBe listOf(4)
        }

    @Test
    fun longClickSemanticsActionIsAbsentInSelectionMode() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid { state = it }
            runOnIdle { state.addSelected(0) }

            val config = onNodeWithTag("item-4").fetchSemanticsNode().config

            config.getOrNull(SemanticsActions.OnLongClick) shouldBe null
        }

    @Test
    fun shiftClickSelectsRangeWithoutTogglingItem() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(withGridDragSelect = true) { state = it }
            runOnIdle { state.addSelected(0) }

            shiftClick(3)

            state.selected shouldBe listOf(0, 1, 2, 3)
        }

    @Test
    fun shiftClickOnSelectedItemKeepsItSelected() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(withGridDragSelect = true) { state = it }
            runOnIdle { state.addSelected(0) }

            shiftClick(3)
            shiftClick(2)

            state.selected shouldBe listOf(0, 1, 2, 3)
        }

    @Test
    fun plainClickStillTogglesWithGridDragSelect() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setGrid(withGridDragSelect = true) { state = it }
            runOnIdle { state.addSelected(0) }

            onNodeWithTag("item-4").performClick()
            waitForIdle()

            state.selected shouldBe listOf(0, 4)
        }
}
