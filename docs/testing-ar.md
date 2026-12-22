# Testing AR measuring on Android

The scanner can't be tested on CI: ARCore needs a camera, motion sensors and Google Play Services for AR. Run through this list on a real phone before a release that touches `WallScanner.android.kt`, `ArScanning.android.kt` or the measure flow, and again on the emulator's virtual scene.

## Setup

**Real phone**

- An ARCore-supported phone ([list](https://developers.google.com/ar/devices)) with USB debugging on.
- Install the debug build: `./gradlew :androidApp:installDebug`, or the `trimlab-debug-apk` artifact from the CI run.
- A wall with some texture or a picture on it, a visible floor line and ceiling line, and normal room light.

**Emulator**

- A Pixel image with Google Play, API 33 or later.
- In the AVD's advanced settings set **Camera back** to **VirtualScene**.
- Install Google Play Services for AR from the Play Store in the emulator, or sideload the latest `Google_Play_Services_for_AR_*_x86_for_emulator.apk` from the ARCore SDK releases.
- In the virtual scene hold **Option** (macOS) or **Alt** and use WASD and the mouse to move. Walk up to the kitchen wall so it fills most of the view.

Before each permission case, reset the app with `adb shell pm clear io.github.jacobpeterson.trimlab.android`, which also clears the saved design.

## Checklist

Do every item on the real phone and on the emulator, unless it says otherwise.

### Camera permission

- [ ] First time: Wall size → **Measure with the camera** shows the system camera prompt over a black screen, not SceneView's own overlay.
- [ ] **Allow** (or **While using the app**): the camera feed appears and the prompt reads "Tap the wall's left edge".
- [ ] **Only this time**: the scan works; after the app is killed and reopened, Measure asks again.
- [ ] **Don't allow** once: back on Wall size, the red message says to tap Measure to allow it. There is no Open settings button.
- [ ] Tap Measure again: the system prompt comes back.
- [ ] **Don't allow** a second time: the message says camera access is off and an **Open settings** button appears.
- [ ] Tap Measure again: no prompt, straight back to Wall size with the same message and button.
- [ ] **Open settings** opens TrimLab's app info page. Turn on Camera, go back, tap Measure: the scanner opens without a prompt.
- [ ] Revoke the camera from settings while the scanner is open: the app restarts or returns to Wall size without crashing.

### ARCore missing and out of date

Real phone only for the out-of-date case; uninstall works on both.

- [ ] Uninstall Google Play Services for AR (`adb uninstall com.google.ar.core`), then open Wall size: the Measure button still shows, since ARCore is installable.
- [ ] Tap Measure: Play's install prompt for ARCore appears. Install it and come back: the scan starts.
- [ ] Decline the install: back on Wall size with "This phone can't measure with AR", and no crash.
- [ ] Out of date: install an older ARCore APK with `adb install -r -d`, then tap Measure: the update prompt appears, and declining it behaves like declining the install.
- [ ] On a phone or emulator image that doesn't support ARCore at all, the Measure button is not shown.

### Plane finding

- [ ] Move the phone slowly across the wall: within a few seconds the plane renderer's dots cover the wall.
- [ ] Point at the floor: it is found as well (horizontal and vertical finding).
- [ ] Cover the camera or turn the lights off: the prompt changes to the light message and back once it can see.
- [ ] Shake the phone: the prompt says to move more slowly.
- [ ] A plain white wall with nothing on it: the prompt asks for a part with some detail. Note how long finding takes.

### Each tap

- [ ] Left edge: a tap at the real edge drops a dot, even past the part of the wall ARCore has covered, and the prompt moves to the right edge.
- [ ] Right edge: a second dot, a line between the two, and the prompt moves to the floor line.
- [ ] Floor line: a tap where the wall meets the floor drops a dot; the prompt moves to the ceiling line.
- [ ] Ceiling line: a fourth dot and a second line; the prompt says to add doors and windows or tap Done, and **Add opening** and **Done** are enabled.
- [ ] Taps after the fourth do nothing until **Add opening** is tapped.
- [ ] Dots stay on the wall, shifting only slightly as ARCore refines it, as the phone moves and when walking a step back.
- [ ] **Undo** after each step removes the last dot and line and brings back that step's prompt; Undo is disabled with no dots.
- [ ] **Done** opens the confirm screen. Compare the width and height with a tape measure: note both and the difference. Within 1" on a wall about 10 ft wide is the target.
- [ ] **Scan again** on the confirm screen starts a fresh scan with no dots.
- [ ] **Use** applies the size to the design.

### Openings

- [ ] **Add opening**: the prompt asks for the top left corner; **Add opening** goes away and **Done** is disabled until all four corners are in.
- [ ] A door: each corner drops a dot joined to the last, and the fourth closes the outline. The outline sits on the wall, not on the floor or the door's far side.
- [ ] A window: taps on the glass land on the wall's plane, not on what is behind it.
- [ ] A second opening can be added, and its outline doesn't join the first.
- [ ] **Undo** steps back a corner at a time, then out of the opening, then into the one before it.
- [ ] **Done**: the confirm screen lists each opening, a door where it reaches the floor and a window otherwise. Compare the size and place with a tape: within 1" is the target.
- [ ] Remove one on the confirm screen, then **Use**: only the others are on the wall.
- [ ] Scan the same door again and **Use**: it is replaced, not doubled.

### Cancel

- [ ] **Cancel** at each step (no dots, some dots, all four) returns to Wall size with no error message and the size unchanged.
- [ ] System back in the scanner does the same.
- [ ] Home, then reopen the app while scanning: the scan resumes or restarts without a crash, and the dots don't float in the wrong place.
- [ ] Rotate the phone while scanning: no crash.

## Recording a run

Note the phone or emulator, its Android version, the ARCore version (Settings → Apps → Google Play Services for AR), the measured and tape-measured sizes, and anything that failed, in the pull request or release notes.
