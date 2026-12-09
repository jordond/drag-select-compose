package com.dragselectcompose.core

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class DragStateTest {

    @Test
    fun createDefaultsToNone() {
        val state = DragState.create()

        state.initial shouldBe DragState.None
        state.current shouldBe DragState.None
        state.isDragging shouldBe false
    }

    @Test
    fun isDraggingRequiresBothIndices() {
        DragState(initial = 1, current = 2).isDragging shouldBe true
        DragState(initial = 1, current = DragState.None).isDragging shouldBe false
        DragState(initial = DragState.None, current = 2).isDragging shouldBe false
    }

    @Test
    fun copyReplacesOnlyProvidedValues() {
        val state = DragState(initial = 1, current = 2)

        state.copy(current = 5) shouldBe DragState(initial = 1, current = 5)
        state.copy(initial = 0) shouldBe DragState(initial = 0, current = 2)
    }

    @Test
    fun equalityAndHashCodeAreStructural() {
        val a = DragState(1, 2)

        a shouldBe DragState(1, 2)
        a.hashCode() shouldBe DragState(1, 2).hashCode()
        a shouldNotBe DragState(2, 1)
    }

    @Test
    fun toStringContainsValues() {
        val text = DragState(3, 4).toString()

        text.contains("initial=3") shouldBe true
        text.contains("current=4") shouldBe true
    }
}
