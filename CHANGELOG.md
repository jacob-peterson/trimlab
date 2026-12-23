# Changelog

Notable changes to TrimLab, newest first.

## [0.2.0] - 2026-12-22

Measure the wall with your phone's camera, put doors, windows and outlets on
it, and keep as many designs as you like.

### Measure with the camera

- On phones with ARCore or ARKit, tap the wall's edges, floor and ceiling to
  get its width and height.
- Tap the corners of each door and window to place them too.
- Check and correct everything on a confirm screen before it is used. Phone AR
  can be off by a little, so check with a tape before you cut.
- **Measuring on Android is experimental.** On the one phone it was tried on, a
  Galaxy Z Fold3, tracking kept dropping out and a wall came out about 18"
  short. The scanner now asks you to start over when it notices the phone has
  lost its place, but always check the size with a tape.

### Doors, windows and outlets

- Add openings from the Add sheet, drag them into place and resize them, or
  type their size and position.
- Baseboard, chair rail and battens stop at openings, picture frames fit
  around them, and shiplap and bead board are cut and notched to fit.
- Casing around doors and windows, with mitered corners.
- Cut lists include the split runs, the casing and the notches.

### Colors

- A full color picker with a hex field.
- Name a color to save it on the device, and find the colors you used last
  first.
- A larger palette, sorted into groups.
- The cut list names every paint color in the design.

### Saved designs

- Every edit is saved, and the app opens where you left it.
- Name designs, switch between them, start new ones and delete old ones.
- Clear a design back to a bare wall, with undo.

### Also new

- An app icon and a splash screen.
- A quieter look with neutral surfaces and one accent color.
- Grips stay clear of the screen's edges and Android's back gesture.

## [0.1.0] - 2026-12-20

The first release: one wall, the trim you put on it, and a cut list. The
Android APK is attached below; the iOS app builds from source with Xcode.

### Design a wall

- Enter the wall's width and height in feet and inches with fractions, or in
  millimetres, on Tapeline's fraction keypad.
- Add baseboard, chair rail, crown, picture-frame wainscoting in one or two
  rows, board and batten, bead board and shiplap from a sheet of live previews.
- Pick baseboard, chair rail and crown from common stock sizes and profiles, or
  type a custom size.
- See the wall to scale, lit from above, with soft shadows under the trim,
  highlights that follow each profile, a floor, a ceiling line and paint sheen.
- Paint the wall and each trim layer, and the wall below the chair rail apart
  from above it.

### Drag it into shape

- Drag grips for the chair rail height, box count, margins, gaps, the split
  between rows, batten and bead spacing and board widths, with the value shown
  beside each grip.
- Grips snap to 1/16" or 1 mm, to a third of the wall's height, to centred and
  to equal margins and gaps, with a haptic tick on each guide.
- Tap any value to type it exactly, or drag its row sideways to scrub it.
- Undo and redo every change, and swipe a layer away with an undo snackbar.
- Warnings for trim that overlaps or no longer fits the wall.

### Cut list

- Every piece with its length and end cuts, picture-frame boxes as four
  mitered pieces measured on the long edge.
- The 8, 12 or 16 ft boards to buy, with the spares left over.

### Everywhere

- Android and iOS from one Compose Multiplatform codebase.
- Light and dark themes, a side panel in landscape, and grips that TalkBack
  and VoiceOver can adjust.
- An open-source licences screen in the menu.

[0.2.0]: https://github.com/jacob-peterson/trimlab/releases/tag/v0.2.0
[0.1.0]: https://github.com/jacob-peterson/trimlab/releases/tag/v0.1.0
