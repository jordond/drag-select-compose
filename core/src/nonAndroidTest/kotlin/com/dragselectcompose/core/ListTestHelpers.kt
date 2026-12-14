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
internal fun ComposeUiTest.setColumn(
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

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.setRow(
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
