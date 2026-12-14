package com.dragselectcompose.core

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlin.test.Test

class DragSelectStateAnchorTest {
    private data class Photo(
        val id: Int,
        val name: String = "photo$id",
    )

    private fun <T> stateOf(
        initial: List<T> = emptyList(),
        compareSelector: (T) -> Any = { it as Any },
    ) = DragSelectState(
        initialSelection = initial,
        gridState = LazyGridState(),
        compareSelector = compareSelector,
        dragState = DragState.create(),
    )

    private fun <T> DragSelectState<T>.saveAndRestore(itemSaver: Saver<T, out Any>): DragSelectState<T> {
        val saver = dragSelectStateSaver(itemSaver, gridState, compareSelector, dragState)
        val saved = with(saver) { SaverScope { true }.save(this@saveAndRestore) }!!
        return saver.restore(saved)!!
    }

    @Test
    fun selectRangeSelectsFromAnchorForward() {
        val state = stateOf<Int>()
        state.addSelected(2)

        state.selectRange((0..9).toList(), 6)

        state.selected shouldBe listOf(2, 3, 4, 5, 6)
    }

    @Test
    fun selectRangeSelectsBackwards() {
        val state = stateOf<Int>()
        state.addSelected(7)

        state.selectRange((0..9).toList(), 3)

        state.selected.toSet() shouldBe (3..7).toSet()
    }

    @Test
    fun selectRangeKeepsExistingSelectionWithoutDuplicates() {
        val state = stateOf<Int>()
        state.addSelected(0)
        state.addSelected(4)

        state.selectRange((0..9).toList(), 6)

        state.selected shouldBe listOf(0, 4, 5, 6)
    }

    @Test
    fun selectRangeMovesAnchor() {
        val state = stateOf<Int>()
        val items = (0..9).toList()
        state.addSelected(2)

        state.selectRange(items, 5)
        state.selectRange(items, 8)

        state.selected shouldBe (2..8).toList()
        state.anchorKey shouldBe 8
    }

    @Test
    fun selectRangeWithoutAnchorSelectsOnlyTarget() {
        val state = stateOf<Int>()
        state.enableSelectionMode()

        state.selectRange((0..9).toList(), 4)

        state.selected shouldBe listOf(4)
        state.anchorKey shouldBe 4
    }

    @Test
    fun selectRangeWithAnchorMissingFromItemsSelectsOnlyTarget() {
        val state = stateOf<Int>()
        state.addSelected(42)

        state.selectRange((0..9).toList(), 4)

        state.selected shouldBe listOf(42, 4)
    }

    @Test
    fun selectRangeOutOfBoundsIsNoOp() {
        val state = stateOf<Int>()
        state.addSelected(2)

        state.selectRange((0..9).toList(), 10)

        state.selected shouldBe listOf(2)
        state.anchorKey shouldBe 2
    }

    @Test
    fun selectRangeUsesCompareSelector() {
        val state = stateOf<Photo> { it.id }
        state.addSelected(Photo(1, "old"))
        val items = (0..4).map { Photo(it, "new") }

        state.selectRange(items, 3)

        state.selected shouldBe listOf(Photo(1, "old"), Photo(2, "new"), Photo(3, "new"))
    }

    @Test
    fun disableSelectionModeClearsAnchor() {
        val state = stateOf<Int>()
        state.addSelected(3)

        state.disableSelectionMode()

        state.anchorKey shouldBe null
    }

    @Test
    fun removeSelectedClearsAnchorWhenItIsTheAnchor() {
        val state = stateOf<Int>()
        state.addSelected(1)
        state.addSelected(3)

        state.removeSelected(3)

        state.anchorKey shouldBe null
    }

    @Test
    fun removeSelectedKeepsAnchorWhenItIsAnotherItem() {
        val state = stateOf<Int>()
        state.addSelected(1)
        state.addSelected(3)

        state.removeSelected(1)

        state.anchorKey shouldBe 3
    }

    @Test
    fun shiftRangeAfterRemovingAnchorStartsFromLastSelected() {
        val state = stateOf<Int>()
        state.addSelected(5)
        state.addSelected(1)
        state.removeSelected(1)

        state.selectRange((0..9).toList(), 7)

        state.selected.toSet() shouldBe (5..7).toSet()
    }

    @Test
    fun startDragSetsAnchor() {
        val state = stateOf<Int>()

        state.startDrag(item = 5, index = 5)

        state.anchorKey shouldBe 5
    }

    @Test
    fun removingLastSelectedClearsAnchor() {
        val state = stateOf<Int>()
        state.addSelected(3)

        state.removeSelected(3)

        state.anchorKey shouldBe null
    }

    @Test
    fun updateSelectedToEmptyClearsAnchor() {
        val state = stateOf<Int>()
        state.addSelected(3)

        state.updateSelected(emptyList())

        state.anchorKey shouldBe null
    }

    @Test
    fun selectRangeAfterSelectionEmptiedIgnoresOldAnchor() {
        val state = stateOf<Int>()
        state.addSelected(2)
        state.removeSelected(2)
        state.enableSelectionMode()

        state.selectRange((0..9).toList(), 6)

        state.selected shouldBe listOf(6)
    }

    @Test
    fun selectRangeWithoutAnchorUsesLastSelectedItem() {
        val state = stateOf(listOf(1, 3))

        state.selectRange((0..9).toList(), 6)

        state.selected shouldBe listOf(1, 3, 4, 5, 6)
    }

    @Test
    fun selectRangeOnEmptyItemsIsNoOp() {
        val state = stateOf<Int>()
        state.enableSelectionMode()

        state.selectRange(emptyList(), 0)

        state.selected shouldBe emptyList()
        state.anchorKey shouldBe null
    }

    @Test
    fun updateSelectedWithoutAnchorClearsIt() {
        val state = stateOf<Int>()
        state.addSelected(2)

        state.updateSelected(listOf(5, 7))

        state.anchorKey shouldBe null
    }

    @Test
    fun updateSelectedKeepsAnchorStillSelected() {
        val state = stateOf<Int>()
        state.addSelected(2)

        state.updateSelected(listOf(2, 7))

        state.anchorKey shouldBe 2
    }

    @Test
    fun selectRangeAfterUpdateSelectedUsesLastSelectedItem() {
        val state = stateOf<Int>()
        state.addSelected(0)
        state.updateSelected(listOf(5, 7))

        state.selectRange((0..9).toList(), 9)

        state.selected shouldBe listOf(5, 7, 8, 9)
    }

    @Test
    fun saverRestoresAnchor() {
        val state = stateOf<Int>()
        state.addSelected(7)
        state.selectRange((0..9).toList(), 2)

        val restored = state.saveAndRestore(Saver<Int, Int>(save = { it }, restore = { it }))

        restored.anchorKey shouldBe 2
    }

    @Test
    fun saverRestoresAnchorWhenEarlierItemFailsToSave() {
        val saver = Saver<Int, Int>(save = { if (it == 1) null else it }, restore = { it })
        val state = stateOf<Int>()
        state.addSelected(1)
        state.addSelected(2)
        state.addSelected(3)

        val restored = state.saveAndRestore(saver)

        restored.selected shouldBe listOf(2, 3)
        restored.anchorKey shouldBe 3
    }

    @Test
    fun saverDropsAnchorThatFailsToRestore() {
        val saver = Saver<Int, Int>(save = { it }, restore = { if (it == 3) null else it })
        val state = stateOf<Int>()
        state.addSelected(1)
        state.addSelected(3)

        val restored = state.saveAndRestore(saver)

        restored.selected shouldBe listOf(1)
        restored.anchorKey shouldBe null
    }
}
