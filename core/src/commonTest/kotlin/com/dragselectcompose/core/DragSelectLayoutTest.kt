package com.dragselectcompose.core

import androidx.compose.ui.geometry.Offset
import com.dragselectcompose.core.internal.DragSelectItemBounds
import com.dragselectcompose.core.internal.DragSelectLayout
import com.dragselectcompose.core.internal.itemIndexAt
import com.dragselectcompose.core.internal.itemIndexOrLastAt
import com.dragselectcompose.core.internal.scrollSpeed
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class DragSelectLayoutTest {
    private class FakeLayout(
        override val isVertical: Boolean = true,
        override val isMainAxisReversed: Boolean = false,
        override val beforeContentPadding: Int = 0,
        override val beforeContentPaddingCross: Int = 0,
        override val viewportMainSize: Int = 200,
        override val totalItemsCount: Int = 10,
        override val visibleItems: List<DragSelectItemBounds> = rows(count = 4),
    ) : DragSelectLayout {
        override suspend fun scrollBy(pixels: Float) = Unit
    }

    private companion object {
        /** Rows of 50px on the main axis that span the whole cross axis. */
        fun rows(
            count: Int,
            firstIndex: Int = 0,
        ): List<DragSelectItemBounds> =
            List(count) { i -> DragSelectItemBounds(index = firstIndex + i, mainStart = i * 50, mainSize = 50) }

        /** A grid of 50px cells, three per line. */
        fun cells(count: Int): List<DragSelectItemBounds> =
            List(count) { i ->
                DragSelectItemBounds(
                    index = i,
                    mainStart = (i / 3) * 50,
                    mainSize = 50,
                    crossStart = (i % 3) * 50,
                    crossSize = 50,
                )
            }
    }

    @Test
    fun verticalHitTestUsesY() {
        val layout = FakeLayout()

        layout.itemIndexAt(Offset(x = 500f, y = 10f)) shouldBe 0
        layout.itemIndexAt(Offset(x = 0f, y = 75f)) shouldBe 1
        layout.itemIndexAt(Offset(x = 0f, y = 199f)) shouldBe 3
    }

    @Test
    fun crossAxisPaddingIsRemovedBeforeHitTesting() {
        val layout = FakeLayout(beforeContentPaddingCross = 20, visibleItems = cells(count = 6))

        layout.itemIndexAt(Offset(x = 30f, y = 10f)) shouldBe 0
        layout.itemIndexAt(Offset(x = 75f, y = 10f)) shouldBe 1
        layout.itemIndexAt(Offset(x = 10f, y = 10f)) shouldBe null
    }

    @Test
    fun horizontalHitTestUsesX() {
        val layout = FakeLayout(isVertical = false)

        layout.itemIndexAt(Offset(x = 75f, y = 10f)) shouldBe 1
        layout.itemIndexAt(Offset(x = 160f, y = 10f)) shouldBe 3
    }

    @Test
    fun gridHitTestUsesCrossAxis() {
        val vertical = FakeLayout(visibleItems = cells(9))
        vertical.itemIndexAt(Offset(x = 120f, y = 60f)) shouldBe 5
        vertical.itemIndexAt(Offset(x = 160f, y = 60f)) shouldBe null

        val horizontal = FakeLayout(isVertical = false, visibleItems = cells(9))
        horizontal.itemIndexAt(Offset(x = 60f, y = 120f)) shouldBe 5
    }

    @Test
    fun beforeContentPaddingIsRemoved() {
        val layout = FakeLayout(beforeContentPadding = 25)

        layout.itemIndexAt(Offset(x = 0f, y = 10f)) shouldBe null
        layout.itemIndexAt(Offset(x = 0f, y = 30f)) shouldBe 0
        layout.itemIndexAt(Offset(x = 0f, y = 80f)) shouldBe 1
    }

    @Test
    fun reversedMainAxisIsMirrored() {
        val layout = FakeLayout(isMainAxisReversed = true)

        layout.itemIndexAt(Offset(x = 0f, y = 190f)) shouldBe 0
        layout.itemIndexAt(Offset(x = 0f, y = 140f)) shouldBe 1
        layout.itemIndexAt(Offset(x = 0f, y = 10f)) shouldBe 3
    }

    @Test
    fun reversedMainAxisWithPaddingIsMirroredFirst() {
        val layout = FakeLayout(isMainAxisReversed = true, beforeContentPadding = 20)

        layout.itemIndexAt(Offset(x = 0f, y = 190f)) shouldBe null
        layout.itemIndexAt(Offset(x = 0f, y = 170f)) shouldBe 0
        layout.itemIndexAt(Offset(x = 0f, y = 120f)) shouldBe 1
    }

    @Test
    fun pastLastItemReturnsLastIndexWhenVisible() {
        val layout = FakeLayout(totalItemsCount = 3, visibleItems = rows(count = 3))

        layout.itemIndexAt(Offset(x = 0f, y = 180f)) shouldBe null
        layout.itemIndexOrLastAt(Offset(x = 0f, y = 180f)) shouldBe 2
    }

    @Test
    fun pastLastItemReturnsNullWhenLastIsNotVisible() {
        val layout = FakeLayout(totalItemsCount = 10, visibleItems = rows(count = 3))

        layout.itemIndexOrLastAt(Offset(x = 0f, y = 180f)) shouldBe null
    }

    @Test
    fun pastLastItemInGridUsesMainAxisOnly() {
        val layout = FakeLayout(totalItemsCount = 8, visibleItems = cells(8))

        // Empty cell to the right of the last item, on the same line.
        layout.itemIndexOrLastAt(Offset(x = 120f, y = 120f)) shouldBe 7
        // Gap above the last line is not past the last item.
        layout.itemIndexOrLastAt(Offset(x = 160f, y = 10f)) shouldBe null
    }

    @Test
    fun scrollSpeedNearStartIsNegative() {
        FakeLayout().scrollSpeed(Offset(x = 0f, y = 10f), threshold = 40f) shouldBe -30f
    }

    @Test
    fun scrollSpeedNearEndIsPositive() {
        FakeLayout().scrollSpeed(Offset(x = 0f, y = 190f), threshold = 40f) shouldBe 30f
    }

    @Test
    fun scrollSpeedInMiddleIsZero() {
        FakeLayout().scrollSpeed(Offset(x = 0f, y = 100f), threshold = 40f) shouldBe 0f
    }

    @Test
    fun scrollSpeedHorizontalUsesX() {
        val layout = FakeLayout(isVertical = false)

        layout.scrollSpeed(Offset(x = 190f, y = 0f), threshold = 40f) shouldBe 30f
        layout.scrollSpeed(Offset(x = 100f, y = 190f), threshold = 40f) shouldBe 0f
    }

    @Test
    fun scrollSpeedReversedFlipsSign() {
        val layout = FakeLayout(isMainAxisReversed = true)

        layout.scrollSpeed(Offset(x = 0f, y = 10f), threshold = 40f) shouldBe 30f
        layout.scrollSpeed(Offset(x = 0f, y = 190f), threshold = 40f) shouldBe -30f
    }
}
