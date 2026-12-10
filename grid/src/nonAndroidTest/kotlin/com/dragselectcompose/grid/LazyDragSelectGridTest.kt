package com.dragselectcompose.grid

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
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

    private fun ComposeUiTest.bounds(index: Int): Rect = onNodeWithTag("item-$index").fetchSemanticsNode().boundsInRoot

    private fun ComposeUiTest.longPressAndRelease(at: Offset) {
        val grid = onNodeWithTag("grid")
        grid.performTouchInput { down(at) }
        mainClock.advanceTimeBy(1_000)
        grid.performTouchInput { moveTo(at + Offset(1f, 1f)) }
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
}
