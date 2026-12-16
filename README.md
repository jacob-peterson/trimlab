# TrimLab

[![CI](https://github.com/jacob-peterson/trimlab/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/jacob-peterson/trimlab/actions/workflows/ci.yml)

Design wall trim on your phone, then take a cut list to the saw.

TrimLab draws a wall to scale with baseboard, chair rail, crown, picture-frame
wainscoting, board and batten or shiplap on it. Drag the trim until the
proportions look right, and TrimLab gives you every cut, miter and board to buy.
Later versions measure the wall with your phone's camera.

It is a Kotlin Multiplatform app with one Compose Multiplatform UI for Android
and iOS.

<p align="center">
  <img src="docs/media/chair-rail-drag-on-both-phones.gif" width="604" alt="The same chair rail dragged on Android, left, and iOS, right. Each rail snaps onto one third of the wall's height, where a dashed guide line appears.">
</p>

## Status

Early development. The repo is being built in the open, one small step at a time.
The build plan lives in [docs/PLAN.md](docs/PLAN.md).

| Version | What it adds |
| --- | --- |
| v0.1.0 | Trim canvas with drag-to-resize and cut lists |
| v0.2.0 | Measure a wall with ARCore and ARKit |

## Modules

| Module | What it holds |
| --- | --- |
| `model` | The wall, its trim layers and design validation. Pure Kotlin, exact lengths from [Tapeline](https://github.com/jacob-peterson/tapeline). |
| `layout` | Places each trim layer on the wall as pieces with exact bounds. Pure Kotlin, no UI. |
| `scene` | Turns a layout into a display list of fills, bevels and dimension labels, so drawing is tested without UI. |
| `editor` | Owns the design being edited: takes actions from the UI and publishes one editor state with the scene and any problems, with undo and redo. Pure Kotlin, no UI. |
| `data` | Saving and loading designs. Empty for now. |
| `shared` | The Compose Multiplatform UI shared by Android and iOS, and the ViewModel that keeps the edit and its history across Android configuration changes. |
| `androidApp`, `iosApp` | Thin platform shells that host the shared UI. |
| `build-logic` | The Gradle convention plugin every Kotlin Multiplatform module applies. |

## Building

You need JDK 17 or newer.

Run every module's tests on the JVM:

```sh
./gradlew jvmTest
```

Open the UI in a desktop window with Compose Hot Reload, so edits show up
without a restart:

```sh
./gradlew :shared:hotRunJvm
```

Install the Android app on a connected phone or emulator:

```sh
./gradlew :androidApp:installDebug
```

Build and run the iOS app on a Mac with Xcode 16 or newer. Open
`iosApp/iosApp.xcodeproj` and run the `iosApp` scheme on a simulator; its first
build phase compiles the shared Kotlin code with Gradle. To run on an iPhone,
put your team ID in `iosApp/Configuration/Config.xcconfig`.

## License

Apache License 2.0. See [LICENSE](LICENSE).
