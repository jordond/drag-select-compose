package com.dragselectcompose.core

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
 * changed in any way if it has already been created. The exception is [persistSelectionMode]: whenever the
 * parameter changes, its new value is copied to [DragSelectState.persistSelectionMode]. A value assigned directly to
 * the state is kept until the parameter changes again.
 *
 * The selection is **not** kept across configuration changes or process death. Use the overload
 * that takes an `itemSaver` to keep it.
 *
 * @param[Item] The type of the items in the list.
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid. It is not used
 * when the state drives a lazy list through [listDragSelect].
 * @param[initialSelection] The initial selection of items.
 * @param[persistSelectionMode] When true, selection mode stays enabled after the last item is deselected, until
 * [DragSelectState.disableSelectionMode] or [DragSelectState.toggleSelectionMode] is called.
 * @return A [DragSelectState] that can be used to control the selection.
 */
@Composable
public fun <Item> rememberDragSelectState(
    lazyGridState: LazyGridState = rememberLazyGridState(),
    initialSelection: List<Item> = emptyList(),
    persistSelectionMode: Boolean = false,
): DragSelectState<Item> =
    rememberDragSelectState(
        compareSelector = { it as Any },
        lazyGridState = lazyGridState,
        initialSelection = initialSelection,
        persistSelectionMode = persistSelectionMode,
    )

/**
 * Creates a [DragSelectState] that is remembered across compositions.
 *
 * Changes to the provided initial values will **not** result in the state being recreated or
 * changed in any way if it has already been created. The exception is [persistSelectionMode]: whenever the
 * parameter changes, its new value is copied to [DragSelectState.persistSelectionMode]. A value assigned directly to
 * the state is kept until the parameter changes again.
 *
 * The selection is **not** kept across configuration changes or process death. Use the overload
 * that takes an `itemSaver` to keep it.
 *
 * @param[Item] The type of the items in the list.
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid. It is not used
 * when the state drives a lazy list through [listDragSelect].
 * @param[initialSelection] The initial selection of items.
 * @param[compareSelector] A factory for selecting a property of [Item] to compare.
 * Must return unique values for each distinct item (e.g., an ID property).
 * @param[persistSelectionMode] When true, selection mode stays enabled after the last item is deselected, until
 * [DragSelectState.disableSelectionMode] or [DragSelectState.toggleSelectionMode] is called.
 * @return A [DragSelectState] that can be used to control the selection.
 */
@Composable
public fun <Item> rememberDragSelectState(
    compareSelector: (Item) -> Any = { it as Any },
    lazyGridState: LazyGridState = rememberLazyGridState(),
    initialSelection: List<Item> = emptyList(),
    persistSelectionMode: Boolean = false,
): DragSelectState<Item> {
    val dragState = rememberSaveable(saver = DragState.Saver) { DragState.create() }

    val state =
        remember(lazyGridState) {
            DragSelectState(
                initialSelection = initialSelection,
                gridState = lazyGridState,
                compareSelector = compareSelector,
                dragState = dragState,
                persistSelectionMode = persistSelectionMode,
            )
        }

    LaunchedEffect(state, persistSelectionMode) { state.persistSelectionMode = persistSelectionMode }

    return state
}

/**
 * Creates a [DragSelectState] that is remembered across compositions and saved with
 * [rememberSaveable], so the selection survives configuration changes and process death.
 *
 * The selected items, the manual selection mode and whether it was entered with
 * `enableSelectionMode(persist = true)` are saved, along with the start of the next shift+click range.
 * [persistSelectionMode] is not saved, it is taken from the parameter
 * and copied to [DragSelectState.persistSelectionMode] whenever the parameter changes. Each selected item is saved with
 * [itemSaver], which must produce values the platform can save. On Android that means values a
 * `Bundle` can hold, such as primitives, Strings, lists of those, or `Parcelable`s. Items whose
 * save or restore returns `null` are dropped from the restored selection.
 *
 * If [itemSaver] only saves an ID, the restored items can be placeholders. Call
 * [DragSelectState.reconcile] with the current items after restoring to swap them for the real
 * instances.
 *
 * Changes to the provided initial values will **not** result in the state being recreated or
 * changed in any way if it has already been created. The exception is [persistSelectionMode]: whenever the
 * parameter changes, its new value is copied to [DragSelectState.persistSelectionMode].
 *
 * @param[Item] The type of the items in the list.
 * @param[itemSaver] The [Saver] used to save and restore each selected item.
 * @param[compareSelector] A factory for selecting a property of [Item] to compare.
 * Must return unique values for each distinct item (e.g., an ID property).
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid.
 * @param[initialSelection] The initial selection of items, used when there is nothing to restore.
 * @param[persistSelectionMode] When true, selection mode stays enabled after the last item is deselected, until
 * [DragSelectState.disableSelectionMode] or [DragSelectState.toggleSelectionMode] is called.
 * @return A [DragSelectState] that can be used to control the selection.
 */
@Composable
public fun <Item> rememberDragSelectState(
    itemSaver: Saver<Item, out Any>,
    compareSelector: (Item) -> Any = { it as Any },
    lazyGridState: LazyGridState = rememberLazyGridState(),
    initialSelection: List<Item> = emptyList(),
    persistSelectionMode: Boolean = false,
): DragSelectState<Item> {
    val dragState = rememberSaveable(saver = DragState.Saver) { DragState.create() }

    val state =
        rememberSaveable(
            lazyGridState,
            saver = dragSelectStateSaver(itemSaver, lazyGridState, compareSelector, dragState, persistSelectionMode),
        ) {
            DragSelectState(
                initialSelection = initialSelection,
                gridState = lazyGridState,
                compareSelector = compareSelector,
                dragState = dragState,
                persistSelectionMode = persistSelectionMode,
            )
        }

    LaunchedEffect(state, persistSelectionMode) { state.persistSelectionMode = persistSelectionMode }

    return state
}

/**
 * Creates a [Saver] for [DragSelectState] that saves the manual selection mode, the persist-until-disabled
 * flag, the position of the shift+click anchor among the saved items (or -1), then each selected item, saved with
 * [itemSaver]. Restored states start with [persistSelectionMode].
 */
@Suppress("UNCHECKED_CAST")
internal fun <Item> dragSelectStateSaver(
    itemSaver: Saver<Item, out Any>,
    gridState: LazyGridState,
    compareSelector: (Item) -> Any,
    dragState: DragState,
    persistSelectionMode: Boolean = false,
): Saver<DragSelectState<Item>, Any> {
    val saver = itemSaver as Saver<Item, Any>
    return listSaver(
        save = { state ->
            val savedItems = mutableListOf<Any>()
            var anchorPosition = -1
            state.selected.forEach { item ->
                val saved = with(saver) { save(item) } ?: return@forEach
                if (state.anchorKey != null && compareSelector(item) == state.anchorKey) {
                    anchorPosition = savedItems.size
                }
                savedItems += saved
            }
            buildList {
                add(state.manualSelectionMode)
                add(state.persistUntilDisabled)
                add(anchorPosition)
                addAll(savedItems)
            }
        },
        restore = { saved ->
            val restoredItems = saved.drop(3).map { saver.restore(it) }
            val anchorPosition = saved.getOrNull(2) as? Int ?: -1
            DragSelectState<Item>(
                initialSelection = restoredItems.filterNotNull(),
                gridState = gridState,
                compareSelector = compareSelector,
                dragState = dragState,
                persistSelectionMode = persistSelectionMode,
            ).apply {
                manualSelectionMode = saved.getOrNull(0) as? Boolean ?: false
                persistUntilDisabled = saved.getOrNull(1) as? Boolean ?: false
                anchorKey = restoredItems.getOrNull(anchorPosition)?.let(compareSelector)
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
 * @param[gridState] The [LazyGridState] that will be used to control the items in the grid. It is not used when
 * the state drives a lazy list through [listDragSelect].
 * @param[dragState] The current drag state.
 * @param[compareSelector] A factory for selecting a property of [Item] to compare.
 * Must return unique values for each distinct item (e.g., an ID property).
 * @param[persistSelectionMode] The initial value of [DragSelectState.persistSelectionMode].
 */
@Suppress("MemberVisibilityCanBePrivate")
@Poko
@Stable
public class DragSelectState<Item>(
    initialSelection: List<Item>,
    public val gridState: LazyGridState,
    internal val compareSelector: (Item) -> Any,
    internal var dragState: DragState,
    persistSelectionMode: Boolean = false,
) {
    /**
     * A state object that can be hoisted to control and observe selected items.
     *
     * In most cases, this will be created via [rememberDragSelectState].
     *
     * @param[gridState] The [LazyGridState] that will be used to control the items in the grid. It is not used when
     * the state drives a lazy list through [listDragSelect].
     * @param[initialIndex] The initial index of the item that was long pressed.
     * @param[initialSelection] The initial selection of items.
     */
    public constructor(
        gridState: LazyGridState,
        initialIndex: Int,
        initialSelection: List<Item>,
    ) : this(initialSelection, gridState, { it as Any }, DragState.create(initial = initialIndex), false)

    /**
     * Whether selection mode stays enabled after the last item is deselected.
     *
     * When true, selection mode only ends when [disableSelectionMode] or [toggleSelectionMode] is called. When false,
     * selection mode ends as soon as the selection becomes empty, unless it was entered with
     * `enableSelectionMode(persist = true)`. Changing this value only affects later deselections, it does not end a
     * selection mode that is already active.
     */
    public var persistSelectionMode: Boolean by mutableStateOf(persistSelectionMode)

    /**
     * Whether the current selection mode was entered with `enableSelectionMode(persist = true)`.
     */
    internal var persistUntilDisabled: Boolean by mutableStateOf(false)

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
     * The [compareSelector] key of the last item that was selected on its own, used as the start of a
     * shift+click range. `null` when there is no anchor. It is always a key of an item in [selected], and is cleared
     * when that item is deselected or the selection becomes empty.
     */
    internal var anchorKey: Any? = null

    /**
     * Whether a shift+click is in progress. While `true`, the long-press drag gesture does not start, so
     * holding a shift+click does not move the anchor.
     */
    internal var shiftClickInProgress: Boolean = false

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
     * Selects every item between the anchor and [toIndex] in [items], keeping the current selection.
     *
     * The anchor is the last item selected on its own. Without one, the last item in [selected] is used
     * instead. When neither exists or the anchor is no longer in [items], only the item at [toIndex] is
     * selected. The item at [toIndex] becomes the new anchor. Does nothing when [toIndex] is out of bounds.
     *
     * @param[items] The list of items in the grid.
     * @param[toIndex] The index of the item that was shift+clicked.
     */
    internal fun selectRange(
        items: List<Item>,
        toIndex: Int,
    ) {
        val target = items.getOrNull(toIndex) ?: return
        val anchorIndex =
            (anchorKey ?: selectedState.lastOrNull()?.let(compareSelector))
                ?.let { key -> items.indexOfFirst { compareSelector(it) == key } }
                ?.takeIf { it >= 0 }
                ?: toIndex

        val range = items.subList(minOf(anchorIndex, toIndex), maxOf(anchorIndex, toIndex) + 1)
        val newSelection = (selectedState + range).distinctBy { compareSelector(it) }

        updateSelected(newSelection)
        anchorKey = compareSelector(target)
    }

    /**
     * Enables selection mode with no items selected.
     *
     * Without [persistSelectionMode], selection mode ends again once the selection becomes empty.
     */
    public fun enableSelectionMode() {
        if (selectedState.isEmpty()) {
            manualSelectionMode = true
        }
    }

    /**
     * Enables selection mode, optionally keeping it enabled after the last item is deselected.
     *
     * When [persist] is true, selection mode stays enabled until [disableSelectionMode] or [toggleSelectionMode] is
     * called, even if [persistSelectionMode] is false. This is useful for a "Select" button, where the user expects
     * to stay in selection mode while toggling items. When [persist] is false, this behaves like
     * [enableSelectionMode] without arguments.
     *
     * @param[persist] Whether selection mode should stay enabled when the selection becomes empty.
     */
    public fun enableSelectionMode(persist: Boolean) {
        if (persist) {
            persistUntilDisabled = true
            manualSelectionMode = true
        } else {
            enableSelectionMode()
        }
    }

    /**
     * Disables selection mode and clear selected items.
     */
    public fun disableSelectionMode() {
        selectedState = emptyList()
        manualSelectionMode = false
        anchorKey = null
        persistUntilDisabled = false
    }

    /**
     * Updates [manualSelectionMode] after the selection changed, so selection mode either ends or persists once the
     * selection is empty.
     */
    private fun onSelectionChanged(wasInSelectionMode: Boolean) {
        if (selectedState.isEmpty()) {
            anchorKey = null
            manualSelectionMode = wasInSelectionMode && (persistSelectionMode || persistUntilDisabled)
        }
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
     * When the current shift+click anchor is not in [selected], it is cleared and the last selected item is used
     * as the start of the next range instead.
     *
     * @param[selected] The new selected items.
     */
    public fun updateSelected(selected: List<Item>) {
        val wasInSelectionMode = inSelectionMode
        selectedState = selected
        if (anchorKey != null && selected.none { compareSelector(it) == anchorKey }) {
            anchorKey = null
        }
        onSelectionChanged(wasInSelectionMode)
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
     * The item also becomes the start of the next shift+click range.
     *
     * @param[item] The item to add.
     */
    public fun addSelected(item: Item) {
        selectedState += item
        anchorKey = compareSelector(item)
    }

    /**
     * Removes the provided item from the selected items.
     * When the item is the start of the next shift+click range, the last selected item is used as the start
     * instead.
     *
     * @param[item] The item to remove.
     */
    public fun removeSelected(item: Item) {
        val wasInSelectionMode = inSelectionMode
        selectedState -= item
        if (anchorKey != null && anchorKey == compareSelector(item)) {
            anchorKey = null
        }
        onSelectionChanged(wasInSelectionMode)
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
