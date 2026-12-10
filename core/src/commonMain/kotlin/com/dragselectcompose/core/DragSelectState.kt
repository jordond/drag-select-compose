package com.dragselectcompose.core

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.drewhamilton.poko.Poko

/**
 * Creates a [DragSelectState] that is remembered across compositions.
 *
 * Changes to the provided initial values will **not** result in the state being recreated or
 * changed in any way if it has already been created.
 *
 * The selection is **not** kept across configuration changes or process death. Use the overload
 * that takes an `itemSaver` to keep it.
 *
 * @param[Item] The type of the items in the list.
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid.
 * @param[initialSelection] The initial selection of items.
 * @return A [DragSelectState] that can be used to control the selection.
 */
@Composable
public fun <Item> rememberDragSelectState(
    lazyGridState: LazyGridState = rememberLazyGridState(),
    initialSelection: List<Item> = emptyList(),
): DragSelectState<Item> = rememberDragSelectState({ it as Any }, lazyGridState, initialSelection)

/**
 * Creates a [DragSelectState] that is remembered across compositions.
 *
 * Changes to the provided initial values will **not** result in the state being recreated or
 * changed in any way if it has already been created.
 *
 * The selection is **not** kept across configuration changes or process death. Use the overload
 * that takes an `itemSaver` to keep it.
 *
 * @param[Item] The type of the items in the list.
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid.
 * @param[initialSelection] The initial selection of items.
 * @param[compareSelector] A factory for selecting a property of [Item] to compare.
 * Must return unique values for each distinct item (e.g., an ID property).
 * @return A [DragSelectState] that can be used to control the selection.
 */
@Composable
public fun <Item> rememberDragSelectState(
    compareSelector: (Item) -> Any = { it as Any },
    lazyGridState: LazyGridState = rememberLazyGridState(),
    initialSelection: List<Item> = emptyList(),
): DragSelectState<Item> {
    val dragState = rememberSaveable(saver = DragState.Saver) { DragState.create() }

    return remember(lazyGridState) {
        DragSelectState(
            initialSelection = initialSelection,
            gridState = lazyGridState,
            compareSelector = compareSelector,
            dragState = dragState,
        )
    }
}

/**
 * Creates a [DragSelectState] that is remembered across compositions and saved with
 * [rememberSaveable], so the selection survives configuration changes and process death.
 *
 * The selected items and the manual selection mode are saved. Each selected item is saved with
 * [itemSaver], which must produce values the platform can save. On Android that means values a
 * `Bundle` can hold, such as primitives, Strings, lists of those, or `Parcelable`s. Items whose
 * save or restore returns `null` are dropped from the restored selection.
 *
 * If [itemSaver] only saves an ID, the restored items can be placeholders. Call
 * [DragSelectState.reconcile] with the current items after restoring to swap them for the real
 * instances.
 *
 * Changes to the provided initial values will **not** result in the state being recreated or
 * changed in any way if it has already been created.
 *
 * @param[Item] The type of the items in the list.
 * @param[itemSaver] The [Saver] used to save and restore each selected item.
 * @param[compareSelector] A factory for selecting a property of [Item] to compare.
 * Must return unique values for each distinct item (e.g., an ID property).
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid.
 * @param[initialSelection] The initial selection of items, used when there is nothing to restore.
 * @return A [DragSelectState] that can be used to control the selection.
 */
@Composable
public fun <Item> rememberDragSelectState(
    itemSaver: Saver<Item, out Any>,
    compareSelector: (Item) -> Any = { it as Any },
    lazyGridState: LazyGridState = rememberLazyGridState(),
    initialSelection: List<Item> = emptyList(),
): DragSelectState<Item> {
    val dragState = rememberSaveable(saver = DragState.Saver) { DragState.create() }

    return rememberSaveable(
        lazyGridState,
        saver = dragSelectStateSaver(itemSaver, lazyGridState, compareSelector, dragState),
    ) {
        DragSelectState(
            initialSelection = initialSelection,
            gridState = lazyGridState,
            compareSelector = compareSelector,
            dragState = dragState,
        )
    }
}

/**
 * Creates a [Saver] for [DragSelectState] that saves the manual selection mode followed by each
 * selected item, saved with [itemSaver].
 */
@Suppress("UNCHECKED_CAST")
internal fun <Item> dragSelectStateSaver(
    itemSaver: Saver<Item, out Any>,
    gridState: LazyGridState,
    compareSelector: (Item) -> Any,
    dragState: DragState,
): Saver<DragSelectState<Item>, Any> {
    val saver = itemSaver as Saver<Item, Any>
    return listSaver(
        save = { state ->
            buildList {
                add(state.manualSelectionMode)
                state.selected.forEach { item ->
                    with(saver) { save(item) }?.let { add(it) }
                }
            }
        },
        restore = { saved ->
            DragSelectState<Item>(
                initialSelection = saved.drop(1).mapNotNull { saver.restore(it) },
                gridState = gridState,
                compareSelector = compareSelector,
                dragState = dragState,
            ).apply {
                manualSelectionMode = saved.firstOrNull() as? Boolean ?: false
            }
        },
    )
}

/**
 * A state object that can be hoisted to control and observe selected items.
 *
 * In most cases, this will be created via [rememberDragSelectState].
 *
 * @param[Item] The type of the items in the list.
 * @param[initialSelection] The initial selection of items.
 * @param[gridState] The [LazyGridState] that will be used to control the items in the grid.
 * @param[dragState] The current drag state.
 * @param[compareSelector] A factory for selecting a property of [Item] to compare.
 * Must return unique values for each distinct item (e.g., an ID property).
 */
@Suppress("MemberVisibilityCanBePrivate")
@Poko
@Stable
public class DragSelectState<Item>(
    initialSelection: List<Item>,
    public val gridState: LazyGridState,
    internal val compareSelector: (Item) -> Any,
    internal var dragState: DragState,
) {
    /**
     * A state object that can be hoisted to control and observe selected items.
     *
     * In most cases, this will be created via [rememberDragSelectState].
     *
     * @param[gridState] The [LazyGridState] that will be used to control the items in the grid.
     * @param[initialIndex] The initial index of the item that was long pressed.
     * @param[initialSelection] The initial selection of items.
     */
    public constructor(
        gridState: LazyGridState,
        initialIndex: Int,
        initialSelection: List<Item>,
    ) : this(initialSelection, gridState, { it as Any }, DragState.create(initial = initialIndex))

    /**
     * The state containing the selected items.
     */
    private var selectedState: List<Item> by mutableStateOf(initialSelection)

    /**
     * The currently selected items.
     */
    @Stable
    public val selected: List<Item>
        get() = selectedState

    internal var manualSelectionMode: Boolean by mutableStateOf(false)

    /**
     * Whether or not the grid is in selection mode.
     */
    @Stable
    public val inSelectionMode: Boolean
        get() = manualSelectionMode || selectedState.isNotEmpty()

    internal val autoScrollSpeed = mutableStateOf(0f)

    /**
     * Will only invoke [block] if the initial index is not [DragState.NONE].
     * Meaning we are in selection mode.
     */
    internal fun whenDragging(block: DragSelectState<Item>.(dragState: DragState) -> Unit) {
        if (dragState.isDragging) {
            block(this, dragState)
        }
    }

    internal fun updateDrag(current: Int) {
        dragState = dragState.copy(current = current)
    }

    internal fun startDrag(
        item: Item,
        index: Int,
    ) {
        dragState = DragState(initial = index, current = index)
        addSelected(item)
    }

    /**
     * Enables selection mode with no items selected.
     */
    public fun enableSelectionMode() {
        if (selectedState.isEmpty()) {
            manualSelectionMode = true
        }
    }

    /**
     * Disables selection mode and clear selected items.
     */
    public fun disableSelectionMode() {
        selectedState = emptyList()
        manualSelectionMode = false
    }

    /**
     * Toggle the selection mode.
     */
    public fun toggleSelectionMode() {
        if (inSelectionMode) {
            disableSelectionMode()
        } else {
            enableSelectionMode()
        }
    }

    /**
     * Whether or not the provided item is selected.
     *
     * @param[item] The item to check.
     * @return Whether or not the item is selected.
     */
    public fun isSelected(item: Item): Boolean =
        selectedState
            .find { compareSelector(it) == compareSelector(item) } != null

    /**
     * Updates the selected items.
     *
     * @param[selected] The new selected items.
     */
    public fun updateSelected(selected: List<Item>) {
        selectedState = selected

        if (selectedState.isEmpty() && manualSelectionMode) {
            manualSelectionMode = false
        }
    }

    /**
     * Reconciles the current selection with a new list of available items.
     * Items matching by [compareSelector] remain selected with their new instances.
     * Items not in the new list are removed from selection.
     *
     * This is useful when the underlying data changes (e.g., filtering, sorting)
     * and you want to preserve selection state across item recreations.
     *
     * **Important:** The [compareSelector] must return unique values for each distinct item.
     * If [availableItems] contains multiple items with the same [compareSelector] value,
     * only the last item will be available for reconciliation. This is the same requirement
     * as throughout the rest of the DragSelectState API.
     *
     * @param[availableItems] The new list of available items.
     */
    public fun reconcile(availableItems: List<Item>) {
        if (selectedState.isEmpty()) return

        val availableByKey = availableItems.associateBy { compareSelector(it) }
        val newSelection =
            selectedState
                .mapNotNull { oldItem -> availableByKey[compareSelector(oldItem)] }
                .distinctBy { compareSelector(it) }
        updateSelected(newSelection)
    }

    /**
     * Adds the provided item to the selected items.
     *
     * @param[item] The item to add.
     */
    public fun addSelected(item: Item) {
        selectedState += item
    }

    /**
     * Removes the provided item from the selected items.
     *
     * @param[item] The item to remove.
     */
    public fun removeSelected(item: Item) {
        selectedState -= item

        if (selectedState.isEmpty() && manualSelectionMode) {
            manualSelectionMode = false
        }
    }

    /**
     * Clears the selected items.
     */
    @Deprecated(
        message = "Use disableSelectionMode() instead. Will be removed in future version.",
        replaceWith = ReplaceWith("disableSelectionMode()"),
        level = DeprecationLevel.WARNING,
    )
    public fun clear() {
        disableSelectionMode()
    }

    /**
     * Resets the drag state.
     */
    internal fun stopDrag() {
        dragState = dragState.copy(initial = DragState.NONE)
        autoScrollSpeed.value = 0f
    }
}
