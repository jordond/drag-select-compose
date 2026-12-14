package com.dragselectcompose.grid

/**
 * A run of grid items that were added from the items list.
 *
 * Grid indices in `[lazyStart, lazyStart + count)` map to item indices `0 until count`.
 *
 * @param[lazyStart] The grid index of the first item in the run.
 * @param[count] The number of items in the run.
 */
internal data class DragSelectSegment(
    val lazyStart: Int,
    val count: Int,
)

/**
 * Maps a grid item index to a position in the items list given to a `LazyDragSelect*Grid`.
 *
 * Grid items added with [LazyDragSelectGridScope.item], such as headers and footers, are not part
 * of the items list and map to `null`. The segments are refreshed each time the grid content is
 * built, which always happens before a layout pass, so the map is current when a gesture reads it.
 */
internal class DragSelectIndexMap {
    private var segments: List<DragSelectSegment> = emptyList()

    /**
     * Replaces the recorded segments.
     *
     * @param[segments] The segments recorded while building the grid content.
     */
    fun update(segments: List<DragSelectSegment>) {
        this.segments = segments
    }

    /**
     * Maps a grid item index to a position in the items list.
     *
     * If no segments were recorded, meaning the content only used [LazyDragSelectGridScope.item],
     * the grid index is returned unchanged. Otherwise the first segment containing [lazyIndex]
     * wins, and `null` is returned for grid items outside every segment.
     *
     * @param[lazyIndex] The index of the item in the lazy grid.
     * @return The position in the items list, or `null` if the grid item is not selectable.
     */
    fun itemIndexOf(lazyIndex: Int): Int? {
        val segments = segments
        if (segments.isEmpty()) return lazyIndex

        val segment =
            segments.firstOrNull { lazyIndex >= it.lazyStart && lazyIndex < it.lazyStart + it.count }
                ?: return null

        return lazyIndex - segment.lazyStart
    }
}
