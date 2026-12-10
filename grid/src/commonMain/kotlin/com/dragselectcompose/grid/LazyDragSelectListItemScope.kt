package com.dragselectcompose.grid

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyScopeMarker
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import com.dragselectcompose.core.DragSelectState
import com.dragselectcompose.grid.indicator.AnimateSelectionDefaults
import com.dragselectcompose.grid.indicator.AnimateSelectionOptions
import com.dragselectcompose.grid.indicator.SelectedIcon
import com.dragselectcompose.grid.indicator.UnselectedIcon

/**
 * Receiver scope being used by the item content parameter of [LazyDragSelectColumn] or [LazyDragSelectRow].
 *
 * @param[Item] The type of the items in the list.
 * @param[state] The [DragSelectState] that is being used to manage the selection.
 * @param[lazyItemScope] The [LazyItemScope] that is being used to render the items.
 */
@LazyScopeMarker
public class LazyDragSelectListItemScope<Item>(
    private val state: DragSelectState<Item>,
    private val lazyItemScope: LazyItemScope,
) {
    /**
     * A Composable that provides selectable support for the [content].
     *
     * @param[item] The item that is being rendered.
     * @param[modifier] The modifier to be applied to the item.
     * @param[semanticsLabel] The label to be used for accessibility.
     * @param[interactionSource] [MutableInteractionSource] that will be used to
     * emit `PressInteraction.Press` when this toggleable is being pressed.
     * @param[enableIconIndicator] Whether to enable the selected indicator.
     * @param[selectedIcon] The icon to be rendered when the item is selected.
     * @param[unselectedIcon] The icon to be rendered when the item is not selected.
     * @param[animateSelection] Whether to animate the padding and shape when selected.
     * @param[animateSelectionOptions] The options to be used when animating the selection.
     * @param[aspectRatio] The aspect ratio applied to the content, or null to let the content size itself.
     * @param[content] The content to be rendered, which receives `true` when the item is selected.
     */
    @Composable
    public fun SelectableItem(
        item: Item,
        modifier: Modifier = Modifier,
        semanticsLabel: String = DEFAULT_LABEL,
        interactionSource: MutableInteractionSource? = null,
        enableIconIndicator: Boolean = true,
        selectedIcon: @Composable BoxScope.() -> Unit = { SelectedIcon() },
        unselectedIcon: @Composable BoxScope.() -> Unit = { UnselectedIcon() },
        animateSelection: Boolean = true,
        animateSelectionOptions: AnimateSelectionOptions = AnimateSelectionDefaults.Default,
        aspectRatio: Float? = null,
        content: @Composable (toggled: Boolean) -> Unit,
    ) {
        SelectableItemContent(
            state = state,
            item = item,
            modifier = modifier,
            semanticsLabel = semanticsLabel,
            interactionSource = interactionSource,
            enableIconIndicator = enableIconIndicator,
            selectedIcon = selectedIcon,
            unselectedIcon = unselectedIcon,
            animateSelection = animateSelection,
            animateSelectionOptions = animateSelectionOptions,
            aspectRatio = aspectRatio,
            content = content,
        )
    }

    /**
     * Animates the appearance, disappearance and placement changes of this item.
     *
     * Wrapper around [LazyItemScope.animateItem].
     *
     * @see LazyItemScope.animateItem
     * @param[fadeInSpec] the animation spec used when the item appears, or null to disable the fade in.
     * @param[placementSpec] the animation spec used when the item moves, or null to disable the placement animation.
     * @param[fadeOutSpec] the animation spec used when the item disappears, or null to disable the fade out.
     * @return A [Modifier] that animates the item.
     */
    public fun Modifier.animateItem(
        fadeInSpec: FiniteAnimationSpec<Float>? = spring(stiffness = Spring.StiffnessMediumLow),
        placementSpec: FiniteAnimationSpec<IntOffset>? =
            spring(
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = IntOffset.VisibilityThreshold,
            ),
        fadeOutSpec: FiniteAnimationSpec<Float>? = spring(stiffness = Spring.StiffnessMediumLow),
    ): Modifier =
        lazyItemScope.run {
            this@animateItem.animateItem(fadeInSpec, placementSpec, fadeOutSpec)
        }

    private companion object {
        private const val DEFAULT_LABEL = "Select"
    }
}
