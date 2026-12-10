package com.dragselectcompose.core

/**
 * Marks declarations that are public only so other DragSelectCompose modules can use them.
 *
 * They are not part of the supported API, and may change or be removed without notice.
 */
@RequiresOptIn(
    level = RequiresOptIn.Level.ERROR,
    message = "This is internal to DragSelectCompose and is not intended for public use.",
)
@Retention(AnnotationRetention.BINARY)
public annotation class InternalDragSelectApi
