# TrimLab

[![CI](https://github.com/jacob-peterson/trimlab/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/jacob-peterson/trimlab/actions/workflows/ci.yml)

Design wall trim on your phone, then take a cut list to the saw.

TrimLab draws a wall to scale with baseboard, chair rail, crown, picture-frame
wainscoting, board and batten or shiplap on it. Drag the trim until the
proportions look right, and TrimLab gives you every cut, miter and board to buy.
It can measure the wall with your phone's camera too.

It is a Kotlin Multiplatform app with one Compose Multiplatform UI for Android
and iOS.

<p align="center">
  <img src="docs/media/panel-trims-and-cut-list.gif" width="300" alt="Picture frames are added below the chair rail and their side margin and gap are dragged, then undone away. Board and batten goes on and its battens are dragged further apart, shiplap goes above the rail, and the cut list lists every piece.">
</p>

<p align="center">
  <img src="shared/screenshots/picture-frame-light.png" width="200" alt="Four picture frames below a chair rail, with grips on the margins and gaps, and the picture frame settings under the wall.">
  <img src="shared/screenshots/board-and-batten-light.png" width="200" alt="Board and batten below a chair rail, with a grip on the batten spacing.">
  <img src="shared/screenshots/shiplap-dark.png" width="200" alt="Shiplap boards on a wall in the dark theme.">
</p>

## What 0.1 does

- Draws a wall to scale with baseboard, chair rail, crown, picture frames,
  board and batten, shiplap and bead board, each shaded by its profile.
- Drag any grip to resize trim. Rails snap onto thirds of the wall, and boxes
  and battens stay evenly spaced.
- Type an exact measurement on the keypad, or pick a stock lumber size.
- Paint each trim layer and the wall, with undo and redo for every change.
- Warns about trim that overlaps or no longer fits the wall.
- Builds a cut list: every piece with its length and end cuts, and the boards
  to buy with the spares.
- Light and dark themes, a side panel in landscape, and grips that screen
  readers can adjust.

## Status

Early development. The repo is being built in the open, one small step at a time.
The build plan lives in [docs/PLAN.md](docs/PLAN.md).

| Version | What it adds |
| --- | --- |
| v0.1.0 | Trim canvas with drag-to-resize and cut lists |
| v0.2.0 | Measure a wall with ARCore and ARKit |

## How measuring works

On a phone with ARCore or ARKit, tap **Measure with the camera** instead of
typing the wall's size.

1. Point the phone at the wall and move it slowly until the wall is found.
2. Tap the wall's left and right edges, then the floor line and the ceiling
   line. Each tap lands on the wall's plane, so it counts even where the phone
   hasn't covered the wall yet, and it follows the wall as tracking improves.
3. Tap **Add opening** and the four corners of each door or window, if there
   are any.
4. Check the numbers on the next screen, correct them if you need to, and tap
   **Use**.

The camera code only collects points on the wall. The shared `measure` module
turns them into a width, a height and openings, so both phones do the same math
and it is tested without a camera. Phone AR can be off by a little: check with
a tape before you cut.

Measuring on Android is experimental: it has not yet passed its checklist on a
real phone. If only the floor is found, the scanner asks for the wall's bottom
corners instead, and if the phone loses its place it asks you to start over.

## Modules

| Module | What it holds |
| --- | --- |
| `model` | The wall, its trim layers and design validation. Pure Kotlin, exact lengths from [Tapeline](https://github.com/jacob-peterson/tapeline). |
| `measure` | Turns the points tapped in an AR scan into the wall's size and its doors and windows. Pure Kotlin, no camera. |
| `layout` | Places each trim layer on the wall as pieces with exact bounds. Pure Kotlin, no UI. |
| `scene` | Turns a layout into a display list of fills, bevels and dimension labels, so drawing is tested without UI. |
| `editor` | Owns the design being edited: takes actions from the UI and publishes one editor state with the scene and any problems, with undo and redo. Pure Kotlin, no UI. |
| `data` | Saves every design on the device with Room. |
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

TrimLab gets Tapeline from Maven Central. To build against a Tapeline checkout
in a sibling `tapeline` folder instead, so a change there shows up here with no
publishing, pass `-Ptapeline.local=true` or put `tapeline.local=true` in
`~/.gradle/gradle.properties`.

## License

Copyright (c) 2026 Jacob Peterson. All rights reserved. See [LICENSE](LICENSE).

TrimLab uses [Tapeline](https://github.com/jacob-peterson/tapeline), a
separate library under the Apache License 2.0.
