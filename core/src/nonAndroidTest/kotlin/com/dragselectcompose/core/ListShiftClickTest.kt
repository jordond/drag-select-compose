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
class ListShiftClickTest {
    private fun ComposeUiTest.shiftClickList(at: Offset) {
        onNodeWithTag("list").performMultiModalInput {
            key { keyDown(Key.ShiftLeft) }
            mouse { click(at) }
            key { keyUp(Key.ShiftLeft) }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.longPressAndReleaseList(index: Int) {
        val list = onNodeWithTag("list")
        list.longPress(this, center(index))
        list.performTouchInput { up() }
        waitForIdle()
    }

    @Test
    fun shiftClickSelectsRangeInColumn() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn { s, _ -> state = s }

            longPressAndReleaseList(1)
            shiftClickList(center(3))

            state.selected.toSet() shouldBe (1..3).toSet()
        }

    @Test
    fun shiftClickSelectsRangeInReversedColumn() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setColumn(reverseLayout = true) { s, _ -> state = s }

            longPressAndReleaseList(0)
            shiftClickList(center(2))

            state.selected.toSet() shouldBe (0..2).toSet()
        }

    @Test
    fun shiftClickSelectsRangeInRow() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setRow { s, _ -> state = s }

            longPressAndReleaseList(1)
            shiftClickList(center(3))

            state.selected.toSet() shouldBe (1..3).toSet()
        }

    @Test
    fun shiftClickSelectsRangeInRtlRow() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setRow(layoutDirection = LayoutDirection.Rtl) { s, _ -> state = s }

            longPressAndReleaseList(0)
            shiftClickList(center(2))

            state.selected.toSet() shouldBe (0..2).toSet()
        }

    @Test
    fun shiftClickSelectsRangeInReversedRtlRow() =
        runComposeUiTest {
            lateinit var state: DragSelectState<Int>
            setRow(layoutDirection = LayoutDirection.Rtl, reverseLayout = true) { s, _ -> state = s }

            longPressAndReleaseList(0)
            shiftClickList(center(2))

            state.selected.toSet() shouldBe (0..2).toSet()
        }
}
