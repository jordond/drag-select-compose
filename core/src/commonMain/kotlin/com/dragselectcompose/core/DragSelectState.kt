package com.dragselectcompose.core

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
 * @param[Item] The type of the items in the list.
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid.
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
 * Kept for binary compatibility with callers compiled before `persistSelectionMode` was added.
 *
 * @param[Item] The type of the items in the list.
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid.
 * @param[initialSelection] The initial selection of items.
 * @return A [DragSelectState] that can be used to control the selection.
 */
@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
@Composable
public fun <Item> rememberDragSelectState(
    lazyGridState: LazyGridState = rememberLazyGridState(),
    initialSelection: List<Item> = emptyList(),
): DragSelectState<Item> =
    rememberDragSelectState(
        lazyGridState = lazyGridState,
        initialSelection = initialSelection,
        persistSelectionMode = false,
    )

/**
 * Creates a [DragSelectState] that is remembered across compositions.
 *
 * Changes to the provided initial values will **not** result in the state being recreated or
 * changed in any way if it has already been created. The exception is [persistSelectionMode]: whenever the
 * parameter changes, its new value is copied to [DragSelectState.persistSelectionMode]. A value assigned directly to
 * the state is kept until the parameter changes again.
 *
 * @param[Item] The type of the items in the list.
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid.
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
 * Creates a [DragSelectState] that is remembered across compositions.
 *
 * Kept for binary compatibility with callers compiled before `persistSelectionMode` was added.
 *
 * @param[Item] The type of the items in the list.
 * @param[lazyGridState] The [LazyGridState] that will be used to control the items in the grid.
 * @param[initialSelection] The initial selection of items.
 * @param[compareSelector] A factory for selecting a property of [Item] to compare.
 * Must return unique values for each distinct item (e.g., an ID property).
 * @return A [DragSelectState] that can be used to control the selection.
 */
@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
@Composable
public fun <Item> rememberDragSelectState(
    compareSelector: (Item) -> Any = { it as Any },
    lazyGridState: LazyGridState = rememberLazyGridState(),
    initialSelection: List<Item> = emptyList(),
): DragSelectState<Item> =
    rememberDragSelectState(
        compareSelector = compareSelector,
        lazyGridState = lazyGridState,
        initialSelection = initialSelection,
        persistSelectionMode = false,
    )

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
     * Kept for binary compatibility with callers compiled before [persistSelectionMode] was added.
     *
     * @param[initialSelection] The initial selection of items.
     * @param[gridState] The [LazyGridState] that will be used to control the items in the grid.
     * @param[compareSelector] A factory for selecting a property of [Item] to compare.
     * @param[dragState] The current drag state.
     */
    @Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    public constructor(
        initialSelection: List<Item>,
        gridState: LazyGridState,
        compareSelector: (Item) -> Any,
        dragState: DragState,
    ) : this(initialSelection, gridState, compareSelector, dragState, persistSelectionMode = false)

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
    private var persistUntilDisabled: Boolean by mutableStateOf(false)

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

    private var manualSelectionMode: Boolean by mutableStateOf(false)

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
        persistUntilDisabled = false
    }

    /**
     * Updates [manualSelectionMode] after the selection changed, so selection mode either ends or persists once the
     * selection is empty.
     */
    private fun onSelectionChanged(wasInSelectionMode: Boolean) {
        if (selectedState.isEmpty()) {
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
     *
     * @param[selected] The new selected items.
     */
    public fun updateSelected(selected: List<Item>) {
        val wasInSelectionMode = inSelectionMode
        selectedState = selected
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
        val wasInSelectionMode = inSelectionMode
        selectedState -= item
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
