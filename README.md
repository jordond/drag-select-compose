# Drag Select Compose

![Maven Central](https://img.shields.io/maven-central/v/com.dragselectcompose/dragselect)
[![Kotlin](https://img.shields.io/badge/kotlin-v2.5.0-blue.svg?logo=kotlin)](http://kotlinlang.org)
[![Build](https://github.com/jordond/drag-select-compose/actions/workflows/ci.yml/badge.svg)](https://github.com/jordond/drag-select-compose/actions/workflows/ci.yml)
[![License](https://img.shields.io/github/license/jordond/drag-select-compose)](http://www.apache.org/licenses/LICENSE-2.0)

[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-v1.13.0-blue)](https://github.com/JetBrains/compose-multiplatform)
![badge-android](http://img.shields.io/badge/platform-android-6EDB8D.svg?style=flat)
![badge-ios](http://img.shields.io/badge/platform-ios-CDCDCD.svg?style=flat)
![badge-desktop](http://img.shields.io/badge/platform-desktop-DB413D.svg?style=flat)
![badge-js-wasm](http://img.shields.io/badge/platform-js%2Fwasm-FDD835.svg?style=flat)

This is a Compose Multiplatform library that allows you to easily implement a "Google Photos"-style
multi-selection in your Compose apps.

<img width="250px" alt="demo" src="art/drag-select-compose-demo.gif" />

## Table of Contents

- [Platforms](#platforms)
- [Requirements](#requirements)
- [Inspiration](#inspiration)
- [Setup](#setup)
    - [Single Platform](#single-platform)
    - [Multiplatform](#multiplatform)
    - [Version Catalog](#version-catalog)
- [Migrating](#migrating)
- [Usage](#usage)
    - [Surviving configuration changes](#surviving-configuration-changes)
- [Lazy lists](#lazy-lists)
- [Extensions](#extensions)
- [Grid Wrapper](#wrapper)
- [Demo](#demo)
    - [Android](#android-demo)
    - [Multiplatform](#multiplatform-demo)
- [License](#license)

## Platforms

This library is written for Compose Multiplatform, and can be used on the following platforms:

- Android
- iOS
- JVM (Desktop)
- JavaScript/wasm (Browser)

Every artifact is published for every platform:

| Artifact | Android | iOS (arm64, simulatorArm64) | Desktop (JVM) | JS (browser) | wasmJs (browser) |
|---|:---:|:---:|:---:|:---:|:---:|
| `core` | yes | yes | yes | yes | yes |
| `extensions` | yes | yes | yes | yes | yes |
| `grid` | yes | yes | yes | yes | yes |
| `dragselect` | yes | yes | yes | yes | yes |

## Requirements

- Android `minSdk` 24, built against `compileSdk` 37.1
- Android Gradle Plugin 9.1 or newer
- Kotlin 2.5 or newer for projects that consume the klibs (iOS, JS and wasmJs)
- Compose Multiplatform 1.13 or newer
- iOS on `iosArm64` and `iosSimulatorArm64` only, `iosX64` is no longer published

## Inspiration

This library was inspired by
this [article](https://medium.com/androiddevelopers/create-a-photo-grid-with-multiselect-behavior-using-jetpack-compose-9a8d588a9b63)
and
the [gist](https://gist.github.com/JolandaVerhoef/bcaf96360b92bba974e3796fe37247e2).

As well as the [drag-select-recyclerview](https://github.com/afollestad/drag-select-recyclerview)
library.

## Setup

You can add this library to your project using Gradle.

### Single Platform

To add to a single platform like Android, add the dependency to your app level `build.gradle.kts`
file:

```kotlin
dependencies {
    // Includes the core functionality along with all of the optional modules
    implementation("com.dragselectcompose:dragselect:4.0.0")

    // Or use the modules you want

    // Core functionality
    implementation("com.dragselectcompose:core:4.0.0")

    // Optional extensions for adding semantics and toggle Modifiers to Grid items
    implementation("com.dragselectcompose:extensions:4.0.0")

    // Optional wrappers around LazyGrid that implement the selection UI for you
    implementation("com.dragselectcompose:grid:4.0.0")
}
```

### Multiplatform

To add to a multiplatform project, add the dependency to the common source-set:

```kotlin
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                // Includes the core functionality along with all of the optional modules
                implementation("com.dragselectcompose:dragselect:4.0.0")

                // Or use the modules you want

                // Core functionality
                implementation("com.dragselectcompose:core:4.0.0")

                // Optional extensions for adding semantics and toggle Modifiers to Grid items
                implementation("com.dragselectcompose:extensions:4.0.0")

                // Optional wrappers around LazyGrid that implement the selection UI for you
                implementation("com.dragselectcompose:grid:4.0.0")
            }
        }
    }
}
```

For the supported platforms, see the badges at the top of the README.

### Version catalog

```toml
[versions]
dragselectcompose = "4.0.0"

[libraries]
dragselect = { module = "com.dragselectcompose:dragselect", version.ref = "dragselectcompose" }
dragselect-core = { module = "com.dragselectcompose:core", version.ref = "dragselectcompose" }
dragselect-extensions = { module = "com.dragselectcompose:extensions", version.ref = "dragselectcompose" }
dragselect-grid = { module = "com.dragselectcompose:grid", version.ref = "dragselectcompose" }
```

## Migrating

Upgrading from 3.x? See the [4.0.0 migration guide](docs/migration-4.0.0.md).

## Usage

The `:core` artifact provides a `Modifier` extension for adding a drag-to-select functionality to
your `LazyGrid`:

```kotlin
fun <Item> Modifier.gridDragSelect(
    items: List<Item>,
    state: DragSelectState<Item>,
    enableAutoScroll: Boolean = true,
    autoScrollThreshold: Float? = null,
    enableHaptics: Boolean = true,
    hapticFeedback: HapticFeedback? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
): Modifier
```

It provides the following functionality:

- Adds a long-press drag gesture to select items.
- In selection mode, shift+click selects every item between the last selected item and the clicked
  one, with a mouse or trackpad.
- Maintains a list of selected items.
- Expose a `inSelectionMode: Boolean` which you can use to display an unselected state.
- If `enableAutoScroll` is `true` then the list will start to scroll when reaching the top or bottom
  of the list.
- Will trigger a "long-press" haptics if `enableHaptics` is `true`.
- If your grid has `contentPadding`, pass the same value as `contentPadding` so touches hit the right
  item. The `LazyDragSelect*Grid` wrappers do this for you.

**Note:** By default selected items will be compared using an equality check. If your item is not
a `data class` you must implement `equals` and `hashCode` for your item. Or you can pass a lambda
to `rememberDragSelectState` to compare your items:

```kotlin
val dragSelectState = rememberDragSelectState<Foo>(compareSelector = { it.someProperty })
```

By default selection mode ends as soon as the last item is deselected. To keep it on until
`disableSelectionMode()` or `toggleSelectionMode()` is called, set `persistSelectionMode`:

```kotlin
val dragSelectState = rememberDragSelectState<Foo>(persistSelectionMode = true)

// It can also be changed later, either by passing a new value to rememberDragSelectState
// or by setting it on the state. A direct assignment lasts until the parameter changes.
dragSelectState.persistSelectionMode = false
```

To only keep selection mode on when it was entered from a button, such as a "Select" action, use
`enableSelectionMode(persist = true)`. Selection mode started by a long press still ends when the
last item is deselected:

```kotlin
Button(
    onClick = {
        if (dragSelectState.inSelectionMode) {
            dragSelectState.disableSelectionMode()
        } else {
            dragSelectState.enableSelectionMode(persist = true)
        }
    },
) {
    Text(if (dragSelectState.inSelectionMode) "Cancel" else "Select")
}
```

You can then use `DragSelectState` to render your list of items:

### Basic Example

```kotlin
data class Model(
    val id: Int,
    val title: String,
    val imageUrl: String,
)

@Composeable
fun MyGrid(models: List<Model>) {
    val dragSelectState = rememberDragSelectState<Model>()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 128.dp),
        state = dragSelectState.gridState,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.gridDragSelect(
            items = models,
            state = dragSelectState,
        ),
    ) {
        items(models, key = { it.id }) { model ->
            val isSelected by remember { derivedStateOf { dragSelectState.isSelected(model) } }
            val inSelectionMode = dragSelectState.inSelectionMode

            // Define your Model Composeable and use `isSelected` or `inSelectionMode`
        }
    }
}
```

### Headers and footers

If the grid has items that are not part of `items`, like a header added with `item {}`, pass the
same `key` you give the grid's `items(key = ...)`. Grid items whose key does not come from `key` are
ignored, so they can not start or extend a selection:

```kotlin
LazyVerticalGrid(
    state = dragSelectState.gridState,
    columns = GridCells.Adaptive(minSize = 128.dp),
    modifier = Modifier.gridDragSelect(
        items = models,
        state = dragSelectState,
        key = { it.id },
    ),
) {
    item(key = "header", span = { GridItemSpan(maxLineSpan) }) { Header() }
    items(models, key = { it.id }) { model -> /* ... */ }
}
```

`LazyDragSelectVerticalGrid` and `LazyDragSelectHorizontalGrid` handle headers and footers for you.

The [demo app](demo/kmm) shows the library in use.

### Surviving configuration changes

By default the selection is held with `remember`, so it is lost when an Android `Activity` is
recreated (for example on rotation). Pass an `itemSaver` to keep the selection and selection mode
(including a mode entered with `enableSelectionMode(persist = true)`) with `rememberSaveable`:

```kotlin
val modelSaver = Saver<Model, List<Any>>(
    save = { listOf(it.id, it.title, it.imageUrl) },
    restore = { Model(it[0] as Int, it[1] as String, it[2] as String) },
)

val dragSelectState = rememberDragSelectState(
    itemSaver = modelSaver,
    compareSelector = { it.id },
)
```

On Android the saved values must fit in a `Bundle`, such as primitives, Strings, lists of those, or
`Parcelable`s. If your saver only keeps an ID, call `dragSelectState.reconcile(models)` once your
items are loaded to swap the restored placeholders for the real items.

The `persistSelectionMode` parameter is not saved. It is read from the parameter again after a restore.

## Lazy lists

`Modifier.listDragSelect` adds the same drag-to-select gesture to a `LazyColumn` or `LazyRow`. Pass
the `LazyListState` of the list to both the list and the modifier:

```kotlin
@Composable
fun MyList(models: List<Model>) {
    val dragSelectState = rememberDragSelectState<Model>()
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.listDragSelect(
            items = models,
            state = dragSelectState,
            listState = listState,
        ),
    ) {
        items(models, key = { it.id }) { model ->
            // Your Composable for your item
        }
    }
}
```

The `DragSelectState.gridState` is not used for lists. The index of each list entry must match the
index of its item in `items`, so avoid extra `item {}` entries or sticky headers. Shift+click selects
a range in lists the same way it does in grids.

The `:grid` artifact also has `LazyDragSelectColumn` and `LazyDragSelectRow` wrappers, which work
like the [grid wrappers](#wrapper). Their `SelectableItem` does not force an aspect ratio, since
list rows are rarely square.

```kotlin
LazyDragSelectColumn(items = models, state = dragSelectState) {
    items(key = { it.id }) { model ->
        SelectableItem(item = model) {
            // Your Composable for your item
        }
    }
}
```

## Extensions

Included in the `:dragselectcompose` and `:extensions` artifact are a couple extensions on `Modifer`
to easily add support for accessibility semantics and toggling selection while the Grid is in
selection mode.

- [`Modifier.dragSelectSemantics()`](extensions/src/commonMain/kotlin/com/dragselectcompose/extensions/Semantics.kt)
    - Adds a long click semantics to the modifier for accessibility.
- [`Modifier.dragSelectToggleable()`](extensions/src/commonMain/kotlin/com/dragselectcompose/extensions/Toggleable.kt)
    - Allows you to toggle the item when the Grid is in Selection Mode.
- [`Modifier.dragSelectToggleableItem()`](extensions/src/commonMain/kotlin/com/dragselectcompose/extensions/ToggleableItem.kt)
    - Combines the above two extensions.

```kotlin
@Composeable
fun MyGrid(models: List<Model>) {
    val dragSelectState = rememberDragSelectState<Model>()
    LazyVerticalGrid(
        // ...
    ) {
        items(models, key = { it.id }) { model ->
            // Add semantics and toggleable modifiers
            MyItemContent(
                item = model,
                modifier = Modifier.dragSelectToggleable(
                    state = dragSelectState,
                    item = model,
                ),
            )
        }
    }
}
```

The [demo app](demo/kmm) shows the library in use.

## Wrapper

Included in the `:grid` artifact is a "all-inclusive" drag-select experience. It includes wrappers
around `LazyHorizontalGrid` and `LazyVerticalGrid` that takes care of adding
the `Modifier.gridDragSelect`.

When using `LazyDragSelectVerticalGrid` or `LazyDragSelectHorizontalGrid` the `content()` is scoped
to a custom scope that provides a helper composable for handling the selection indicator, and
animating the padding.

Here is a quick example:

```kotlin
@Composeable
fun MyGrid(models: List<Model>) {
    val dragSelectState = rememberDragSelectState<Model>()

    LazyDragSelectVerticalGrid(
        columns = GridCells.Adaptive(minSize = 128.dp),
        items = models,
        state = dragSelectState,
    ) {
        items(key = { it.id }) { model ->
            SelectableItem(item = model) {
                // Your Composeable for your item
            }
        }
    }
}
```

Now your item will have an animated padding and clipped shape when selected. As well as displaying
indicator icons when the grid is in selection mode, and the item is selected or not.

See the documentation for `LazyDragSelectVerticalGrid` and `SelectableItem` for all the options you
can customize.

You can see a full example
in [`PhotoGrid`](demo/kmm/shared/src/commonMain/kotlin/com/dragselectcompose/demo/PhotoGrid.kt).

## Demo

The demo is a Compose Multiplatform app in `demo/kmm`, with Android, desktop, iOS and web targets.

```shell
git clone git@github.com:jordond/drag-select-compose.git drag-select-compose
cd drag-select-compose
./gradlew :demo:kmm:androidApp:installDebug   # Android
./gradlew :demo:kmm:desktopApp:run            # Desktop
```

Check out [the README](demo/README.md) for more information.

## License

See [LICENSE](LICENSE)
