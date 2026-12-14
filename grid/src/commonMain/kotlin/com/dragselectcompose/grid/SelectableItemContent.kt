package com.dragselectcompose.grid

import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.dragselectcompose.core.DragSelectState
import com.dragselectcompose.extensions.dragSelectToggleableItem
import com.dragselectcompose.grid.indicator.AnimateSelectionOptions

/**
 * The shared body of the grid and list `SelectableItem` composables.
 *
 * It makes [content] toggleable, animates the selection and draws the indicator icons in selection mode. The
 * [aspectRatio] is only applied when it is not null.
 */
@Composable
internal fun <Item> SelectableItemContent(
    state: DragSelectState<Item>,
    item: Item,
    modifier: Modifier,
    semanticsLabel: String,
    interactionSource: MutableInteractionSource?,
    enableIconIndicator: Boolean,
    selectedIcon: @Composable BoxScope.() -> Unit,
    unselectedIcon: @Composable BoxScope.() -> Unit,
    animateSelection: Boolean,
    animateSelectionOptions: AnimateSelectionOptions,
    aspectRatio: Float?,
    content: @Composable (toggled: Boolean) -> Unit,
) {
    val selected by remember { derivedStateOf { state.isSelected(item) } }

    // Add the semantics and toggleable item modifier to the content.
    Box(
        modifier =
            modifier
                .dragSelectToggleableItem(
                    state = state,
                    item = item,
                    semanticsLabel = semanticsLabel,
                    interactionSource = interactionSource,
                ),
    ) {
        val animatedModifier =
            if (!animateSelection) {
                Modifier
            } else {
                Modifier.animateSelection(selected, animateSelectionOptions)
            }
        val contentModifier =
            if (aspectRatio == null) animatedModifier else animatedModifier.aspectRatio(aspectRatio)

        // Animate the padding and shape when `animateSelection` is true.
        Box(
            propagateMinConstraints = true,
            contentAlignment = Alignment.Center,
            modifier = contentModifier,
        ) {
            content(selected)
        }

        // Display the indicator icons if `enableIconIndicator` is true.
        if (enableIconIndicator && state.inSelectionMode) {
            Box(modifier = Modifier.matchParentSize()) {
                if (selected) {
                    selectedIcon(this)
                } else {
                    unselectedIcon(this)
                }
            }
        }
    }
}

/**
 * Animate the padding and shape when [selected] changes value.
 *
 * @param[selected] Whether the item is selected.
 * @param[options] The options to be used when animating the selection.
 */
private fun Modifier.animateSelection(
    selected: Boolean,
    options: AnimateSelectionOptions,
): Modifier =
    composed {
        val transition = updateTransition(selected, label = "selected")
        val padding by transition.animateDp(label = "padding") { selected ->
            if (selected) options.padding else 0.dp
        }
        val roundedCornerShape by transition.animateDp(label = "corner") { selected ->
            if (selected) options.cornerRadius else 0.dp
        }

        this
            .padding(padding)
            .clip(RoundedCornerShape(roundedCornerShape))
    }
