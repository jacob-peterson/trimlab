# TrimLab app plan

> This file is the source of truth for the TrimLab build plan and is updated by commit.

Dec 11, 2026 · Jacob Peterson

## Summary

TrimLab is a Kotlin Multiplatform app in one public repo, with its UI written once in Compose Multiplatform: the wall canvas, drag handles, trim picker and cut list are the same code on Android and iOS. Native code is kept for one job, running the depth model that tells what stands in front of the wall in a photo. Measuring with ARCore and ARKit shipped in v0.2.0 and was removed on Dec 22: a photo of the wall turned out to be the better direction.

Defaults chosen in this plan (each can be changed later):

- **Shared code:** one `shared` module holds the logic and the Compose UI, per JetBrains' current layout for apps that share UI on every platform. `androidApp` and `iosApp` are thin entry points.
- **UI:** Compose Multiplatform on both phones. The only Swift left starts the app, so the earlier Swift export question drops out; the classic framework export is enough.
- **Units:** one integer length type that is exact for both 1/64 inch and 1 mm, so cut lists never drift.
- **Order:** the trim canvas ships first as v0.1.0 at the end of week 9; openings follow in week 10, paint colours in week 11, AR measuring (since removed) in weeks 12 and 13, and saved designs from the end of week 13 into week 14, with v0.2.0 at the end of week 14; your wall in a photo follows in weeks 15 and 16 as v0.3.0.
- Tapeline: length input (an exact length type, a fraction parser, a field, a fraction keypad and a ruler) is its own Compose Multiplatform library in its own repo, github.com/jacob-peterson/tapeline, published to Maven Central under `io.github.jacob-peterson`.

## Product scope

Version 0.1 shows a single wall with trim on it, lets you drag the trim into the proportions you like, and hands you a cut list. Version 0.2 adds measuring the wall with your phone's camera, openings, a full colour picker with colours you name and save, and designs you name, save and switch between. Version 0.3 shows the design on a photo of your own wall.

**In 0.1**

- Enter a wall's width and height, in inches or millimetres, with fractions like 96 3/8", on Tapeline's fraction keypad.
- Add trim layers: baseboard, chair rail, crown, picture-frame wainscoting (boxes, in one row or stacked in as many rows as fit), board and batten, bead board, shiplap.
- See the wall drawn to scale and lit like a real room: soft shadows under the trim, light falling from above, highlights that follow each molding profile, a floor and ceiling line, and paint sheen. Pick wall and trim colours.
- Drag handles to change chair rail height, box count, margins, gaps, the split between stacked boxes, batten spacing and board widths. Handles snap to 1/16" or 1 mm and to named guides (one-third height, centred, equal gaps).
- Pick baseboard and crown sizes from the common stock sizes, or choose Custom and type any size.
- Read live numbers while dragging: the value under your finger, box size, spacing.
- Get a cut list per layer with miter angles, plus a buy list fitted to 8, 12 or 16 ft stock with a waste allowance.
- Undo and redo.
- Read the licence of every open-source library the app ships, from the menu.

**In 0.2: openings**

- Add windows, doors and outlets as rectangular openings that trim stops at or flows around. Type their size and position, or drag them.

Measuring with the camera also shipped in 0.2. It leaves the app in 0.3.

**In 0.2: paint colours**

- A full colour picker in a dialog, opened from Custom beside the swatches: a saturation and value square, a hue strip and a hex field, so any colour can be matched to a paint chip or a can.
- Name a colour in the picker to save it. Saved colours stay on the device and show as swatches everywhere a colour is picked, ahead of the basic palette; the name of the colour in use shows beside the label. Colours you have used come first, latest first, and that order stays on the device too; it updates the next time a picker opens, so swatches don't move while you try them. New trim, doors and windows start in the colour used last; outlets, which aren't painted, keep their own. Saving under a name that is already taken replaces it, and a long press on a saved colour opens it to rename or delete.
- Paint the wall and each trim layer separately, so baseboard, chair rail and boxes can each take their own colour.

**In 0.2: saved designs**

- Name a design, and it stays saved on the device as you edit it.
- See every saved design in a list, and tap one to switch to it.
- Start a new design with a button; the one you were on stays in the list.
- Clear a design with a button to get back to a bare wall of the same size, with undo to bring it back.

**In 0.3: your wall in a photo**

- Take or choose a photo of the wall and drag its four corners onto the wall's corners. The design is warped onto it in perspective, so you see your real room with the new trim.
- Trim goes behind what stands in front of the wall, like a couch: the phone finds it in the photo, and you paint in what it missed or rub out what it got wrong.
- The photo is where you design: a new design asks for a photo first, with five ready-made rooms to pick from instead, and trim is selected and dragged right on it.
- Two more panels: vertical slats with even gaps, and grid panels, which are battens and rails that make squares or rectangles.
- Wood finishes beside paint on every trim: natural oak, walnut and black-stained, with grain running the long way down each piece and no two neighbours quite the same shade. New slats start in oak. The cut list names the wood apart from the paint.
- Limewash and wallpaper as wall finishes beside paint, above and below a rail separately. Wallpaper comes in stripes, trellis, leaves, grasscloth, herringbone, scallops, polka dots, floral, damask and palm, in any wall color. The cut list counts the rolls, allowing for matching the pattern but not for doors and windows.
- Brick and stone as wall finishes: painted, whitewashed and red brick, stacked stone, fieldstone and limestone. Painted brick takes the wall color; the others keep their own. They are drawn from repeating pictures of 128" × 96", made by `java tools/masonry/Masonry.java shared/src/commonMain/composeResources/files/masonry`. The cut list gives the area without the openings.
- Fireplaces as openings, drawn as a brick firebox inside a border of any width in tile, brick or stone, and mantels as trim around them: a full surround with legs, header and shelf, or a floating beam. Other trim stops at the mantel. A mantel added to a wall without a fireplace brings one. Drag the shelf up and down; it snaps to 12" above the firebox, and anything lower is flagged.
- Doors, windows, doorways and fireplaces can run past either side of the wall, for one that is only partly in the photo. At least 3" stays on the wall, they snap flush with its edge, and the cut list still counts their casing or mantel whole. Outlets stay on the wall.
- Wooden floating shelves: any number of boards in a stack, in oak to begin with. Drag the stack anywhere on the wall, its end to change the width, and the lowest shelf to change the spacing. New shelves look for a spot clear of doors and windows, and the cut list counts the boards.
- Five rooms to design in without a photo of your own, each with its wall corners, wall size and furniture already marked. Picking one brings its wall size unless you set your own. The photos are free to use under the Unsplash and Pexels licenses, and the licences screen credits the photographers. The furniture masks were cut with the subject detection in macOS.
- Built-in cabinets: shelves over cabinets, cabinets alone or a bookcase, with Shaker doors and brass pulls. A new one goes in the widest free space: it fills one of 8 feet or less, and is 6 feet wide in the middle of a wider one, so two of them land on either side of a fireplace. They stop under the crown, and the baseboard and panels stop at them. Drag the whole piece, its side, its top or the countertop; widening it adds sections of the same size. The cut list covers the cases, face frames, shelves, countertop and door parts, but not the inside of the cabinets beyond a floor and a top, or hinges and pulls. The shelves can stay empty, be filled with books, or be styled with books, pottery, plants, small pictures and globes. The filling is only for show: it is different on every shelf, stays the same when the piece is moved, and never reaches the cut list.
- A TV and speakers: a TV from 43 to 98 inches, and a soundbar, a bookshelf pair or a pair of towers. A new TV hangs at eye level in the widest free space, or above the mantel or low cabinets, and new speakers gather around it. Drag them anywhere (towers stay on the floor); the side of the TV changes its size, the side of a pair spreads it apart. They hang in front of the trim, so nothing is cut around them, and they stay out of the cut list and the paint list. A TV can have a wooden frame. Moving the TV leaves the speakers where they are.
- Wall art, mirrors, sconces and vases: framed pictures (abstract, landscape, botanical, arches) and, as a separate item, arched, round or rectangular mirrors, each alone or in a pair, a row of three or a grid; shaded, globe, slim-bar and dome sconces, lit, as a pair or one; and round, urn, bottle and cylinder vases, empty or with branches, olive or pampas. New art hangs with its middle 60" up or just above the mantel, a mirror rests on the mantel, sconces go either side of the art or TV, and a vase finds the mantel, a cabinet, a shelf or the floor. A dragged vase snaps onto those. Like the TV, they cut nothing and stay out of the cut list and the paint list.
- Styles: eleven finished walls at the top of the Add screen, each previewed on your own wall or photo, from modern farmhouse to moody library. One tap sets the wall color and finish, trim sized to the ceiling height, and a fireplace, shelves, cabinets, a TV, art, sconces and vases where they fit. A style replaces the trim but works around your doors, windows and fireplace, leaves out what has no room, and undoes in one step. Trying another style takes away the fireplace the last one added.
- A design always has a photo: the photo layer can be changed but not hidden or deleted. An older design with trim and no photo opens in the bright studio.

**Later**

- Several walls in a room, with inside and outside corners.
- Non-rectangular walls, after openings: sloped ceilings, stair walls and gables. A region gets a slanted edge, box and batten spacing follows the slope, and cut lists gain angled cuts beside 45° miters.
- PDF or image export.

## Tech stack and versions

Start on the newest stable toolchain and let Renovate keep it current. Versions below were checked on December 11, 2026; pin them in `gradle/libs.versions.toml`.

| Piece | Choice | Why |
| --- | --- | --- |
| Kotlin | 2.5.0 (stable, Dec 2, 2026) | Latest; Compose Multiplatform always supports the newest Kotlin |
| Compose Multiplatform | 1.13.0, with the Compose Compiler plugin at the Kotlin version | One UI for both phones; stable on iOS since May 2025 |
| Android Gradle plugin | 9.5.x (Oct 2026), Gradle 9.6+, JDK 17 | AGP 9 requires the app entry point in its own module |
| Shared module plugins | `kotlinMultiplatform`, `com.android.kotlin.multiplatform.library`, `composeMultiplatform`, `composeCompiler` | JetBrains' setup for a shared UI module under AGP 9 |
| Shared targets | `androidLibrary`, `iosArm64`, `iosSimulatorArm64`, `jvm` | `jvm` gives fast tests on Linux CI and a desktop window for Compose Hot Reload while you build the canvas |
| Shared libraries | kotlinx.coroutines, kotlinx.serialization, AndroidX lifecycle ViewModel (multiplatform), Material 3 | State, saved designs, screens |
| Storage | Room 3 (`androidx.room3`) with the bundled SQLite driver, through KSP | Designs are rows holding a versioned JSON document, so saved designs are a list query and the trim model can change without table migrations |
| Depth model | Depth Anything V2 Small: Core ML on iPhone, ONNX Runtime 1.23.2 on Android | Finds what stands in front of the wall, on the phone. ONNX Runtime stays at 1.23.2, because from 1.29 on its Android library sends telemetry and asks for the internet permission |
| Platform minimums | Android 8.0 (API 26); iOS 17 | Old enough for nearly every phone in use |
| iOS interop | Classic framework (`embedAndSignAppleFrameworkForXcode`) | Swift only starts the app, so Swift export brings little |
| Quality | ktlint (Spotless), detekt, SwiftLint, Kover for coverage | Consistent style and measured test coverage in CI |
| Library publishing | com.vanniktech.maven.publish 0.37.0 to the Sonatype Central Portal, built-in ABI validation, Dokka | Signed, checked releases of Tapeline from its own repo's CI |

## Repo layout and modules

One shared module holds the logic and the UI, with two thin app entry points, matching JetBrains' recommended structure when every platform shares its UI. Packages inside `shared` keep the layers apart; split out a `sharedLogic` module later only if build times call for it.

```text
trimlab/
├── settings.gradle.kts            include(":shared", ":androidApp"), includeBuild("../tapeline") when present
├── gradle/libs.versions.toml      tapeline version, used once 0.1.0 is on Maven Central
├── shared/                        KMP + Compose Multiplatform, iOS framework "Shared"
│   └── src/
│       ├── commonMain/kotlin/io/github/jacobpeterson/trimlab/
│       │   ├── model/     Wall, TrimLayer, TrimSpec types (Length comes from Tapeline)
│       │   ├── layout/    layout engine per trim type
│       │   ├── scene/     display list, Viewport, handles, snapping
│       │   ├── cutlist/   cut list and stock fitting
│       │   ├── editor/    WallEditor, undo
│       │   └── ui/        App, WallEditorViewModel, WallCanvas, trim picker, cut list screen
│       ├── androidMain/   photo picking and sharing, the depth model on ONNX Runtime
│       ├── iosMain/       MainViewController, photo picking and sharing, the depth model on Core ML
│       └── jvmMain/       desktop window for Hot Reload while building the canvas
├── androidApp/                    MainActivity: setContent { App() }
├── iosApp/                        Xcode project: Swift app entry and the Core ML model
├── docs/                          screenshots, diagrams
└── .github/workflows/             ci.yml, release.yml
```

The dependency rule is one-way: `tapeline-core` ← `model` ← `layout` ← `scene` and `cutlist` ← `editor` ← `ui`, and only `ui` uses `tapeline-compose`.

```mermaid
flowchart TB
  subgraph apps[Thin app entry points]
    androidApp["androidApp<br/>MainActivity"]
    iosApp["iosApp<br/>Swift entry"]
  end
  subgraph shared[shared: Compose Multiplatform]
    ui --> editor
    editor --> scene
    editor --> cutlist
    scene --> layout
    cutlist --> layout
    layout --> model
  end
  androidApp --> ui
  iosApp --> ui
  model --> core[tapeline-core]
  ui --> compose[tapeline-compose]
```

Everything you see is shared Compose; the only platform code takes and shares photos and runs the depth model.

## Shared domain model

A design is a wall plus an ordered list of trim layers, and every length is one exact integer type.

**Length.** It comes from `tapeline-core` (see Tapeline below), so TrimLab uses the same type the library publishes. It is a value class over a `Long` count of ticks, where 1 inch is 8,128 ticks. That makes 1/64 inch exactly 127 ticks and 1 mm exactly 320 ticks, so imperial and metric values add and divide with no floating-point drift. Floats appear only at the screen edge. Tapeline also parses and formats it: `96 3/8"`, `8' 2"`, `2445 mm`, with rounding to the user's chosen precision.

```kotlin
import io.github.jacobpeterson.tapeline.Length  // from tapeline-core: 8,128 ticks per inch, 320 per mm

data class Wall(val width: Length, val height: Length)

data class WallDesign(
    val wall: Wall,
    val layers: List<TrimLayer>,
    val units: UnitSystem, // IMPERIAL or METRIC, display only
)

data class TrimLayer(val id: LayerId, val spec: TrimSpec, val finish: Finish)  // Finish.Painted(color, sheen) or a Wood

sealed interface TrimSpec {
    val standards: List<Standard> get() = emptyList()  // the same for every spec of a type, so not part of equals

    data class Baseboard(val height: Length, val profile: Profile) : TrimSpec
    data class ChairRail(val centerHeight: Length, val railHeight: Length, val profile: Profile) : TrimSpec
    data class Crown(val drop: Length, val profile: Profile) : TrimSpec
    data class PictureFrame(
        val boxCount: Int, val sideMargin: Length, val gap: Length,
        val topMargin: Length, val bottomMargin: Length,
        val moldingWidth: Length, val region: Region, // below chair rail, above, or full
        val upperRowHeights: List<Length>, // rows stacked over the bottom one, bottom up; empty for one row
        val offsets: FrameOffsets, // a sideways shift, and how far each wall end and the edges beside openings are pulled in
        val wideColumn: WideColumn?, // one column with its own width
    ) : TrimSpec
    data class BoardAndBatten(
        val battenWidth: Length, val targetSpacing: Length,
        val topRailHeight: Length, val capHeight: Length,
        val top: Length?, // used without a chair rail; null fills the wall
    ) : TrimSpec
    data class Shiplap(val boardFace: Length, val gap: Length, val balance: Balance) : TrimSpec
}

sealed interface Standard {
    val measurement: Measurement  // which value it sets, such as RAIL_CENTER_HEIGHT
    fun valueOn(wall: Wall): Length

    data class WallHeightFraction(
        override val measurement: Measurement, val numerator: Int, val denominator: Int,
    ) : Standard

    data class StockSizes(
        override val measurement: Measurement, val sizes: List<Length>, val default: Length,
    ) : Standard  // valueOn(wall) is the default
}
```

Notes on the model:

- **Regions, not absolute positions.** Wainscoting and board and batten fill a region bounded by the floor, the baseboard top, the chair rail or the ceiling. Moving the chair rail then reflows the boxes below it with no extra code.
- **Standards are design conventions, not limits.** Each trim type lists the rules of thumb for its measurements, like a chair rail centred 1/3 of the way up the wall. A standard gives a new layer its default value and becomes a magnet on that measurement's handle, so each rule is written once. Stock sizes are a standard too: they give a selector its options instead of giving a handle its magnets. Validation never enforces one.
- **Profiles are a small enum** (colonial, craftsman, flat, rounded, beveled, cove, listed most common first) that only changes shading. Each profile has a simple cross-section for each kind of molding, a few points across its face, and its highlight and shadow bands come from that shape.
- **Validation returns problems, not exceptions:** a box narrower than its molding, battens that no longer fit, a rail above the wall. The UI shows them as warnings on the scene.

## Shared layout math and cut lists

The layout engine is a pure function from `WallDesign` to a `Layout` of placed pieces, which makes it the easiest part to test.

**Per trim type**

- **Baseboard, chair rail, crown:** one horizontal run each at a fixed height. Chair rail defaults to 1/3 of wall height, a common rule, and its handle snaps there. Both come from the chair rail's one standard. Baseboard comes in 3 1/4", 4 1/4", 5 1/4" and 7 1/4" stock and defaults to 4 1/4", the size most often recommended for an 8' ceiling. The 7% of ceiling height rule often quoted gives baseboard taller than most rooms use, so it is not the default. Taller ceilings call for taller baseboard, and the default can step up with the wall's height once there are reliable sizes for 9' and 10' ceilings. Metric stock sizes for both still need research.
- **Crown stock sizes** (researched Dec 18): crown runs down from the ceiling, and its drop on the wall is its one measurement. Retail crown is listed in 2 1/4", 3 1/4", 3 5/8", 4 1/4", 4 5/8", 5 1/4", 6 5/8" and 7 1/4" sizes. Sizing guides agree on roughly 2 1/2" to 6" for an 8' ceiling, 3" to 7 1/2" for 9' and 3 1/2" to 8" for 10', so the default is 3 5/8", inside the 8' range and the most common size on the shelf. Listings don't agree on what the size measures: most give the face width, some the height on the wall, and the drop of a given face width depends on its spring angle (usually 52/38 or 45). TrimLab treats the stock size as the drop until real profiles arrive, so when a listing gives the face width, the drawn crown is taller than the real one: by about 15% for a 52/38 crown and 40% for a 45° one. Like baseboard, the default can step up with the wall's height later.
- **Picture-frame boxes:** with region width W, box count n, side margin m and gap g, each box is (W − 2m − (n − 1)g) / n wide. Box height is the region height minus top and bottom margins. Defaults: m = g, so spacing looks even. Rows stack boxes over each other, split by the same gap g: each row above the bottom one keeps its own height and the bottom row takes what is left. When the region changes height, for example when a chair rail is added or moved, the rows scale to keep their proportions. A new row count starts with equal upper rows and a bottom row twice as tall, and a row is never shorter than three molding widths, which caps the count. One column can have its own width: the others share what is left, and it never leaves them less than three molding widths. Columns are counted from the left, across doors too, and resizing the wall keeps them in proportion. A shift moves every box sideways without changing its size, as far as the side margins allow. The width and height of the whole group can be set too, from the keypad or by dragging any of its corners, with the opposite corner staying put. The corners sit on the outermost boxes, a box over a door included: that one moves only the wall end, and a corner beside a door moves only the edges beside openings.
- **Board and batten:** battens sit at both ends, and the count is chosen so the actual spacing is as close as possible to the target. Spacing = (W − n·b) / (n − 1) for n battens of width b. Dragging the spacing handle changes the target, and the engine picks a new n.
- **Bead board:** narrow vertical boards across the region, each with beads at an even spacing, and a cap rail along the top. The spacing is spread across the region like batten spacing, so the beads at both ends match.
- **Vertical slats:** narrow strips from end to end with the wall showing between them. The count is the one whose gap is nearest the target, like battens, and each space beside, above and below an opening is laid out on its own, so a slat always sits against the casing.
- **Grid panels:** rails run right across at even heights, and battens are cut to fit between them. Columns and rows each have their own target spacing, and the row grip snaps to the column spacing to make squares. Rows are set out once for the whole panel, so they line up on both sides of an opening.
- **Shiplap:** rows of board face plus gap up the region. `Balance` decides where the ripped board goes (top, bottom, or split evenly) so you never get a sliver under 1/2 of a board.

**Remainders.** Integer ticks divide unevenly, so the engine spreads leftover ticks one per piece from the centre outwards. Totals always add up to the wall width exactly, and a test asserts it for every trim type.

**Cut list.** Each piece becomes a cut: length, quantity, and end cuts (square, 45° miter, or cope for inside corners later). Picture-frame boxes need four mitered pieces each, measured on the long edge.

**Buy list.** Cuts are packed into stock lengths with first-fit decreasing, plus a saw kerf (1/8" default) and a waste allowance (10% default). Output: "3 × 8 ft chair rail, 6 × 8 ft panel molding", with leftover offcuts listed so you can see the waste.

## Drawing the wall and drag-to-resize

One `WallCanvas` composable draws the wall and handles the drags on both phones, so you build and test the hardest screen once.

**The scene.** `SceneBuilder` turns a `Layout` into a display list in wall units: `Fill` rectangles for wall and boards, `Bevel` bands (a light edge, a dark edge and a mid fill) that make molding look raised, `Line` for gaps and reveals, `Label` for dimensions, and `Handle` entries. A `Viewport` fits the wall into the canvas with padding and converts between wall ticks and screen pixels both ways. Keeping the scene separate from the composable means the drawing logic is unit-tested without any UI.

**Light.** The wall is lit from above: a soft gradient down the wall, a soft shadow below each run and inside each box, and highlight bands that follow the molding profile. A floor strip and a ceiling line give the wall a room around it, and paint sheen (flat to semi-gloss) changes how strong the highlights are. It is still a flat, front-on drawing, so every length stays exact and draggable.

**Handles.** Each handle has an id, an axis, the length it controls, its allowed range and its snap rules. Examples: chair rail height (vertical), box count (adds or removes a box when dragged past half a box width), side margin and gap (horizontal), the split between each pair of stacked rows (vertical), picture-frame top and bottom margins, a grip on each corner of the frames and one that moves them up, down and sideways, the edge of a wide column, batten spacing, shiplap board face, and the wall's own width and height (its right and top edges). Wall art, TVs, speakers, sconces and vases have a grip on each corner, which leaves the opposite corner where it is, and one move grip outside the border. On a small item the corner grips spread apart so they never overlap.

**Drag first.** Every length can be changed without the keypad, and it is obvious how. Design choices are dragged on the wall, the wall's width and height included. Sizes that are bought in standard sizes, like baseboard and crown stock, a 1×3 batten or a 1/8" shiplap gap, are chips. A chip or a drag sends `EditorAction.SetMeasurement(layer, measurement, value)`, one action for any measurement of any layer. The keypad is only for typing an exact length you measured, and you reach it by tapping a value. Baseboard height and crown drop change by an inch or two, about 3 dp on an 8' wall drawn on a phone, so selecting one zooms the canvas to that end of the wall, where an inch is about 20 dp; pinch-to-zoom works anywhere. The selected layer shows its grips, each with a value pill beside it, so you can see what drags and what it controls.

**The design screen.** The canvas fills the screen under a top app bar with undo, redo and a menu (wall size, cut list, units). The layers live in a bottom sheet under the canvas, which pulls to three heights: one row beside the Add button, half the screen, or nearly all of it. Closed, it lists each layer with a colour swatch and a one-line summary like `36" · 1/3 height`. Tapping a layer selects it and expands its settings in place: Size chips, Layout values that scrub when dragged sideways and have − and + steppers, and segmented buttons for region and balance. Swiping a layer deletes it, with an undo snackbar. One Add button opens a sheet of trim cards, runs and panels, each drawn by `WallCanvas`. The keypad opens as a sheet with the wall still visible above it, so the design updates while you type. In landscape the panel sits beside the wall instead of below it, with the wall filling the rest of the width, so a phone turned sideways or a tablet shows the whole wall and its settings at once; the keypad and the Add trim sheet open in that side panel.

**Snapping.** `snap(raw, rules)` tries magnets first and then the grid. Magnets are named guides within a 12 dp pull radius, from two sources. A trim's standards for the handle's measurement give guides like 1/3 and 1/2 of wall height and a golden-ratio box shape. The wall's geometry and the other layers give 16" stud marks, centred, and equal margin and gap. A guide records where it came from, so the canvas can name it. The golden-ratio box depends on the box's width, so that standard will need more to go on than the wall. The grid is 1/16" or 1 mm, coarser while you drag fast. The result says which guide won, so the canvas draws the guide line and fires one haptic tick on entry.

**Canvas and gestures.** A Compose `Canvas` draws the display list with `drawRect`, `drawLine` and `drawText` (`TextMeasurer`). A `pointerInput` block with `awaitEachGesture` hit-tests handles with a 48 dp touch target and sends `EditorAction.DragTo(handleId, value, pull)` with the value from `viewport.toWall(position)`. Haptics use `LocalHapticFeedback`, which maps to the native haptic engine on each phone.

**While dragging.** Only the dragged value changes per frame and the full layout recomputes, which is cheap for one wall. A dimension bubble follows the finger with the live value and guide name, like "34 1/2" · 1/3 height".

**Platform feel.** Shared UI should still feel at home on iOS: use the Compose Multiplatform iOS defaults for scrolling and text, respect safe areas with `WindowInsets`, and use a Cupertino-style back gesture. Check each screen on a real iPhone at the end of every phase.

**Accessibility.** Every handle is also an adjustable control through `Modifier.semantics` with a `progressBarRangeInfo` and custom actions, so TalkBack and VoiceOver can step it by the snap step and read its label and value.

## Shared state

One `WallEditor` owns the design and exposes a single `StateFlow<EditorState>`. The shared UI sends `EditorAction`s to `WallEditorViewModel.onAction`, which calls the editor, and renders whatever state comes back.

```kotlin
class WallEditor(initial: WallDesign, private val sceneBuilder: SceneBuilder = SceneBuilder()) {
    val state: StateFlow<EditorState>

    fun select(layer: LayerId?)
    fun addLayer(spec: TrimSpec)
    fun beginDrag(handle: HandleId)
    fun dragTo(handle: HandleId, value: Length, pull: Length)
    fun endDrag()
    fun setWall(width: Length, height: Length)
    fun setMeasurement(layer: LayerId, measurement: Measurement, value: Length)
    fun undo(); fun redo()
}

data class EditorState(
    val design: WallDesign,
    val scene: Scene,          // display list + handles
    val cutList: CutList,
    val problems: List<Problem>,
    val activeGuide: Guide?,   // for guide lines and haptics
    val canUndo: Boolean, val canRedo: Boolean,
)
```

- **ViewModel:** a shared `WallEditorViewModel` in the `ui` module's `commonMain` uses the multiplatform AndroidX lifecycle library, so `viewModelScope` and `collectAsStateWithLifecycle()` work the same on both phones. It keeps the editor private and is the screen's one entry point: composables take `EditorState` and an `onAction` callback, never the editor. Living in `ui` keeps `editor` pure Kotlin.
- **Undo** records one entry per finished drag or edit, including an applied measurement, not one per frame.
- **No Swift bridge for state.** Swift never reads the editor, so there is no `StateFlow` to expose to Swift and no Swift export or KMP-NativeCoroutines to set up.

## Tapeline: the measurement library

TrimLab's length input is a separate Compose Multiplatform library, Tapeline, with its own repo and its own releases on Maven Central. It covers an exact length type, a parser and formatter for input like `8' 3 5/8"` or `99.625"`, a measurement field, a fraction keypad and an optional ruler picker. TrimLab depends on it by its Maven coordinates, the same way any other app would.

Nothing like it exists for Compose yet. [Measured](https://github.com/nacular/measured) does multiplatform unit math but has no fraction parsing or UI. [MiSikora's Ruler](https://central.sonatype.com/artifact/io.mehow.ruler/android) is Android only, with its last release about six years ago. Ruler-picker views on Android are XML and pick whole numbers only.

### Where it lives

Tapeline has its own public repo, github.com/jacob-peterson/tapeline, so anyone can use it without it being tied to an app. That repo has its own README, licence, CI, samples, changelog and release workflow. TrimLab is one project that depends on it, and its README links to Tapeline as a library it uses.

```text
tapeline/                       github.com/jacob-peterson/tapeline
├── settings.gradle.kts         include(":core", ":compose", ":sample")
├── gradle/libs.versions.toml
├── gradle.properties           GROUP, VERSION_NAME and POM_* values for publishing
├── core/                       tapeline-core: Length, Precision, parser, formatter
├── compose/                    tapeline-compose: MeasurementField, FractionKeypad, RulerPicker
├── sample/                     desktop and web demo, not published
├── .github/workflows/          ci.yml, release.yml
├── CHANGELOG.md
├── LICENSE
└── README.md
```

TrimLab's `shared/build.gradle.kts` declares `implementation("io.github.jacob-peterson:tapeline-compose:<version>")`, exactly as an outside project would.

**Building both before the first release.** Until Tapeline 0.1.0 is on Maven Central, TrimLab builds against a checkout of the tapeline repo in a sibling folder. TrimLab's `settings.gradle.kts` runs `includeBuild("../tapeline")` when that folder exists, and Gradle swaps the `tapeline-core` and `tapeline-compose` coordinates for the local projects, so a change in Tapeline shows up in the app with no publishing. TrimLab's CI checks out `jacob-peterson/tapeline` beside trimlab, so both repos build together on every push.

From week 9, TrimLab uses the published version from Maven Central, and CI drops the second checkout. The `includeBuild` stays, behind a `tapeline.local=true` Gradle property, for weeks when you change both at once.

I picked the composite build over snapshots or `mavenLocal`. Snapshots would need your Central Portal account and signing key working by day 6, and every Tapeline change would need a publish before TrimLab saw it. `mavenLocal` doesn't exist on a fresh CI runner.

### Modules and targets

| Artifact | Contents | Depends on | Targets |
| --- | --- | --- | --- |
| `tapeline-core` | Length, Precision, LengthParser, formatter, spoken descriptions | Nothing beyond the Kotlin standard library | Android, iosArm64, iosSimulatorArm64, macosArm64, JVM, JS, Wasm |
| `tapeline-compose` | MeasurementField, FractionKeypad, RulerPicker | Core, Compose foundation, Material 3 | Android, iosArm64, iosSimulatorArm64, JVM desktop, Wasm |

The group id is `io.github.jacob-peterson`, your exact GitHub username, which the Central Portal verifies automatically when you sign in with GitHub. Hyphens are allowed in a group id but not in a Kotlin package, so the package is `io.github.jacobpeterson.tapeline`.

Core is pure Kotlin, so the extra targets cost only test time. The Compose module's Wasm target powers a live web demo; Compose for web has been in Beta since Compose Multiplatform 1.9.

Both modules use explicit API mode, so every public declaration states its visibility and carries KDoc. The Kotlin Gradle plugin's built-in ABI validation (`abiValidation()`) keeps a checked-in dump of the public API, and `checkKotlinAbi` fails CI on an accidental breaking change.

### Public API sketch

Core, in `io.github.jacobpeterson.tapeline` (some `public` modifiers trimmed for space):

```kotlin
@JvmInline public value class Length(public val ticks: Long) : Comparable<Length> {
    public operator fun plus(other: Length): Length
    public operator fun minus(other: Length): Length
    public operator fun times(n: Int): Length
    public operator fun div(n: Int): Length
    public fun roundTo(precision: Precision, rounding: Rounding = Rounding.Nearest): Length

    public companion object {
        public const val TICKS_PER_INCH: Long = 8_128L   // 1/64" = 127 ticks
        public const val TICKS_PER_MM: Long = 320L       // 1 mm exact too
        public val Zero: Length
        public fun inches(whole: Long, numerator: Long = 0, denominator: Long = 1): Length
        public fun feetAndInches(feet: Long, inches: Long = 0, numerator: Long = 0, denominator: Long = 1): Length
        public fun millimetres(mm: Long): Length
    }
}

public sealed interface Precision {
    data class Fraction(val denominator: Int) : Precision  // 2, 4, 8, 16, 32 or 64
    data class Millimetres(val step: Int) : Precision      // 1 = nearest millimetre
    companion object { val Sixteenth: Precision; val Millimetre: Precision }
}

public enum class Rounding { Nearest, Down, Up }  // Nearest rounds ties up

public data class MeasurementFormat(
    val system: UnitSystem = UnitSystem.Imperial,                    // or Metric
    val imperialStyle: ImperialStyle = ImperialStyle.FeetAndInches,  // or Inches, DecimalInches
    val metricUnit: MetricUnit = MetricUnit.Millimetres,             // or Centimetres, Metres
    val precision: Precision = Precision.Sixteenth,
    val fractionJoiner: FractionJoiner = FractionJoiner.Space,       // 3 5/8" or 3-5/8"
    val marks: Marks = Marks.Ascii,                                  // ' and " or prime marks
)

public object LengthParser {
    public fun parse(text: String, options: ParseOptions = ParseOptions()): ParseResult
}

public data class ParseOptions(
    val bareNumberUnit: LengthUnit = LengthUnit.Inches,  // what a plain "96" means
    val precision: Precision = Precision.Sixteenth,
    val allowNegative: Boolean = false,
    val max: Length = Length.feetAndInches(1_000),
)

public sealed interface ParseResult {
    data class Valid(val length: Length, val wasRounded: Boolean) : ParseResult
    data class Invalid(val error: ParseError, val index: Int) : ParseResult  // index of the bad character
}

public fun Length.format(format: MeasurementFormat = MeasurementFormat()): String
public fun Length.spoken(format: MeasurementFormat = MeasurementFormat()): String  // "8 feet 3 and 5 eighths inches"
```

This `Length` is the type the shared domain model uses, so TrimLab has no `units` package of its own.

Compose, in `io.github.jacobpeterson.tapeline.compose`:

```kotlin
@Stable public class MeasurementFieldState {
    val text: TextFieldState
    val value: Length?                    // last valid entry, rounded to the precision
    val error: ParseResult.Invalid?
    val wasRounded: Boolean
    var format: MeasurementFormat
    fun setValue(length: Length?)
    fun commit()                          // rewrites the text in canonical form
}

@Composable public fun rememberMeasurementFieldState(
    initial: Length? = null,
    format: MeasurementFormat = MeasurementFormat(),
): MeasurementFieldState

@Composable public fun MeasurementField(
    state: MeasurementFieldState,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    useKeypad: Boolean = true,            // false = system keyboard
    onCommit: (Length) -> Unit = {},
)

@Composable public fun FractionKeypad(
    state: MeasurementFieldState,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
)

@Composable public fun RulerPicker(
    value: Length,
    onValueChange: (Length) -> Unit,
    range: ClosedRange<Length>,
    modifier: Modifier = Modifier,
    format: MeasurementFormat = MeasurementFormat(),
)
```

### Parsing rules

The parser reads everything a person might type on a job site, rounds to the chosen precision, and points at the exact character when it can't.

| Input | Result at 1/16" | Rule |
| --- | --- | --- |
| `8' 3 5/8"` | 8' 3 5/8" | Feet, then inches with a fraction after a space |
| `8'3-5/8"` | 8' 3 5/8" | Hyphen between whole and fraction, spaces optional |
| `99.625"` | 8' 3 5/8" | Decimal inches |
| `99 5/8` | 8' 3 5/8" | A bare number means inches (`bareNumberUnit`) |
| `8 ft 3 in`, `8′ 3″` | 8' 3" | Unit words, curly quotes and prime marks |
| `8.5'` | 8' 6" | Decimal feet |
| `8' 14"` | 9' 2" | Inches of 12 or more carry into feet |
| `13/8"` | 1 5/8" | Improper fractions reduce |
| `3 21/32"` | 3 11/16" | Rounds to the nearest 1/16, ties up; the field shows ≈ |
| `2445 mm`, `244.5 cm`, `2,445 m` | 2445 mm | Metric; there are no thousands separators, so a comma is a decimal point |
| `5/0"` | Error at index 2 | Zero denominator |
| `8' 2 mm` | Error at index 5 | Imperial and metric mixed in one entry |
| `-3"` | Error at index 0 | Negative, unless `allowNegative` |
| `8 3` | Error at index 2 | Two bare numbers with no fraction bar |

Formatting rules:

- Fractions reduce: 10/16 prints as 5/8.
- Rounding carries up: 11 31/32" at 1/16 prints as 1' 0", never 11 16/16".
- Zero parts drop: 96" prints as 8', and anything under a foot prints in inches only.
- Decimal inches print up to three places with trailing zeros trimmed, like 99.625".
- Metric prints whole millimetres by default, one decimal in centimetres and three in metres.
- Digits come from integer math, never `Double.toString`, so JVM, JS, Wasm and iOS print the same text.
- Any value already on the precision grid survives a round trip: parsing its formatted text gives it back exactly.

### Test plan

- **Parser:** about 100 table-driven cases covering every row above, each unit spelling, odd whitespace, and the error index for each failure.
- **Formatter:** carries at the fraction, inch and foot boundaries, zero handling, each imperial style and each metric unit.
- **Exhaustive round trip:** every 1/64" from 0 to 20 ft (15,361 values) in each imperial style, and every millimetre to 6 m.
- **Seeded random checks:** rounding lands within half a step, rounding twice equals rounding once, and arithmetic never drifts.
- **Every target:** these live in core's `commonTest` and run on JVM, JS, Wasm and the iOS simulator.
- **Compose:** `runComposeUiTest` for keypad entry, commit on focus loss, error display and the ruler settling on a step; Roborazzi screenshots of each component in light and dark.
- **Public API:** `checkKotlinAbi` on both artifacts in every CI run.

### Field, keypad and ruler

**MeasurementField.** A text field over `TextFieldState` that parses as you type. A rounded entry shows a small "≈ 3 11/16"" hint, and an invalid one keeps your text and underlines from the error index. On Done or focus loss it rewrites the text in canonical form and calls `onCommit`. With the keypad in use it sets `showKeyboardOnFocus = false`, so the phone's keyboard stays down while a hardware keyboard still types. It reads its value aloud with `spoken()`.

**FractionKeypad.** Digit keys plus foot (`'`), inch (`"`), space, backspace and Done. Under them sits a row of fraction keys for the current precision: eighths up front, with sixteenths in a scrolling row at 1/16. Tapping 5/8 after a 3 inserts " 5/8", so `8' 3 5/8"` takes five taps. A ft-in or mm toggle swaps the fraction row for metric keys and reformats the field. Every key has a spoken label such as "five eighths".

**RulerPicker (optional).** A horizontal tape drawn on a Compose `Canvas`, with the tallest ticks at inches and shorter ones at halves, quarters, eighths and sixteenths (centimetres and millimetres in metric). A drag flings and settles on the nearest precision step, with a haptic tick on each whole inch. Range semantics let TalkBack and VoiceOver step it.

### Where TrimLab uses it

- **Days 6 and 7:** core's `Length`, parser and formatter take the place of the planned `units` package.
- **Weeks 3 and 4:** the wall setup screen's width and height use `MeasurementField` and `FractionKeypad`. Live dimension bubbles and handle labels use `format()` and `spoken()`, and tapping a dimension lets you type an exact value. The baseboard's size selector uses the same field for its Custom option.
- **Ruler picker:** chair rail height in the trim sheet, if it earns its place there.

## Publishing Tapeline

Tapeline 0.1.0 goes to Maven Central in week 9, alongside TrimLab v0.1.0, once you give the go-ahead. Releases come from a tag-triggered workflow in the tapeline repo, with signed artifacts.

- **Plugin:** `com.vanniktech.maven.publish` 0.37.0, which publishes to the Sonatype Central Portal and handles POMs, sources and javadoc jars for every Kotlin Multiplatform target.
- **Coordinates:** `io.github.jacob-peterson:tapeline-core` and `io.github.jacob-peterson:tapeline-compose`, from `GROUP`, `VERSION_NAME` and `POM_*` values in the tapeline repo's `gradle.properties`. The POM names the tapeline repo, the licence, you as developer, and the SCM URL.
- **Credentials:** a Central Portal user token, passed to Gradle as `ORG_GRADLE_PROJECT_mavenCentralUsername` and `ORG_GRADLE_PROJECT_mavenCentralPassword` from GitHub secrets.
- **Signing:** an in-memory GPG key, passed as `ORG_GRADLE_PROJECT_signingInMemoryKey` and `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword`, with `signAllPublications()`.
- **Versioning:** its own semantic versions, independent of TrimLab, starting at 0.1.0. Minor versions may break the API until 1.0. Tags in the tapeline repo look like `v0.1.0`. `CHANGELOG.md` follows Keep a Changelog.
- **Release workflow:** `.github/workflows/release.yml` in the tapeline repo runs on `v*` tags on one macOS runner. It runs `check`, then `publishAndReleaseToMavenCentral`, then creates a GitHub release from the changelog section. One host builds every target, because Maven Central rejects a second upload of the same files and the iOS klibs are simplest to build on a Mac.
- **Every push:** Tapeline's own `ci.yml` runs `check` on Linux (JVM, JS and Wasm tests, ABI check) and its iOS simulator tests on macOS.
- **Dry run:** on day 63, a signed `publishToMavenLocal` confirms the POM, signatures and file list before anything reaches Maven Central.
- **Docs site:** after each successful release, a Pages workflow on main builds the Dokka API docs and the web sample and deploys both to GitHub Pages, since the github-pages environment accepts deploys from main only.

A version published to Maven Central can't be changed or deleted, so the first tag waits for your word.

### README and sample

Tapeline's README should sell it in one screen, because most people find a library from a search result.

- **Top:** one line on what it does, a GIF of typing `8' 3 5/8"` on the keypad and dragging the ruler, then Maven Central, CI and platform badges.
- **Install:** the Gradle dependency line for a Compose Multiplatform project.
- **Quick start:** a dozen lines placing a `MeasurementField` with its keypad, and a two-line parse and format example for core.
- **Parsing rules:** the table from this plan, so users know what input is accepted.
- **Links:** the live web demo, the API docs, and "Used in TrimLab".

The `sample` module is a desktop and web app with one screen: a field, the keypad, the ruler, and switches for precision, imperial or metric, and format style. Its web build on GitHub Pages lets anyone try Tapeline in a browser with nothing to install. TrimLab itself is the Android and iOS sample.

### Your steps

These need you, not the daily build. Everything else in this section can be done by the build.

- [x] **Name the library:** Tapeline, chosen Dec 11. Its artifacts are `tapeline-core` and `tapeline-compose`.
- [ ] **Create the tapeline repo** on GitHub before day 6: public, at github.com/jacob-peterson/tapeline, empty or with only a README, since day 6 adds the build, licence and CI. If the Claude GitHub app has access to chosen repos only, add tapeline to them, so the daily build can push there.
- [x] **Choose the licence:** Apache-2.0 for Tapeline, chosen Dec 20. TrimLab itself is all rights reserved from Dec 20; copies taken earlier under Apache-2.0 keep that licence.
- [x] **Sign in at central.sonatype.com with your GitHub account**, by week 9, and check that `io.github.jacob-peterson` shows as verified. If no namespace appears, Central Support can add it.
- [x] **Generate a Central Portal user token**, a username and password pair made for publishing.
- [x] **Make a GPG signing key**, publish its public half to a public keyserver such as keys.openpgp.org, and export the private key in ASCII armour.
- [x] **Add four GitHub secrets** to the tapeline repo: `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD`, `SIGNING_KEY` and `SIGNING_KEY_PASSWORD`.
- [x] **Approve the first release** in week 9. Pushing the `v0.1.0` tag in the tapeline repo publishes to Maven Central for good.

## Testing and CI

Most tests live in `shared/commonTest` and run on the JVM in seconds, UI tests included; only the camera needs a real phone.

| Layer | Tool | What it checks |
| --- | --- | --- |
| Units, layout, cut list, snapping, depth | kotlin.test in `commonTest`, run on `jvm` and `iosSimulatorArm64` | Pieces fill the wall exactly, snap results, parsing round-trips, what is nearer than the wall in a depth map |
| Tapeline, in its repo | kotlin.test in Tapeline's commonTest on JVM, JS, Wasm and iosSimulatorArm64; runComposeUiTest; checkKotlinAbi | Parsing rules, round trips over every 1/64" to 20 ft, keypad and field behaviour, public API unchanged |
| Editor and ViewModel | kotlinx-coroutines-test, Turbine | Actions produce the right states, undo and redo |
| Shared UI | Compose Multiplatform `runComposeUiTest` in `commonTest` | Each trim type renders; dragging a handle moves it and snaps |
| Screenshots | Roborazzi on the JVM or Android target | Canvas renders match committed images |
| Photo view | Manual checklist in `docs/testing-photo.md` | Taking a photo, what stands in front, and permission paths on real phones |
| Static checks | detekt, ktlint (Spotless), Android Lint, SwiftLint | Style and common bugs |

**GitHub Actions** (`.github/workflows/ci.yml`), on every push and pull request:

1. **Linux job:** JDK 17 and the Gradle cache, Spotless and detekt, a check that the licences file matches the dependencies, `:shared:jvmTest` (logic and UI tests), Roborazzi verify, Android Lint, `:androidApp:assembleDebug`. Upload the debug APK and Kover report.
2. **macOS job:** a pinned Xcode, `:shared:iosSimulatorArm64Test`, then `xcodebuild build` for `iosApp` so the framework link stays green.
3. **Release workflow** on tags `v*`: build a signed release APK and attach it to the GitHub release.
4. **Tapeline** tests and releases in its own repo, as described under Publishing Tapeline, so TrimLab's workflows build the app only.

Public repos get GitHub-hosted runners free, macOS included. Add Renovate and a CI badge in the README.

## Milestones

The trim canvas ships as v0.1.0 at the end of week 9 and openings, paint colours, AR measuring and saved designs as v0.2.0 at the end of week 14, and the photo view as v0.3.0 at the end of week 16. Tapeline's first Maven Central release, 0.1.0, goes out with TrimLab v0.1.0 in week 9. The first draft had v0.1.0 in week 6, but scheduling every 0.1 feature day by day came to about 21 TrimLab days, so weeks 6 and 7 became TrimLab weeks and Tapeline's release moved to week 8. On Dec 19 a drag-first design screen added a week, so both releases moved to week 9. Openings then got week 10 and paint colours week 11, ahead of AR, which moved to weeks 12 and 13. On Dec 21 saved designs moved up from the Later band as days 86 to 90, which pushed the rest of the iOS scanner and v0.2.0 into week 14 and the photo view to week 15. On Dec 22 trim behind furniture joined v0.3.0 as days 101 to 107, AR's removal as day 108, and the photo as the place to design as days 109 to 111. On Dec 23 openings found in the photo joined as days 112 and 113, a height for board and batten as day 114, and more room for the settings under tall walls and photos as days 115 and 116, which moved the release from day 101 in week 15 to day 117 in week 16.

```mermaid
gantt
  title TrimLab roadmap
  dateFormat X
  axisFormat Week %s
  section TrimLab
  Skeleton, core types, first drag (weeks 1-2) :0, 2
  Tapeline field and layer editing (week 4)   :3, 4
  Panel trims and their handles (week 6)      :5, 6
  Cut list, colours, design screen (week 7)   :6, 7
  Drag-first screen and light (week 8)        :7, 8
  v0.1.0 trim canvas                           :milestone, 9, 0
  Openings (week 10)                           :9, 10
  Paint colours (week 11)                      :10, 11
  AR on Android (week 12)                      :11, 12
  AR on iOS (week 13)                          :12, 13
  Saved designs, AR finish (weeks 13-14)       :12, 14
  v0.2.0 openings, paint, AR, saved designs    :milestone, 14, 0
  Your wall in a photo (week 15)               :14, 15
  Trim behind furniture (week 16)              :15, 16
  v0.3.0 photo view                            :milestone, 16, 0
  section Tapeline
  Compose module (week 3)                      :2, 3
  RulerPicker, docs, publishing (week 5)       :4, 5
  Tapeline 0.1.0 on Maven Central (week 9)     :8, 9
```

AR comes after the canvas on purpose: the scan only produces a width and a height, so it is worth nothing until the design screen exists. Openings come before AR so the scan can pick them out, and while the layout code is fresh from weeks 6 to 8. Paint colours come before AR too, so v0.2.0 ships with everything it promises. Android goes first in week 12 because SceneView is stable there; iOS follows in week 13 and finishes in week 14, after saved designs. If a week slips, cut from the Later band, not from tests or the README.

## Day by day

Every day lands at least one commit that builds and passes CI. That's a floor, not a cap: where a day's work splits cleanly, it goes in as several small commits, and nothing is held back to keep the streak going. Day 14 still ends with a draggable chair rail on Android and iPhone, and day 66 tags v0.1.0.

**Week 1: skeleton and core types**

- [x] Day 1, repo skeleton: `chore: init repo` (Gradle wrapper, version catalog, `settings.gradle.kts`, `.gitignore`, `.editorconfig`), then `docs: add Apache-2.0 licence and README stub`. On Dec 20 `docs: TrimLab is all rights reserved` replaced that licence.
- [x] Day 2, shared module: `feat(shared): add Compose Multiplatform module` (`androidLibrary`, `iosArm64`, `iosSimulatorArm64` and `jvm` targets, an `App()` placeholder), `test(shared): first commonTest`, `feat(desktop): Hot Reload window in jvmMain`.
- [x] Day 3, Android app: `feat(android): add androidApp entry point` (`MainActivity` with `setContent { App() }`), then `feat(ui): Material 3 theme`.
- [x] Day 4, iOS app: `feat(ios): add iosApp entry point`. Xcode project, `MainViewController()` built with `ComposeUIViewController`, build phase running `:shared:embedAndSignAppleFrameworkForXcode`. One commit, because the pieces only work together.
- [x] Day 5, CI: `ci: build and test on Linux`, `ci: build iOS on macOS`, `docs: add CI badge`.
- [x] Day 6, lengths, in two repos. In **tapeline**: `build: add the Gradle build and core module` (multiplatform targets, explicit API, ABI validation, `ci.yml`, LICENSE and a README stub), `feat(core): exact Length type` (ticks value class, arithmetic, imperial and metric constructors, rounding to a precision), then `test(core): 1/64" and 1 mm are exact`. Then in **trimlab**: `build(shared): depend on tapeline-core` (the `../tapeline` composite build, and the tapeline checkout in CI).
- [x] Day 7, parsing, all in **tapeline**: `feat(core): parse lengths` (`8' 3 5/8"`, `99.625"`, `2445 mm`, with error positions), `feat(core): format with reduced fractions and carries`, `test(core): parse and format round-trips over every 1/64" to 20 ft`.

**Week 2: first wall on both phones and first drag**

- [x] Day 8, model: `feat(model): Wall and WallDesign`, `feat(model): TrimLayer with Baseboard and ChairRail specs`, `feat(model): validation problems`.
- [x] Day 9, layout: `feat(layout): baseboard and chair rail layout`, then `feat(scene): SceneBuilder with Fill, Bevel and Label`, each with its tests.
- [x] Day 10, viewport: `feat(scene): viewport transform` with round-trip and aspect ratio tests. One commit is enough here.
- [x] Day 11, canvas: `feat(ui): WallCanvas draws the scene`, then `feat(ui): previews for an empty wall and a chair rail wall`, running on Android, iOS and desktop.
- [x] Day 12, editor: `feat(editor): WallEditor intents and EditorState`, `feat(editor): undo stack`, `feat(editor): shared WallEditorViewModel`, with coroutine tests in Turbine.
- [x] Day 13, handles: `feat(scene): chair rail height handle`, then `feat(scene): snap() with the grid and the 1/3 height magnet`.
- [x] Day 14, drag: `feat(ui): drag the chair rail` (`pointerInput` drag with snapping, guide line and haptic tick), `test(ui): runComposeUiTest for the drag`, `docs: two-phone GIF in the README`.

**Week 3: Tapeline's Compose module, all in tapeline**

- [x] Day 15, compose module: `build: add the tapeline-compose module` (Compose Multiplatform on androidLibrary, iosArm64, iosSimulatorArm64, jvm and wasmJs, explicit API, ABI dump, depends on `tapeline-core`), `ci: test compose on the iOS simulator`.
- [x] Day 16, state: `feat(compose): MeasurementFieldState` (a `TextFieldState` that parses with `LengthParser` as you type and exposes the result, the rounded hint and the error index, and rewrites the text in canonical form on `commit()`), `test(compose): typing, rounding, errors and commit` in `commonTest` on the JVM.
- [x] Day 17, field: `feat(compose): MeasurementField` (the `≈ 3 11/16"` hint, the underline from the error index, `onCommit` on Done and on focus loss, `showKeyboardOnFocus = false` when the keypad is in use), `test(compose): runComposeUiTest for commit and error display`.
- [x] Day 18, keypad: `feat(compose): FractionKeypad keys` (digits, foot, inch, space, backspace and Done), `feat(compose): fraction row for the current precision` (eighths up front, sixteenths in a scrolling row), `test(compose): 8' 3 5/8" takes five taps`.
- [x] Day 19, metric and speech: `feat(core): spoken()` ("8 feet 3 and 5 eighths inches", with tests; the day 7 parser and formatter work did not include it), `feat(compose): ft-in and mm toggle` (swaps the fraction row for metric keys and reformats the field), `feat(compose): spoken labels on every key and on the field`.
- [x] Day 20, sample: `feat(sample): desktop and web app` (one screen with the field and keypad, and switches for precision, imperial or metric, and format style; the ruler joins it in week 5), `ci: build the web sample`.
- [x] Day 21, screenshots: `test(compose): Roborazzi screenshots of the field and keypad in light and dark`, `docs: screenshots and a quick start in the README`.

**Week 4: Tapeline's field in the app, and editing layers, all in trimlab**

- [x] Day 22, wall setup: `feat(ui): wall setup screen` (width and height in `MeasurementField` with `FractionKeypad`, in inches or millimetres, sending `EditorAction.SetWall`), `test(ui): typing a wall size resizes the design`.
- [x] Day 23, selection: `feat(ui): tap a layer to select it` (hit-tests the pieces and outlines the selected one), `feat(ui): layer panel under the canvas`, `feat(editor): delete a layer`.
- [x] Day 24, measurements: `feat(editor): SetMeasurement action` (any `Measurement` of any layer, one undo entry), `feat(model): StockSizes standard`, `feat(model): baseboard stock sizes with the 4 1/4" default`.
- [x] Day 25, selector: `feat(ui): stock-size selector with Custom` (one chip per stock size; Custom opens the field and keypad), `test(ui): picking 5 1/4" resizes the baseboard`.
- [x] Day 26, labels: `feat(ui): dimension labels use format() and spoken()`, `feat(ui): dimension bubble while dragging` ("34 1/2" · 1/3 height"), `feat(ui): tap a dimension to type an exact value`.
- [x] Day 27, picker: `feat(ui): trim picker to add a layer` (baseboard and chair rail now; each new type joins it on its own day), `feat(ui): undo and redo buttons`, `feat(ui): validation warnings on the scene`.
- [x] Day 28, crown: `docs: crown stock sizes` (researched and recorded here first), `feat(model): Crown spec with its stock sizes`, `feat(layout): crown run at the ceiling`, `feat(ui): crown in the picker with its selector`.

**Week 5: Tapeline's ruler and docs, all in tapeline**

- [x] Day 29, ruler: `feat(compose): RulerPicker` (a tape on a Compose `Canvas` with ticks for the current precision, in inches or centimetres and millimetres).
- [x] Day 30, ruler feel: `feat(compose): fling and settle on the nearest step`, `feat(compose): haptic tick on each whole inch`, `feat(compose): range semantics for the ruler`, `test(compose): the ruler settles on a step`.
- [x] Day 31, sample: `feat(sample): the ruler in the sample`, `test(compose): Roborazzi screenshots of the ruler in light and dark`.
- [x] Day 32, API docs: `docs: Dokka API docs for both modules`, `ci: build the docs`.
- [x] Day 33, README: `docs: README with the GIF, install line, quick start and parsing rules`.
- [x] Day 35, changelog: `docs: CHANGELOG for 0.1.0`.

**Week 6: panel trims and their handles, all in trimlab**

- [x] Day 36, picture frames: `feat(model): Region` (below the chair rail, above it, or full height), `feat(model): PictureFrame spec`, `feat(layout): picture-frame boxes`, `test(layout): box widths add up to the region exactly` with leftover ticks spread from the centre.
- [x] Day 37, frames drawn: `feat(scene): Line for reveals and box frames`, `feat(ui): picture frames in the picker`.
- [x] Day 38, box handles: `feat(scene): Guide from a standard or from geometry` (`Guide` becomes a sealed type), `feat(scene): box count handle` (adds or removes a box past half a box width), `feat(scene): side margin and gap handles with the equal margin and gap guide`.
- [x] Day 39, board and batten: `feat(model): BoardAndBatten spec`, `feat(layout): battens at both ends with the count nearest the target spacing`, `feat(scene): batten spacing handle`, `feat(ui): board and batten in the picker`.
- [x] Day 40, shiplap: `feat(model): Shiplap spec with Balance`, `feat(layout): shiplap rows with no sliver under half a board`, `feat(scene): board face handle`, `feat(ui): shiplap in the picker`.
- [x] Day 41, live numbers: `feat(ui): box size and spacing while dragging`, `test(ui): runComposeUiTest drags for each panel trim`.
- [x] Day 42, wall guides and handle grips: `feat(scene): 16" stud mark and centred guides`, `feat(ui): draw the selected layer's handles` (a small grip for each handle of the selected layer, drawn from the scene's handles, showing which way it drags and highlighted while dragged; nothing shows on an unselected wall), `test(ui): selecting picture frames shows their margin, gap and box count grips and deselecting hides them`.

**Week 7: cut list, colours and the design screen, all in trimlab**

- [x] Day 43, cuts: `feat(cutlist): one cut per piece` (length, quantity, and square or 45° miter ends), `feat(cutlist): picture-frame boxes as four mitered pieces measured on the long edge`.
- [x] Day 44, buy list: `feat(cutlist): pack cuts into 8, 12 or 16 ft stock` (first-fit decreasing with a 1/8" kerf and 10% waste, leftovers listed), with tests.
- [x] Day 45, cut list screen: `feat(ui): cut list screen` (cuts per layer with miter angles, then the buy list), `test(ui): the cut list matches the design`.
- [x] Day 46, stacked boxes: `feat(model): picture frames in one or two rows` (an upper box height, with the box gap between the rows too), `feat(layout): a short upper row over the tall boxes`, `feat(scene): row split handle` (snapping to equal rows and to an upper box a third of the height), `feat(ui): one or two rows for picture frames`, `test(ui): dragging the split between rows`.
- [x] Day 47, any number of rows: `feat(model): picture-frame rows up to the most that fit` (a list of row heights in place of the one upper box height, each row at least three molding widths tall), `feat(scene): a split handle between each pair of rows`, `feat(ui): a rows stepper for picture frames` (in place of the one or two rows chips), `test(ui): adding rows up to the most that fit and dragging a middle split`.
- [x] Day 48, bead board: `feat(model): BeadBoard spec` (a bead spacing, a board width and a cap height, below the chair rail by default), `feat(layout): bead board boards with a bead line every few inches and a cap on top`, `feat(scene): bead spacing handle`, `feat(ui): bead board in the picker`, with the boards and cap in the cut list.
- [x] Day 49, colours: `feat(ui): wall and trim colour picker` (a small fixed palette; a full colour picker comes in 0.2).
- [x] Day 50, design screen shell: `feat(ui): top app bar with undo, redo and a menu` (wall size, cut list and units move into the menu), `feat(ui): layers in a bottom sheet over the canvas`, `feat(ui): icons as vector resources` (undo, redo, add, delete, more and expand; `material-icons-core` is deprecated in Compose Multiplatform), `feat(ui): an empty wall invites the first trim`.
- [x] Day 51, layer rows: `feat(ui): layer rows with a colour swatch and a one-line summary`, `feat(ui): the selected layer expands into its settings` (Size chips, Layout values, and segmented buttons for region and shiplap balance), `feat(ui): swipe to delete a layer with an undo snackbar`.
- [x] Day 52, drag the wall: `feat(scene): wall width and height handles` (drag the wall's right and top edges to a custom size, snapping to whole inches and to 8', 9' and 10' heights, with the canvas zooming out to make room), `feat(scene): top and bottom margin handles for picture frames`, `feat(ui): a value pill beside each grip` (tapping it opens the keypad).

**Week 8: the drag-first design screen and light, all in trimlab**

- [x] Day 53, small things drag too: `feat(ui): zoom to the selected layer and pinch to zoom` (a baseboard or crown inch becomes about 20 dp, so they drag like everything else), `feat(model): stock lumber sizes` (batten width, top rail, cap, molding width and shiplap gap), `feat(ui): lumber chips in the layer settings`.
- [x] Day 54, values without the keypad: `feat(ui): drag a value row sideways to scrub it, with − and + steppers`, `feat(ui): the keypad as a sheet over the live wall` (it replaces the full-screen measurement screen), `test(ui): every measurement can change without the keypad`.
- [x] Day 55, adding and teaching: `feat(ui): one Add trim button and a sheet of trim cards with live previews` (runs and panels, each drawn by `WallCanvas`; it replaces the chip row), `feat(ui): touching a setting highlights its grip`, `feat(ui): a one-time drag hint`, `feat(ui): haptics on guides and animated layout changes`.
- [x] Day 56, light and shadow: `feat(scene): Shadow for soft shadows under runs and inside boxes`, `feat(scene): light falling from above across the wall`.
- [x] Day 57, real profiles: `feat(model): a cross-section for each profile`, `feat(scene): highlight and shadow bands from the profile shape` (in place of the three-band `Bevel`).
- [x] Day 58, room around the wall: `feat(scene): floor strip and ceiling line`, `feat(model): paint sheen` (flat, eggshell, satin, semi-gloss, with trim defaulting to semi-gloss), `test(scene): shadows and highlights for each profile and sheen`.
- [x] Day 59, accessibility and landscape: `feat(ui): handles as adjustable controls` (`progressBarRangeInfo` and custom actions that step by the snap step, with a spoken label and value), `test(ui): semantics actions move the chair rail`, `feat(ui): the panel beside the wall in landscape` (when the screen is wider than it is tall, the layer panel, keypad and Add trim sheet sit in a side column beside the wall instead of under it), `test(ui): landscape puts the panel beside the wall`.

**Week 9: checks and both releases**

- [x] Day 60, checks: `ci: Spotless with ktlint, and detekt`, `test(ui): Roborazzi screenshots of each trim type in light and dark`.
- [x] Day 61, README: `docs: screenshots and the 0.1 feature list in the README`, then `docs: new README GIF of the panel trims and the cut list` (picture frames, board and batten and shiplap being added and dragged, then the cut list; it replaces the day 14 chair rail drag GIF, which no longer shows the app).
- [x] Day 62, profile picker: `feat(model): change a run's profile`, `feat(ui): profile picker for baseboard, chair rail and crown` (flat, beveled, rounded and colonial, each button showing the side profile drawn from its day 57 cross-section), `test(ui): picking a profile reshades the run`.
- [x] Day 63, in **tapeline**: `build: Maven Central publishing` (`com.vanniktech.maven.publish`, POM values and in-memory signing), then a signed `publishToMavenLocal` dry run that checks the POM, signatures and file list. This needs the Central Portal steps under Your steps done. Then `ci: release workflow on v* tags` (check, publish to Maven Central, GitHub release from the changelog), `ci: deploy the docs and web sample to GitHub Pages`.
- [x] Licences, in **trimlab**, added Dec 20 after TrimLab became all rights reserved: `feat(ui): open-source licences screen`. Apache-2.0 §4(a) needs the licence to go out with the app, so the menu opens a list of every library the Android and iOS builds ship, each with its licence text, generated from the Gradle dependencies by the AboutLibraries plugin into `shared/src/commonMain/composeResources/files/aboutlibraries.json`. Tapeline comes from the included build and has no POM, so `config/aboutlibraries/libraries` describes it. CI fails when the committed file is out of date; run `./gradlew :shared:exportLibraryDefinitions` after changing dependencies.
- [x] Day 64, in **tapeline**: the `v0.1.0` tag after your go-ahead, which publishes to Maven Central for good.
- [x] Day 65, in **trimlab**: `build: depend on Tapeline 0.1.0 from Maven Central`, `ci: drop the tapeline checkout`, with the `includeBuild` kept behind `tapeline.local=true`. Tapeline's POM then names its licence, so drop `config/aboutlibraries/libraries/tapeline-*.json` and re-export the licences.
- [x] Day 66, in **trimlab**: `ci: release workflow builds a signed APK` (needs an upload key from you, kept in GitHub secrets), `docs: v0.1.0 release notes`, then the `v0.1.0` tag.

**Week 10: openings, all in trimlab**

- [x] Day 67, openings: `feat(model): Opening` (a door, window or outlet as a rectangle on the wall, with defaults of a 36" × 80" door at the floor, a 36" × 48" window with its sill at 36" and an outlet at 12"), `feat(model): openings inside the wall and apart from each other`.
- [x] Day 68, runs around openings: `feat(layout): baseboard stops at doors`, `feat(layout): chair rail stops at doors and windows, with crown passing over`. Until Day 69 adds casing, the runs stop at the opening's edge; Day 69 moves each stop out to the casing.
- [x] Day 69, casing: `feat(model): Casing spec`, `feat(layout): casing around doors and windows with mitered head corners`. Casing is a trim layer that goes around every door and window; a window is cased on all four sides, mitered at each corner, and runs stop at the outside of the casing.
- [x] Day 70, panels around openings: `feat(layout): a region splits into segments between openings` (each segment gets its own boxes), `feat(layout): battens stop at openings`, `feat(layout): shiplap notches around openings`. Whether a box shrinks to fit under a window or the window breaks the row is decided and recorded here first. Decided: a door or window that reaches into a panel's region splits it at the outside of its casing, and each side is laid out on its own: boxes as close to the width they would have on a bare wall as a whole number allows, and battens and bead board from edge to edge. Changed on Dec 21: panels also fill the wall above doors and above and below windows, which used to stay bare. Boxes there line up with the outside of the casing and with the rows beside them, and the margin at the casing tightens to as little as half where that lets a box fit; a strip still too short for the smallest box stays bare. Battens run down to the head casing and up to the sill, and rails and caps run on unbroken over an opening that doesn't reach them. Shiplap differs: its rows run on unbroken, cut in two where an opening covers a whole board and notched where it covers part of one. Changed on Dec 22: bead board follows shiplap. Its boards are set out once across the whole wall and cut or notched at openings, so boards and beads line up above, below and beside them.
- [x] Day 71, dragging openings: `feat(scene): openings drawn on the wall`, `feat(scene): move and resize handles for openings` (snapping to the floor, to centred and into line with other openings), `feat(ui): openings in the Add sheet`.
- [x] Day 72, cut list: `feat(cutlist): split runs, casing cuts and shiplap notches`, `test(cutlist): openings in every trim type`.

**Week 11: paint colours, all in trimlab**

- [x] Day 73, colour picker: `feat(ui): hue, saturation and value colours`, `feat(ui): a full colour picker dialog` (a saturation and value square, a hue strip, a hex field and the old and new colour side by side, opened from Custom beside the swatches).
- [x] Day 74, saved colours: `feat(ui): name and save colours on the device` (in the platform's own key-value storage, the same as hints), `feat(ui): saved colours by name beside the swatches` (tap to paint, long press to rename or delete; the colour in use is named under the label).
- [x] Day 75, paint in the cut list: `feat(cutlist): paint colours listed with the buy list` (by saved name, or by hex for a colour that isn't saved).

**Week 12: AR on Android, all in trimlab**

The shared pieces come first, so everything but the camera itself is tested on the JVM before the scanner exists.

- [x] Day 76, AR geometry: `build: add the measure module` (pure Kotlin on every target, depending on `model`), `feat(measure): Vec3, WallPoints and ScanResult`, `feat(measure): WallGeometry turns four points into a width and height` (width along the wall plane between the left and right taps, height between the floor and ceiling taps along the wall's up direction, in `Length` at 320,000 ticks a metre), `test(measure): tilted and off-plane points`.
- [x] Day 77, confirm and apply: `feat(editor): applyMeasurement` (the measured width and height as one undo entry, the same as typing them on the wall setup screen), `feat(ui): AR confirm screen` (the measured width and height in `MeasurementField`, ready to correct, a reminder to check with a tape before cutting, and Use and Scan again buttons).
- [x] Day 78, the scanner's contract: `feat(ui): expect ARWallScanner and rememberArSupport` (ARCore's `checkAvailability` on Android with AR marked optional in the manifest, so the app still installs without it; Unsupported on iOS until week 13 and on desktop), `feat(ui): Measure button on the wall setup screen` (shown only when AR is supported, opening the scanner full screen and then the confirm screen), `test(ui): a fake scanner's result reaches the confirm screen and the wall`.
- [x] Day 79, SceneView scanner: `build(android): add SceneView`, `feat(android): ARSceneView scanner with wall and floor plane finding`, `feat(android): taps hit-test the frame and drop a dot, with a line between dots` (left edge, right edge, floor line, ceiling line, with a prompt for each tap and an undo for the last one).
- [x] Day 80, permission and checklist: `feat(android): camera permission with the Activity Result API` (asked when the scanner opens; in place of SceneView's own permission overlay; a refusal returns `Failed` with a reason the wall size screen explains, and a link to settings once it is permanent), `docs: Android AR checklist in docs/testing-ar.md` (plane finding, each tap, cancel, permission refused and granted, ARCore missing and out of date, on a real phone and on the emulator's virtual scene).
- [x] Day 81, openings from corners: `feat(measure): an opening from its four corner taps` (projected onto the wall plane and measured from the left edge and the floor, snapped to whole inches or centimetres), `feat(editor): measured openings applied with the wall` (a door when it reaches the floor, a window otherwise), with tests.
- [x] Day 82, openings in the scanner: `feat(android): tap a door or window's corners after the wall` (an Add opening button after the ceiling tap, as many as you like, each outlined on the wall), `feat(ui): measured openings on the confirm screen` (listed with their size and place, each one removable before Use).

**Week 13: AR on iOS, then saved designs, all in trimlab**

The host and the permission come first, because a simulator can run them. ARKit's world tracking only runs on a real iPhone, so days 85, 91 and 92 need one, signed with a personal Apple ID team set as `TEAM_ID`. The Swift app passes no factory until Day 85, so no build shows a Measure button that can't measure.

- [x] Day 83, the scanner's host: `feat(ios): WallScannerFactory hosts a scanner full screen` (an interface in `iosMain` with `isSupported` and a function that makes a `UIViewController`, passed into `MainViewController(scannerFactory:)` and hosted with `UIKitViewController`; no Measure button without a factory or where it isn't supported), `build(ios): export the measure module to Swift`, with a fake factory in `iosTest`.
- [x] Day 84, permission: `feat(ios): camera text in Info.plist`, `feat(ios): camera permission before the scanner opens` (iOS asks only once, so a refusal is `CAMERA_BLOCKED` straight away, with a link to Settings).
- [x] Day 85, ARKit scanner: `feat(ios): ARSCNView scanner in Swift` (vertical and horizontal plane detection, `ARCoachingOverlayView` until a wall is found), `feat(ios): taps raycast onto the wall and drop a dot, with a line between dots` (the four wall taps, with a prompt for each, Undo, Cancel and Done, driven by the shared `WallScan`), `feat(ios): pass the scanner into the shared UI`.

Saved designs build on what is there: the editor already saves every finished edit to one Room row named "My wall", and the table already has a name and an id for each design.

- [x] Day 86, saving and naming: `feat(data): a name for each saved design` (the store returns a design with its id and name, and renames it), `feat(ui): the design's name in the top app bar` (in place of "TrimLab"; tapping it opens a dialog to name the design, and a blank name isn't accepted). Edits keep saving on their own under that name.
- [x] Day 87, the list of designs: `feat(data): list saved designs` (newest edit first), `feat(ui): designs screen` (opened from the menu, each design a card with its name, wall size and a small drawing by `WallCanvas`, with the open one marked), `test(ui): the list shows every saved design`.
- [x] Day 88, switching: `feat(data): open a design by id` (and remember it, so the app comes back to the design that was open, even if it wasn't the last one edited), `feat(ui): tap a design to switch to it` (the last edit is saved first, and undo starts fresh so it can't reach into another design), `test(ui): switching keeps both designs' edits`.
- [x] Day 89, a new design: `feat(data): start a new design as its own row`, `feat(ui): New design button` (on the designs screen and in the menu; it asks for a name, then opens the empty wall that invites the first trim), `test(ui): a new design leaves the old one in the list`.

**Week 14: clearing a design, the rest of AR on iOS and v0.2.0, all in trimlab**

- [x] Day 90, clearing: `feat(editor): clear the design` (takes off every trim layer and opening and puts the wall paint back to the default, keeping the name, wall size and units, as one undo entry), `feat(ui): Clear design button in the menu` (with an undo snackbar, and disabled when there is nothing to clear), `test(ui): undo brings a cleared design back`.
- [x] Day 91, openings in the scanner: `feat(ios): tap a door or window's corners after the wall` (the same Add opening flow as Android, each corner placed by `WallScan.onWall` from the raycast query's ray).
- [x] Day 92, real iPhone: `docs: iOS AR checklist in docs/testing-ar.md`, then run both checklists on real phones and fix what they turn up. Check that Open settings lands on TrimLab's own page: the iOS 27.2 simulator stops at the front page of Settings. The iPhone checklist passed on Dec 22, after fixes for openings that landed off the wall and screens clipped at the bottom; the Android one failed the same day on a Galaxy Z Fold3 (tracking kept restarting, no wall found, sizes about 18" short), so v0.2.0 calls Android measuring experimental and this day stayed open. It was closed without that pass when AR was removed on day 108.
- [x] Day 93, README: `docs: how measuring works`. A GIF of a scan was planned too, but dropped on Dec 22: it would show the inside of a home.
- [x] Day 94, release: `docs: changelog for 0.2.0`, version numbers, tag `v0.2.0`.

**Two repos for the daily build.** From day 6 the daily build works with jacob-peterson/trimlab and jacob-peterson/tapeline cloned side by side, and pushes each day's commits to the main branch of the repo named above. On a day that touches both, it pushes tapeline first, so TrimLab's CI checkout already has the new code. Days 1 to 5 touch trimlab only.

**Week 15: your wall in a photo, all in trimlab**

The warp comes first, because everything else draws with it and it needs no phone. The scan's photo follows, then the photo view, and phones without AR get the same view from a plain photo. Days 97 and 117 need real phones.

- [x] Day 95, the warp: `feat(scene): perspective warp from the flat wall onto a photo's corners` (a homography from the flat drawing to four points in the photo and back again, with none for corners that cross, fold or mirror the wall), `feat(ui): draw the wall warped onto a photo` (the same scene `WallCanvas` draws, cut to the wall's edges, so the photo shows all around it).
- [x] Day 96, the wall's corners in the photo: `feat(measure): the wall's four corners from its taps` (where the left and right edges meet the floor and ceiling lines on the wall's plane), `feat(measure): a camera puts a point in the room onto its photo` (the camera's place and lens at the moment of the photo, with nothing for a point behind it), `feat(measure): a scan carries its photo and corners` (optional, so a scan without a photo still measures).
- [x] Day 97, the scan's photo: `feat(android): take a photo at the end of the scan`, `feat(ios): take a photo at the end of the scan` (after the taps, a prompt to step back until all four corners are in view, a shutter that waits for them, and Skip; the dots and grid stay out of the photo). The camera text in `Info.plist` says nothing is recorded, so it changes here.
- [x] Day 98, see it in my room: `feat(data): a photo and its corners for each design` (the photo as a file in the app's own storage, deleted with its design), `feat(ui): See it in my room on the design screen` (a toggle between the flat drawing and the photo, shown once the design has a photo; editing stays on the flat drawing).
- [x] Day 99, a plain photo: `feat(ui): take or pick a photo of the wall`, `feat(ui): drag the photo's four corners onto the wall` (with a magnified view under the finger, the wall drawn live and Done disabled while the corners cross; it also corrects the corners of a scan's photo).
- [x] Day 100, light and sharing: `feat(scene): match the drawing's brightness to the photo` (from the photo's own light inside the wall's corners), `feat(ui): share the photo with the new trim` (at the photo's full size, through the system share sheet).

**Week 16: trim behind furniture and v0.3.0, all in trimlab**

Added on Dec 22, ahead of the release that was day 101 and is now day 120. The phone finds what stands in front of the wall with a model that runs on the phone: the same depth model on both, which took the place of Vision on day 105 and of ML Kit on day 107. Either can be wrong, so the result can always be corrected by hand, and the hand tools come first: they work on every phone and need no model. What stands in front is kept as a picture the shape of the photo, clear where the wall shows, so the finders, the brush and the drawing all share one format.

- [x] Day 101, trim behind a couch: `feat(ui): draw the trim behind what stands in front of the wall` (in the photo view and the shared photo, with the couch left out when the photo's light is read), `feat(data): keep what stands in front with each photo` (as a file beside the photo, deleted with it, and kept when the corners move).
- [x] Day 102, by hand: `feat(ui): paint what stands in front of the wall` (an Adjust menu in the photo view holds the wall's corners and this: one finger paints or erases, two fingers zoom and move the photo so a brush can follow an edge, with undo and clear).
- [x] Day 103, found on iPhone: `feat(ui): look for what stands in front of a new photo` (once for each photo, including those saved before this, never over what was painted by hand), `feat(ios): find what stands in front with Vision`. Vision's model doesn't run in the simulator, so there the photo stays as it was.
- [x] Day 104, found on Android: `feat(android): find what stands in front with ML Kit` (its subject segmentation, still a beta, with a model Google Play downloads; until it arrives, or on a phone without Google Play, the brush does the job).
- [x] Day 105, depth on iPhone: `feat(scene): tell what stands in front of the wall from depth` (the farthest plane inside the wall's corners is the wall, and whatever is clearly nearer is in front of it), `feat(ios): find what stands in front with a depth model` (Depth Anything V2 Small, Apple's Core ML version, 48 MB in the app and run on the phone; it replaces Vision, which on Dec 22 found nothing in a real living room with a couch, a tree and a lamp in front of the wall), and Find for me on the painting screen, to look again.
- [x] Day 106, tighter edges: `feat(photo): follow the photo's own edges around what stands in front` (the depth map is coarse and left a rim of bare wall around everything, so near an edge each pixel of the photo goes with the neighbours whose colour it shares; where the colours are too alike to tell, the depth map's edge stays, smoothed).
- [x] Day 107, depth on Android: `feat(android): find what stands in front with the depth model` (the same model as on iPhone, in ONNX with 8-bit weights, 22 MB in the APK, run by ONNX Runtime; it replaces ML Kit, which needed a download from Google Play and sent usage data, and a median filter clears the specks its rounding leaves). The APK is built for ARM only.
- [x] Day 108, no more AR: `feat!: remove measuring with the camera` (the scanners, the confirm screen, the `measure` module, ARCore, SceneView and ARKit go; the photo and its corners move to `model`). You type the wall's size, and a photo shows the design in the room. The app no longer asks for the internet permission.
- [x] Day 109, edit on the photo: `feat(ui): select and drag trim on a photo of the wall` (a `WallView` turns a touch into a place on the wall and back; the flat drawing and the photo each bring their own, so both have the same handles, values and snapping, through the photo's perspective, with two fingers to zoom; an opening shows its outline, so it can be laid over the real one). The wall's own size is typed, since its corners are fixed in the photo.
- [x] Day 110, the photo is a layer: `feat(ui): start with a photo and keep it as a layer` (at the bottom of the list, with its corners, what stands in front, sharing and changing it; swipe or Delete goes back to a drawn wall, with undo) and a photo card in the Add sheet. It takes the place of the See it in my room chip and the menu item.
- [x] Day 111, start with your wall: in the same commit (a new or blank design opens on Take a photo, Choose a photo, or a drawn wall).
- [x] Day 112, doorways: `feat: a doorway is an opening of its own` (an opening with no door in it: runs, panels and casing treat it like a door, and it has no color because the room beyond shows). Painting the wall over the photo now leaves out the openings that are in the photo.
- [x] Day 113, openings found in the photo: `feat: find the openings in a photo of the wall` (what the depth model sees farther away than the wall is a hole in it: a doorway if it reaches the floor, a window if not; the casing already on the wall is found by its color and counted in, so new trim stops at its outer edge). Each is added as a layer, with undo, and Find openings on the photo looks again. They keep their place in the photo when the wall's real size is set. The wall itself is now told from what is behind and in front of it by the strip along the ceiling, so a doorway that takes up most of the wall no longer hides the trim. Closed doors are level with the wall and are still added by hand.
- [x] Day 114, board and batten without a rail: `feat: set the height of board and batten without a chair rail` (drag its top edge, or set Panel height in its settings; dragged to the ceiling it fills the wall again). With a chair rail, Covers still decides. Changed on Dec 24: bead board has a height too, and both start halfway up the wall, which is also a magnet for the top edge.
- [x] Day 115, a sheet you can pull: `feat(ui): a layers sheet with three heights that frames what you edit` (just tall enough for the Add button, half the screen, or nearly all of it; selecting a layer raises a lowered sheet). The picture no longer decides how much room the settings get. A tall wall or photo zooms to the selected trim, or to the whole wall with nothing selected, and holds still while something is dragged.
- [x] Day 116, settings within reach: in the same commit (Layout comes before Size, and each set of sizes is one row that scrolls sideways). A header on the sheet with its own Add button was tried and dropped: it cost too much height, so the floating Add button stays. Sharing moved from the Photo layer to an icon in the top bar, which shares whichever is shown: the photo with its trim, or a picture of the drawn wall. Undo and redo then moved down beside Add, in one frosted panel at the bottom that blurs what scrolls under it (Android before 12 can't blur, so there it is nearly solid). The Add menu then became full screen, sliding up from the bottom, and its previews show the photo with whatever is switched on. New walls and openings start switched on over a photo, like trim; a doorway is always left clear. Every other screen slides up over the design the same way: on iOS as a rounded card with a round glass X at the top right, on Android full screen with a back arrow.
- [x] Day 117, trim that looks real: `feat(ui): trim on a photo is shaded like the real thing` (on a photo only: each profile is a smooth gradient instead of stripes, frames are mitred, outlines give way to soft shadows sized by how far the trim stands out, and boards have eased edges).
- [x] Day 118, the room's color: in the same commit (paint takes the tint of the ceiling just above the wall, since ceilings are nearly always white, and otherwise only a little of the wall's own; the wall's fine texture shows through the paint, and anything bigger, like a picture, doesn't).
- [x] Day 119, the room's light: in the same commit (light comes from the brighter side of the wall, and Light comes from on the photo sets it to the left, above or the right; the trim is softened as much as the photo's own edges are).
- [ ] Day 120, real phones and release: `docs: photo checklist in docs/testing-photo.md` (with a couch in front of the wall: found by the phone, then corrected by hand, and trim dragged on the photo; a wall with a doorway), run on both phones with fixes for what it turns up, `docs: the photo view in the README`, `docs: changelog for 0.3.0` (AR's removal included), version numbers, tag `v0.3.0`.

## Decided choices

Both were about AR, which was removed on Dec 22: the iOS scanner was written in Swift, and Android used SceneView.

## Sources

Checked December 11, 2026, and crown sizes on December 18.

- [Kotlin releases](https://kotlinlang.org/docs/releases.html): Kotlin 2.5.0, December 2, 2026.
- [Compose Multiplatform compatibility and versioning](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html): 1.13.0 is the newest release; supports the latest Kotlin.
- [Compose Multiplatform 1.8.0 release](https://blog.jetbrains.com/kotlin/2025/05/compose-multiplatform-1-8-0-released-compose-multiplatform-for-ios-is-stable-and-production-ready/): iOS stable since May 2025.
- [Recommended KMP project structure](https://kotlinlang.org/docs/multiplatform/multiplatform-project-recommended-structure.html): one `shared` module when every platform shares UI; AGP 9 plugins.
- [New KMP default structure](https://blog.jetbrains.com/kotlin/2026/05/new-kmp-default-structure/): why the Android entry point moved to its own module.
- [Android Gradle plugin 9.5 release notes](https://developer.android.com/r/tools/api-level-support): Gradle 9.6 and JDK 17 minimums.
- [UIKit integration](https://kotlinlang.org/docs/multiplatform/compose-uikit-integration.html) and [SwiftUI integration](https://kotlinlang.org/docs/multiplatform/compose-swiftui-integration.html): `UIKitView`, `UIKitViewController` and passing a Swift factory into Kotlin.
- [Subject segmentation with ML Kit](https://developers.google.com/ml-kit/vision/subject-segmentation/android), checked December 22: beta, with the model downloaded by Google Play services.
- [Depth Anything V2 Small for Core ML](https://huggingface.co/apple/coreml-depth-anything-v2-small), checked December 22: Apache-2.0, from Apple.
- [Depth Anything V2 Small in ONNX](https://huggingface.co/onnx-community/depth-anything-v2-small), checked December 22: Apache-2.0, `model_quantized.onnx`.
- [Vision's foreground mask in the simulator](https://developer.apple.com/forums/thread/764948), checked December 22: it needs a real device.
- [SceneView](https://github.com/sceneview/sceneview): Compose `ARSceneView` on ARCore, Android marked stable, hit-result nodes.
- [Central Portal namespaces](https://central.sonatype.org/register/namespace/): signing in with GitHub gives a verified io.github.username namespace; hyphens are fine in group ids.
- [Gradle Maven Publish Plugin, Central Portal](https://vanniktech.github.io/gradle-maven-publish-plugin/central): version 0.37.0, user tokens, in-memory signing, publishAndReleaseToMavenCentral.
- [Setting up KMP library publishing](https://kotlinlang.org/docs/multiplatform/multiplatform-publish-lib-setup.html): publish every artifact from one host, since Maven Central rejects duplicates.
- [Kotlin binary compatibility validation](https://kotlinlang.org/docs/gradle-binary-compatibility-validation.html): abiValidation(), checkKotlinAbi and updateKotlinAbi.
- [Compose Multiplatform 1.9.0](https://blog.jetbrains.com/kotlin/2025/09/compose-multiplatform-1-9-0-compose-for-web-beta/): Compose for web reached Beta.
- [Measured](https://github.com/nacular/measured): multiplatform unit math, with no fraction parsing or UI.
- [io.mehow.ruler on Maven Central](https://central.sonatype.com/artifact/io.mehow.ruler/android): MiSikora's Ruler, last release 0.5.3 about six years ago.
- [Measurement Kit](https://github.com/illuminautical/measurement-kit): an unrelated network measurement engine that already uses the name.
- [Angi, crown molding sizes](https://angi.com/articles/crown-molding-sizes.htm), [Upgraded Home, crown for 8' ceilings](https://upgradedhome.com/what-size-crown-molding-for-8-foot-ceilings), [This Old House](https://www.thisoldhouse.com/node/7192) and [Metrie](https://metrie.com/thefinishedspace/crown-molding-sizes): crown sizes by ceiling height.
- [Lowe's 3 5/8" crown listing](https://lowes.com/pd/-/1000256307) and [Crown molding spring angles](https://crownmoldingangles.github.io/spring-angle-comparison.html): sizes on the shelf, and listings that give height and projection for a 38° spring angle.
