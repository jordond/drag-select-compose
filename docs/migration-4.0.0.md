# Migrating to 4.0.0

4.0.0 raises the toolchain requirements and drops one iOS target. The drag-select API you call from your app is
unchanged, apart from the internal declarations described at the end.

## Requirements

| | 3.x | 4.0.0 |
|---|---|---|
| Android `minSdk` | 23 | 24 |
| Android `compileSdk` | 36 | 37.1 |
| Android Gradle Plugin | 8.x | 9.1 or newer |
| Kotlin | 2.3 | 2.5 or newer for klib consumers |
| Compose Multiplatform | 1.10 | 1.13 or newer |

### Android minSdk 24

Apps with `minSdk` 23 can no longer depend on the library. Raise your `minSdk` to 24 or higher.

### compileSdk 37.1

The library is compiled against API 37.1. Your app must compile against the same or a newer `compileSdk`, so install
that platform and raise `compileSdk` in your module.

### Android Gradle Plugin 9.1

The Android artifacts are built with the `com.android.kotlin.multiplatform.library` plugin, so a consuming build
needs AGP 9.1 or newer. Upgrade AGP and Gradle first, see the
[AGP release notes](https://developer.android.com/build/releases/gradle-plugin).

### Kotlin 2.5

The iOS, JS and wasmJs artifacts are klibs, and a klib can only be read by a compiler at least as new as the one that
wrote it. Upgrade the Kotlin Gradle plugin to 2.5 or newer. JVM and Android consumers are not affected by the klib
requirement, but the Compose Multiplatform 1.13 requirement still applies.

## iosX64 is removed

The `iosX64` target (the Intel iOS simulator) is no longer published. Only `iosArm64` and `iosSimulatorArm64` are
available. If your project declares `iosX64()`, remove it, or the dependency will fail to resolve for that target:

```kotlin
kotlin {
    iosArm64()
    iosSimulatorArm64()
}
```

Intel Macs can no longer run the simulator target from this library. Stay on 3.x if you need that.

## Internal declarations require an opt-in

Some declarations in `:core` that were never meant to be called from an app are now marked
`@InternalDragSelectApi`. Using one is a compile error until you opt in, and it may change in any release without
notice. If your code uses one, prefer the public API. Opting in is only a stopgap:

```kotlin
@OptIn(InternalDragSelectApi::class)
fun usesAnInternal() { /* ... */ }
```

The release notes for 4.0.0 list the exact declarations that moved.
