# Module core

State and gesture handling for Google Photos style drag-to-select in a lazy grid or lazy list.

- `DragSelectState` and `rememberDragSelectState` hold the selected items and selection mode. Pass an
  `itemSaver` to keep the selection across configuration changes.
- `Modifier.gridDragSelect` adds the long press and drag gesture, including auto-scrolling near the grid edges, and
  shift+click range selection while in selection mode.
- `Modifier.listDragSelect` adds the same gestures to a `LazyColumn` or `LazyRow`.
- `GridDragSelectDefaults` provides the default haptics and auto-scroll threshold.

Use this module directly when you want to wire the modifier into your own `LazyGrid`, `LazyColumn` or `LazyRow`.
