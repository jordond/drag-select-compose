package com.dragselectcompose.grid

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyScopeMarker
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import com.dragselectcompose.core.DragSelectState

/**
 * Receiver scope for [LazyDragSelectColumn] and [LazyDragSelectRow].
 *
 * This is a subset of [LazyListScope]. Every entry is backed by an item from the list passed to the wrapper, so the
 * index of each entry matches its index in that list.
 *
 * @param[Item] The type of the items in the list.
 */
@LazyScopeMarker
public interface LazyDragSelectListScope<Item> {
    /**
     * Adds a single item to the scope.
     *
     * Wrapper around [LazyListScope.item]. Drag select maps each list index to the item at the same index in the
     * list passed to the wrapper, so an extra entry shifts that mapping for every entry after it.
     *
     * @see LazyListScope.item
     * @param[key] a stable and unique key representing the item. Using the same key for multiple
     * items in the list is not allowed. Type of the key should be saveable via Bundle on Android.
     * If null is passed the position in the list will represent the key.
     * @param[contentType] the type of the content of this item. The item compositions of the same
     * type could be reused more efficiently. Note that null is a valid type and items of such
     * type will be considered compatible.
     * @param[content] the content of the item.
     */
    public fun item(
        key: Any? = null,
        contentType: Any? = null,
        content: @Composable LazyDragSelectListItemScope<Item>.() -> Unit,
    )

    /**
     * Adds every [Item] passed to the wrapper to the scope.
     *
     * Wrapper around [LazyListScope.items].
     *
     * @see LazyListScope.items
     * @param[key] a factory of stable and unique keys representing the item. Using the
     * same key for multiple items in the list is not allowed. Type of the key should be saveable
     * via Bundle on Android. If null is passed the position in the list will represent the key.
     * @param[contentType] a factory of the content types for the item. The item compositions of
     * the same type could be reused more efficiently. Note that null is a valid type and items of
     * such type will be considered compatible.
     * @param[itemContent] the content displayed by a single item.
     */
    public fun items(
        key: ((item: Item) -> Any)? = null,
        contentType: (item: Item) -> Any? = { null },
        itemContent: @Composable LazyDragSelectListItemScope<Item>.(item: Item) -> Unit,
    )

    /**
     * Adds every [Item] passed to the wrapper to the scope, along with its index.
     *
     * Wrapper around [LazyListScope.items] that also passes the index of each item.
     *
     * @param[key] a factory of stable and unique keys representing the item. Using the
     * same key for multiple items in the list is not allowed. Type of the key should be saveable
     * via Bundle on Android. If null is passed the position in the list will represent the key.
     * @param[contentType] a factory of the content types for the item. The item compositions of
     * the same type could be reused more efficiently. Note that null is a valid type and items of
     * such type will be considered compatible.
     * @param[itemContent] the content displayed by a single item.
     */
    public fun itemsIndexed(
        key: ((index: Int, item: Item) -> Any)? = null,
        contentType: (index: Int, item: Item) -> Any? = { _, _ -> null },
        itemContent: @Composable LazyDragSelectListItemScope<Item>.(index: Int, item: Item) -> Unit,
    )
}

/**
 * Implementation of [LazyDragSelectListScope] that wraps a [LazyListScope].
 *
 * @param[listScope] The [LazyListScope] to wrap.
 * @param[items] The list of items to display.
 * @param[stateProvider] A function that returns the [DragSelectState] for this list.
 */
internal class DefaultLazyDragSelectListScope<Item>(
    private val listScope: LazyListScope,
    private val items: List<Item>,
    private val stateProvider: () -> DragSelectState<Item>,
) : LazyDragSelectListScope<Item> {
    override fun item(
        key: Any?,
        contentType: Any?,
        content: @Composable LazyDragSelectListItemScope<Item>.() -> Unit,
    ) {
        listScope.item(key, contentType) {
            val scope =
                LazyDragSelectListItemScope(
                    state = this@DefaultLazyDragSelectListScope.stateProvider(),
                    lazyItemScope = this,
                )
            content(scope)
        }
    }

    override fun items(
        key: ((item: Item) -> Any)?,
        contentType: (item: Item) -> Any?,
        itemContent: @Composable LazyDragSelectListItemScope<Item>.(item: Item) -> Unit,
    ) {
        val items = this.items
        listScope.items(
            count = items.size,
            key = if (key != null) { index -> key(items[index]) } else null,
            contentType = { index -> contentType(items[index]) },
        ) { index ->
            val scope =
                LazyDragSelectListItemScope(
                    state = this@DefaultLazyDragSelectListScope.stateProvider(),
                    lazyItemScope = this,
                )
            itemContent(scope, items[index])
        }
    }

    override fun itemsIndexed(
        key: ((index: Int, item: Item) -> Any)?,
        contentType: (index: Int, item: Item) -> Any?,
        itemContent: @Composable LazyDragSelectListItemScope<Item>.(index: Int, item: Item) -> Unit,
    ) {
        listScope.itemsIndexed(
            items = items,
            key = key,
            contentType = contentType,
        ) { index, item ->
            val scope =
                LazyDragSelectListItemScope(
                    state = this@DefaultLazyDragSelectListScope.stateProvider(),
                    lazyItemScope = this,
                )
            itemContent(scope, index, item)
        }
    }
}
