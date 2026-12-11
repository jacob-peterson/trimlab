# TrimLab

Design wall trim on your phone, then take a cut list to the saw.

TrimLab draws a wall to scale with baseboard, chair rail, crown, picture-frame
wainscoting, board and batten or shiplap on it. Drag the trim until the
proportions look right, and TrimLab gives you every cut, miter and board to buy.
Later versions measure the wall with your phone's camera.

It is a Kotlin Multiplatform app with one Compose Multiplatform UI for Android
and iOS.

## Status

Early development. The repo is being built in the open, one small step at a time.

| Version | What it adds |
| --- | --- |
| v0.1.0 | Trim canvas with drag-to-resize and cut lists |
| v0.2.0 | Measure a wall with ARCore and ARKit |

## Building

You need JDK 17 or newer.

```sh
./gradlew help
```

Android and iOS app modules arrive in the next commits.

## License

Apache License 2.0. See [LICENSE](LICENSE).
