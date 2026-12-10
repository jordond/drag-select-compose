package com.dragselectcompose.grid

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class DragSelectIndexMapTest {
    @Test
    fun withoutSegmentsReturnsLazyIndex() {
        val map = DragSelectIndexMap()

        map.itemIndexOf(0) shouldBe 0
        map.itemIndexOf(5) shouldBe 5
    }

    @Test
    fun headerBeforeItemsShiftsIndex() {
        val map = DragSelectIndexMap()
        map.update(listOf(DragSelectSegment(lazyStart = 1, count = 4)))

        map.itemIndexOf(0) shouldBe null
        map.itemIndexOf(1) shouldBe 0
        map.itemIndexOf(4) shouldBe 3
        map.itemIndexOf(5) shouldBe null
    }

    @Test
    fun firstMatchingSegmentWins() {
        val map = DragSelectIndexMap()
        map.update(
            listOf(
                DragSelectSegment(lazyStart = 1, count = 3),
                DragSelectSegment(lazyStart = 5, count = 3),
            ),
        )

        map.itemIndexOf(2) shouldBe 1
        map.itemIndexOf(4) shouldBe null
        map.itemIndexOf(6) shouldBe 1
    }
}
