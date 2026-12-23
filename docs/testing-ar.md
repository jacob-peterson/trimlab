# Testing AR measuring

The scanners can't be tested on CI, so each phone has a checklist to run by hand: [Android](#android) and [iPhone](#iphone).

## Android

ARCore needs a camera, motion sensors and Google Play Services for AR. Run through this list on a real phone before a release that touches `WallScanner.android.kt`, `ArScanning.android.kt` or the measure flow, and again on the emulator's virtual scene.

### Setup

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

### Checklist

Do every item on the real phone and on the emulator, unless it says otherwise.

#### Camera permission

- [ ] First time: Wall size → **Measure with the camera** shows the system camera prompt over a black screen, not SceneView's own overlay.
- [ ] **Allow** (or **While using the app**): the camera feed appears and the prompt reads "Tap the wall's left edge".
- [ ] **Only this time**: the scan works; after the app is killed and reopened, Measure asks again.
- [ ] **Don't allow** once: back on Wall size, the red message says to tap Measure to allow it. There is no Open settings button.
- [ ] Tap Measure again: the system prompt comes back.
- [ ] **Don't allow** a second time: the message says camera access is off and an **Open settings** button appears.
- [ ] Tap Measure again: no prompt, straight back to Wall size with the same message and button.
- [ ] **Open settings** opens TrimLab's app info page. Turn on Camera, go back, tap Measure: the scanner opens without a prompt.
- [ ] Revoke the camera from settings while the scanner is open: the app restarts or returns to Wall size without crashing.

#### ARCore missing and out of date

Real phone only for the out-of-date case; uninstall works on both.

- [ ] Uninstall Google Play Services for AR (`adb uninstall com.google.ar.core`), then open Wall size: the Measure button still shows, since ARCore is installable.
- [ ] Tap Measure: Play's install prompt for ARCore appears. Install it and come back: the scan starts.
- [ ] Decline the install: back on Wall size with "This phone can't measure with AR", and no crash.
- [ ] Out of date: install an older ARCore APK with `adb install -r -d`, then tap Measure: the update prompt appears, and declining it behaves like declining the install.
- [ ] On a phone or emulator image that doesn't support ARCore at all, the Measure button is not shown.

#### Plane finding

- [ ] Move the phone slowly across the wall: within a few seconds the plane renderer's dots cover the wall.
- [ ] Point at the floor: it is found as well (horizontal and vertical finding).
- [ ] With only the floor found, the prompt asks for the wall's bottom corners on the floor, and the size still comes out within an inch.
- [ ] The whole camera picture is shown, with black bars where the screen is a different shape, both portrait and landscape.
- [ ] Cover the camera or turn the lights off: the prompt changes to the light message and back once it can see.
- [ ] Shake the phone: the prompt says to move more slowly.
- [ ] A plain white wall with nothing on it: the prompt asks for a part with some detail. Note how long finding takes.

#### Each tap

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

#### Openings

- [ ] **Add opening**: the prompt asks for the top left corner; **Add opening** goes away and **Done** is disabled until all four corners are in.
- [ ] A door: each corner drops a dot joined to the last, and the fourth closes the outline. The outline sits on the wall, not on the floor or the door's far side.
- [ ] A window: taps on the glass land on the wall's plane, not on what is behind it.
- [ ] A second opening can be added, and its outline doesn't join the first.
- [ ] **Undo** steps back a corner at a time, then out of the opening, then into the one before it.
- [ ] **Done**: the confirm screen lists each opening, a door where it reaches the floor and a window otherwise. Compare the size and place with a tape: within 1" is the target.
- [ ] Remove one on the confirm screen, then **Use**: only the others are on the wall.
- [ ] Scan the same door again and **Use**: it is replaced, not doubled.

#### Cancel

- [ ] **Cancel** at each step (no dots, some dots, all four) returns to Wall size with no error message and the size unchanged.
- [ ] System back in the scanner does the same.
- [ ] Home, then reopen the app while scanning: the scan resumes or restarts without a crash, and the dots don't float in the wrong place.
- [ ] Rotate the phone while scanning: no crash.

#### Losing its place

- [ ] Cover the camera after the first tap until tracking stops: the prompt says the scan may be off, **Done** and **Add opening** go away, and it stays that way once the camera can see again.
- [ ] **Start over** clears the dots and asks for the first tap again. **Cancel** leaves the size unchanged.
- [ ] A whole scan of a wall with plenty of detail, in good light, finishes without that prompt.

## iPhone

ARKit's world tracking only runs on a real iPhone; a simulator never shows the Measure button. Run through this list before a release that touches the Swift files in `iosApp/iosApp`, `ArScanning.ios.kt` or the measure flow.

### Setup

- An iPhone with Developer Mode on, paired with the Mac, and your personal team set as `TEAM_ID` in `iosApp/Configuration/Config.xcconfig`. Keep that change out of commits.
- Run the `iosApp` scheme on the phone from Xcode.
- The same kind of wall as for Android, with a door or a window in it, and a tape measure.

iOS asks for the camera once. To be asked again, delete the app, which also deletes the saved designs, and install it again.

### Checklist

#### Camera permission

- [ ] First time: Wall size → **Measure with the camera** shows the system camera prompt, with TrimLab's reason, over a black screen.
- [ ] **Allow**: the camera feed appears with ARKit's coaching animation.
- [ ] **Don't Allow**: back on Wall size, the message says camera access is off and an **Open settings** button appears straight away.
- [ ] Tap Measure again: no prompt, straight back to Wall size with the same message and button.
- [ ] **Open settings** lands on TrimLab's own page, not the front page of Settings. (The iOS 27.2 simulator stops at the front page.) Turn on Camera and come back: Measure opens the scanner.

#### Plane finding

- [ ] The coaching animation goes away once a wall is found, and white dots cover the wall and the floor.
- [ ] The prompt then asks for a step to the left and to the right. Taps do nothing until you have moved about a metre.
- [ ] Shake the phone: the prompt says to move more slowly.
- [ ] Cover the camera or point at a bare wall: the prompt asks for some detail and light, and goes back once it can see.

#### Each tap

- [ ] Left edge, right edge, floor line and ceiling line each drop a dot where you tapped, with a line between each pair, even past the part of the wall ARKit has covered.
- [ ] After the ceiling the prompt says to add doors and windows or tap Done, and **Add opening** and **Done** are enabled.
- [ ] Taps after the fourth do nothing until **Add opening** is tapped.
- [ ] Dots stay on the wall as the phone moves and when walking a step back.
- [ ] **Undo** after each step removes the last dot and brings back that step's prompt; Undo is disabled with no dots.
- [ ] **Done** opens the confirm screen. Compare the width and height with a tape measure: note both and the difference. Within 1" on a wall about 10 ft wide is the target.
- [ ] **Scan again** starts a fresh scan with no dots, and **Use** applies the size to the design.

#### Openings

- [ ] **Add opening**: the prompt asks for the top left corner; **Add opening** goes away and **Done** is disabled until all four corners are in.
- [ ] A door: each corner drops a dot joined to the last, and the fourth closes the outline.
- [ ] A window: taps on the glass land on the wall's plane, not on what is behind it.
- [ ] A second opening can be added, and its outline doesn't join the first.
- [ ] **Undo** steps back a corner at a time, then out of the opening, then into the one before it.
- [ ] Walk about with an opening half done: its dots move with the wall, and the prompt keeps its place.
- [ ] **Done**: the confirm screen lists each opening, a door where it reaches the floor and a window otherwise. Compare the size and place with a tape: within 1" is the target.
- [ ] Remove one on the confirm screen, then **Use**: only the others are on the wall.

#### Leaving and coming back

- [ ] **Cancel** at each step returns to Wall size with no error message and the size unchanged.
- [ ] Home, then reopen the app while scanning: the prompt asks for the part of the wall you scanned before, and the dots settle back in place.
- [ ] Rotate the phone while scanning: no crash, and the prompt and buttons stay clear of the notch and the home bar.
- [ ] VoiceOver reads the prompt and reaches every button.
- [ ] The screen doesn't dim while scanning.

## Recording a run

Note the phone or emulator, its Android or iOS version, on Android the ARCore version (Settings → Apps → Google Play Services for AR), the measured and tape-measured sizes, and anything that failed, in the pull request or release notes.
