package com.dragselectcompose.core

import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.Saver
import dev.drewhamilton.poko.Poko

/**
 * Represents the current state of a drag gesture.
 *
 * @param[initial] The index of the item where the drag gesture started.
 * @param[current] The index of the item where the drag gesture is currently at.
 */
@Poko
@Stable
public class DragState(
    internal val initial: Int,
    internal val current: Int,
) {
    internal val isDragging: Boolean
        get() = initial != NONE && current != NONE

    internal fun copy(
        initial: Int = this.initial,
        current: Int = this.current,
    ): DragState = DragState(initial = initial, current = current)

    internal companion object {
        internal const val NONE = -1

        internal fun create(
            initial: Int = NONE,
            current: Int = NONE,
        ): DragState = DragState(initial, current)

        @Suppress("ktlint:standard:property-naming")
        internal val Saver =
            Saver<DragState, Pair<Int, Int>>(
                save = { it.initial to it.current },
                restore = { (initial, current) -> DragState(initial = initial, current = current) },
            )
    }
}
