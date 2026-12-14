package com.dragselectcompose.core

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlin.test.Test

class DragSelectStateTest {
    private data class Photo(
        val id: Int,
        val name: String = "photo$id",
    )

    private fun <T> stateOf(
        initial: List<T> = emptyList(),
        persistSelectionMode: Boolean = false,
        compareSelector: (T) -> Any = { it as Any },
    ) = DragSelectState(
        initialSelection = initial,
        gridState = LazyGridState(),
        compareSelector = compareSelector,
        dragState = DragState.create(),
        persistSelectionMode = persistSelectionMode,
    )

    @Test
    fun startsEmptyAndNotInSelectionMode() {
        val state = stateOf<Int>()

        state.selected shouldBe emptyList()
        state.inSelectionMode shouldBe false
    }

    @Test
    fun initialSelectionPutsStateInSelectionMode() {
        val state = stateOf(listOf(1, 2))

        state.selected shouldBe listOf(1, 2)
        state.inSelectionMode shouldBe true
    }

    @Test
    fun addAndRemoveSelected() {
        val state = stateOf<Int>()

        state.addSelected(1)
        state.addSelected(2)
        state.selected shouldBe listOf(1, 2)
        state.isSelected(2) shouldBe true
        state.isSelected(3) shouldBe false

        state.removeSelected(1)
        state.selected shouldBe listOf(2)
        state.inSelectionMode shouldBe true

        state.removeSelected(2)
        state.inSelectionMode shouldBe false
    }

    @Test
    fun isSelectedUsesCompareSelector() {
        val state = stateOf(listOf(Photo(1, "old"))) { it.id }

        state.isSelected(Photo(1, "new")) shouldBe true
        state.isSelected(Photo(2)) shouldBe false
    }

    @Test
    fun enableSelectionModeWithoutSelection() {
        val state = stateOf<Int>()

        state.enableSelectionMode()

        state.inSelectionMode shouldBe true
        state.selected shouldBe emptyList()
    }

    @Test
    fun manualSelectionModeEndsWhenLastItemRemoved() {
        val state = stateOf<Int>()
        state.enableSelectionMode()
        state.addSelected(1)

        state.removeSelected(1)

        state.inSelectionMode shouldBe false
    }

    @Test
    fun manualSelectionModeEndsWhenSelectionUpdatedToEmpty() {
        val state = stateOf<Int>()
        state.enableSelectionMode()

        state.updateSelected(emptyList())

        state.inSelectionMode shouldBe false
    }

    @Test
    fun persistedSelectionModeSurvivesRemovingLastItem() {
        val state = stateOf<Int>(persistSelectionMode = true)
        state.enableSelectionMode()
        state.addSelected(1)

        state.removeSelected(1)

        state.selected shouldBe emptyList()
        state.inSelectionMode shouldBe true
    }

    @Test
    fun persistedSelectionModeSurvivesUpdateToEmpty() {
        val state = stateOf<Int>(persistSelectionMode = true)
        state.enableSelectionMode()

        state.updateSelected(emptyList())

        state.inSelectionMode shouldBe true
    }

    @Test
    fun persistedSelectionModeStartedBySelectingItem() {
        val state = stateOf<Int>(persistSelectionMode = true)
        state.addSelected(1)

        state.removeSelected(1)

        state.inSelectionMode shouldBe true
    }

    @Test
    fun persistedSelectionModeStartedByUpdatingSelection() {
        val state = stateOf<Int>(persistSelectionMode = true)
        state.updateSelected(listOf(1, 2))

        state.updateSelected(emptyList())

        state.inSelectionMode shouldBe true
    }

    @Test
    fun persistedSelectionModeWithInitialSelection() {
        val state = stateOf(listOf(1), persistSelectionMode = true)

        state.removeSelected(1)

        state.inSelectionMode shouldBe true
    }

    @Test
    fun persistedSelectionModeSurvivesReconcileToEmpty() {
        val state = stateOf(listOf(1, 2), persistSelectionMode = true)

        state.reconcile(listOf(3))

        state.selected shouldBe emptyList()
        state.inSelectionMode shouldBe true
    }

    @Test
    fun persistedSelectionModeIsOffUntilEntered() {
        val state = stateOf<Int>(persistSelectionMode = true)

        state.inSelectionMode shouldBe false
    }

    @Test
    fun disableSelectionModeExitsPersistedMode() {
        val state = stateOf(listOf(1), persistSelectionMode = true)
        state.removeSelected(1)

        state.disableSelectionMode()

        state.inSelectionMode shouldBe false
    }

    @Test
    fun toggleSelectionModeExitsPersistedMode() {
        val state = stateOf<Int>(persistSelectionMode = true)
        state.enableSelectionMode()
        state.addSelected(1)
        state.removeSelected(1)

        state.toggleSelectionMode()

        state.inSelectionMode shouldBe false
    }

    @Test
    fun enableSelectionModeWithPersistSurvivesRemovingLastItem() {
        val state = stateOf<Int>()
        state.enableSelectionMode(persist = true)
        state.addSelected(1)

        state.removeSelected(1)

        state.inSelectionMode shouldBe true
    }

    @Test
    fun enableSelectionModeWithPersistSurvivesUpdateToEmpty() {
        val state = stateOf(listOf(1))
        state.enableSelectionMode(persist = true)

        state.updateSelected(emptyList())

        state.inSelectionMode shouldBe true
    }

    @Test
    fun enableSelectionModeWithoutPersistEndsWhenLastItemRemoved() {
        val state = stateOf<Int>()
        state.enableSelectionMode(persist = false)
        state.addSelected(1)

        state.removeSelected(1)

        state.inSelectionMode shouldBe false
    }

    @Test
    fun disableSelectionModeResetsPersistFromEnable() {
        val state = stateOf<Int>()
        state.enableSelectionMode(persist = true)
        state.disableSelectionMode()

        state.addSelected(1)
        state.removeSelected(1)

        state.inSelectionMode shouldBe false
    }

    @Test
    fun persistSelectionModeCanBeEnabledLater() {
        val state = stateOf(listOf(1))

        state.persistSelectionMode = true
        state.removeSelected(1)

        state.inSelectionMode shouldBe true
    }

    @Test
    fun persistSelectionModeCanBeDisabledLater() {
        val state = stateOf(listOf(1), persistSelectionMode = true)

        state.persistSelectionMode = false
        state.removeSelected(1)

        state.inSelectionMode shouldBe false
    }

    @Test
    fun disableSelectionModeClearsSelection() {
        val state = stateOf(listOf(1, 2))

        state.disableSelectionMode()

        state.selected shouldBe emptyList()
        state.inSelectionMode shouldBe false
    }

    @Test
    fun toggleSelectionMode() {
        val state = stateOf<Int>()

        state.toggleSelectionMode()
        state.inSelectionMode shouldBe true

        state.toggleSelectionMode()
        state.inSelectionMode shouldBe false

        state.addSelected(1)
        state.toggleSelectionMode()
        state.selected shouldBe emptyList()
        state.inSelectionMode shouldBe false
    }

    @Test
    fun updateSelectedReplacesSelection() {
        val state = stateOf(listOf(1))

        state.updateSelected(listOf(4, 5))

        state.selected shouldBe listOf(4, 5)
    }

    @Test
    fun reconcileKeepsMatchingItemsAsNewInstances() {
        val state = stateOf(listOf(Photo(1, "old"), Photo(2, "old"), Photo(3, "old"))) { it.id }

        state.reconcile(listOf(Photo(3, "new"), Photo(1, "new"), Photo(9, "new")))

        state.selected shouldBe listOf(Photo(1, "new"), Photo(3, "new"))
    }

    @Test
    fun reconcileDropsEverythingWhenNoneAvailable() {
        val state = stateOf(listOf(1, 2))

        state.reconcile(emptyList())

        state.selected shouldBe emptyList()
        state.inSelectionMode shouldBe false
    }

    @Test
    fun reconcileWithEmptySelectionIsNoOp() {
        val state = stateOf<Int>()
        state.enableSelectionMode()

        state.reconcile(listOf(1, 2))

        state.selected shouldBe emptyList()
        state.inSelectionMode shouldBe true
    }

    @Test
    fun startDragSelectsItemAndTracksIndex() {
        val state = stateOf<Int>()

        state.startDrag(item = 7, index = 7)

        state.selected shouldBe listOf(7)
        state.dragState shouldBe DragState(7, 7)
    }

    @Test
    fun whenDraggingOnlyRunsWhileDragging() {
        val state = stateOf<Int>()
        var calls = 0

        state.whenDragging { calls++ }
        calls shouldBe 0

        state.startDrag(2, 2)
        state.whenDragging { calls++ }
        calls shouldBe 1

        state.stopDrag()
        state.whenDragging { calls++ }
        calls shouldBe 1
    }

    @Test
    fun updateDragMovesCurrentOnly() {
        val state = stateOf<Int>()
        state.startDrag(2, 2)

        state.updateDrag(5)

        state.dragState shouldBe DragState(2, 5)
    }

    @Test
    fun stopDragResetsInitialAndAutoScroll() {
        val state = stateOf<Int>()
        state.startDrag(2, 2)
        state.autoScrollSpeed.value = 12f

        state.stopDrag()

        state.dragState.isDragging shouldBe false
        state.dragState.initial shouldBe DragState.NONE
        state.autoScrollSpeed.value shouldBe 0f
    }

    @Test
    fun secondaryConstructorStartsDragAtInitialIndex() {
        val state = DragSelectState(LazyGridState(), initialIndex = 3, initialSelection = listOf(3))

        state.dragState.initial shouldBe 3
        state.selected shouldBe listOf(3)
    }

    @Test
    fun equalityIsStructural() {
        val grid = LazyGridState()
        val selector: (Int) -> Any = { it }
        val drag = DragState.create()
        val a = DragSelectState(listOf(1), grid, selector, drag)
        val b = DragSelectState(listOf(1), grid, selector, drag)

        (a == b) shouldBe true
        a.hashCode() shouldBe b.hashCode()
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
    fun removeSelectedKeepsAnchor() {
        val state = stateOf<Int>()
        state.addSelected(1)
        state.addSelected(3)

        state.removeSelected(3)

        state.anchorKey shouldBe 3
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

    private val photoSaver =
        Saver<Photo, List<Any>>(
            save = { listOf(it.id, it.name) },
            restore = { Photo(it[0] as Int, it[1] as String) },
        )

    private fun <T> DragSelectState<T>.saveAndRestore(itemSaver: Saver<T, out Any>): DragSelectState<T> {
        val saver = dragSelectStateSaver(itemSaver, gridState, compareSelector, dragState)
        val saved = with(saver) { SaverScope { true }.save(this@saveAndRestore) }!!
        return saver.restore(saved)!!
    }

    @Test
    fun saverRoundTripsSelectionAndSelectionMode() {
        val state = stateOf<Photo> { it.id }
        state.addSelected(Photo(1))
        state.addSelected(Photo(2))

        val restored = state.saveAndRestore(photoSaver)

        restored.selected shouldBe listOf(Photo(1), Photo(2))
        restored.inSelectionMode shouldBe true
        restored.isSelected(Photo(1, "other")) shouldBe true
    }

    @Test
    fun saverRestoresManualSelectionModeWithNoItems() {
        val state = stateOf<Photo> { it.id }
        state.enableSelectionMode()

        val restored = state.saveAndRestore(photoSaver)

        restored.selected shouldBe emptyList()
        restored.inSelectionMode shouldBe true
    }

    @Test
    fun saverRestoresNotInSelectionModeWhenEmpty() {
        val restored = stateOf<Photo>().saveAndRestore(photoSaver)

        restored.selected shouldBe emptyList()
        restored.inSelectionMode shouldBe false
    }

    @Test
    fun saverDropsItemsThatFailToRestore() {
        val saver = Saver<Int, Int>(save = { it }, restore = { if (it == 2) null else it })
        val state = stateOf(listOf(1, 2, 3))

        state.saveAndRestore(saver).selected shouldBe listOf(1, 3)
    }

    @Test
    fun saverDropsItemsThatFailToSave() {
        val saver = Saver<Int, Int>(save = { if (it == 2) null else it }, restore = { it })
        val state = stateOf(listOf(1, 2, 3))

        state.saveAndRestore(saver).selected shouldBe listOf(1, 3)
    }

    @Test
    fun idOnlySaverRestoresPlaceholdersThatReconcileToRealItems() {
        val items = listOf(Photo(1), Photo(2), Photo(3))
        val idSaver = Saver<Photo, Int>(save = { it.id }, restore = { Photo(it, name = "") })
        val state = stateOf<Photo> { it.id }
        state.addSelected(items[0])
        state.addSelected(items[2])

        val restored = state.saveAndRestore(idSaver)
        restored.selected shouldBe listOf(Photo(1, ""), Photo(3, ""))

        restored.reconcile(items)

        restored.selected shouldBe listOf(Photo(1), Photo(3))
        restored.selected[0] shouldBeSameInstanceAs items[0]
        restored.selected[1] shouldBeSameInstanceAs items[2]
    }
}
