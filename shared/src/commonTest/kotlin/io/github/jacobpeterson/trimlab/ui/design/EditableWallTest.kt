package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.tapeline.UnitSystem
import io.github.jacobpeterson.tapeline.spoken
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.RecordingHaptics
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.canvas.wallViewport
import io.github.jacobpeterson.trimlab.ui.components.WALL
import io.github.jacobpeterson.trimlab.ui.format.displayName
import io.github.jacobpeterson.trimlab.ui.layers.BoxRowsStepper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class EditableWallTest : ComposeUiTest() {
    private val haptics = RecordingHaptics()
    private val tappedDimensions = mutableListOf<Dimension>()

    @Test
    fun draggingTheRailUpRaisesItOntoTheGrid() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel)
            val handle =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT }
            val viewport = viewport(viewModel)
            val rise = viewport.toScreen(Length.inches(12)) + 0.4f

            drag(viewport, handle, Offset(0f, -rise))

            val expected = (handle.value + viewport.toWall(rise)).roundTo(Precision.Sixteenth)
            assertEquals(expected, viewModel.railHeight())
            assertTrue(viewModel.state.value.canUndo)
            assertNull(viewModel.state.value.activeGuide)
        }

    @Test
    fun aRailReleasedNearOneThirdLandsOnItWithAGuideAndATick() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall.withRailAt(Length.inches(40)))
            showWall(viewModel)
            val handle =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT }
            val viewport = viewport(viewModel)
            val oneThird = Length.inches(32)
            val fall = viewport.toScreen(handle.value - oneThird - Length.inches(0, 1, 8))

            press(viewport, handle, Offset(0f, fall))

            val guide = viewModel.state.value.activeGuide as? Guide.FromStandard
            assertEquals(ChairRail.StandardCenterHeight, guide?.standard)
            assertEquals(oneThird, viewModel.railHeight())
            assertEquals(listOf(HapticFeedbackType.SegmentTick), haptics.performed)

            onNodeWithTag(WALL).performTouchInput { up() }
            waitForIdle()

            assertEquals(oneThird, viewModel.railHeight())
            assertNull(viewModel.state.value.activeGuide)
        }

    @Test
    fun aDragCutOffMidwayPutsTheRailBack() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            var shown by mutableStateOf(true)
            showWall(viewModel) { shown }
            val handle =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT }
            val viewport = viewport(viewModel)

            press(viewport, handle, Offset(0f, -viewport.toScreen(Length.inches(12))))
            assertTrue(viewModel.railHeight() > handle.value)

            shown = false
            waitForIdle()

            assertEquals(handle.value, viewModel.railHeight())
            assertFalse(viewModel.state.value.canUndo)
        }

    @Test
    fun itsPillFollowsTheDragWithTheValue() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall.withRailAt(Length.inches(40)))
            showWall(viewModel)
            val handle =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT }
            val viewport = viewport(viewModel)

            press(viewport, handle, Offset(0f, viewport.toScreen(Length.inches(8))))
            pill(handle).assertTextEquals("2' 8\"")

            val higher = viewport.grip(handle) + Offset(0f, -viewport.toScreen(Length.inches(4)))
            onNodeWithTag(WALL).performTouchInput { moveTo(higher) }
            waitForIdle()
            pill(handle).assertTextEquals("3' 8\"")

            onNodeWithTag(WALL).performTouchInput { up() }
            waitForIdle()
        }

    @Test
    fun withFramesBelowItTheRailStillComesWithAGrabAlongIt() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
            showWall(viewModel)
            val rail =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT }
            val viewport = viewport(viewModel)
            val nearTheMargin = rail.copy(at = rail.at.copy(x = Length.inches(4)))

            drag(viewport, nearTheMargin, Offset(0f, -viewport.toScreen(Length.inches(6))))

            assertTrue(viewModel.railHeight() > rail.value)
            assertEquals(PictureFrame.forWall(viewModel.state.value.design.wall), viewModel.frames())
        }

    @Test
    fun draggingTheFirstBoxEdgeChangesTheMarginAndCatchesEqualGaps() =
        runComposeUiTest {
            val design = SampleDesigns.pictureFrameWall
            val viewModel = WallEditorViewModel(design.withFrames { it.copy(sideMargin = Length.inches(6)) })
            showWall(viewModel)
            val margin =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.SIDE_MARGIN }
            val viewport = viewport(viewModel)

            press(viewport, margin, Offset(-viewport.toScreen(Length.inches(1, 3, 4)), 0f))

            assertEquals(Length.inches(4), viewModel.frames().sideMargin)
            pill(margin).assertTextEquals("4\"")
            onNodeWithTag(WALL).performTouchInput { up() }
        }

    @Test
    fun draggingTheLastBoxEdgeWidensTheGapAndShowsTheBoxSize() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
            showWall(viewModel)
            val gap =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.BOX_GAP }
            val viewport = viewport(viewModel)

            press(viewport, gap, Offset(viewport.toScreen(Length.inches(6)), 0f))

            assertEquals(Length.inches(10), viewModel.frames().gap)
            pill(gap).assertTextEquals("10\"")
            onNodeWithTag(WALL).performTouchInput { up() }
            waitForIdle()
            assertTrue(viewModel.state.value.canUndo)
        }

    @Test
    fun draggingTheBoxCountHandlePastHalfABoxDropsABox() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
            showWall(viewModel)
            val count =
                viewModel.state.value.scene.handles
                    .single { it.id is HandleId.BoxCount }
            val viewport = viewport(viewModel)

            press(viewport, count, Offset(viewport.toScreen(Length.inches(20)), 0f))

            assertEquals(3, viewModel.frames().boxCount)
            pill(count).assertTextEquals("3 boxes")
            onNodeWithTag(WALL).performTouchInput { up() }
            waitForIdle()
            assertEquals(3, viewModel.frames().boxCount)
        }

    @Test
    fun draggingTheSecondBattenSetsTheTargetAndShowsTheSpacingItGives() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.boardAndBattenWall)
            showWall(viewModel)
            val spacing =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.BATTEN_SPACING }
            val viewport = viewport(viewModel)

            press(viewport, spacing, Offset(viewport.toScreen(Length.inches(8)), 0f))

            val battens =
                viewModel.state.value.design
                    .layer(SampleDesigns.boardAndBatten)
                    ?.spec as BoardAndBatten
            assertEquals(Length.inches(24), battens.targetSpacing)
            pill(spacing).assertTextEquals("2'")
            onNodeWithTag(WALL).performTouchInput { up() }
        }

    @Test
    fun draggingTheFirstBeadSpreadsTheBeadsWithoutTheCentreBeadGuideHoldingIt() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.beadBoardWall)
            showWall(viewModel)
            val spacing =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.BEAD_SPACING }
            val viewport = viewport(viewModel)

            drag(viewport, spacing, Offset(viewport.toScreen(Length.inches(1, 1, 4)), 0f))

            val beadBoard =
                viewModel.state.value.design
                    .layer(SampleDesigns.beadBoard)
                    ?.spec as BeadBoard
            assertTrue(beadBoard.beadSpacing > Length.inches(2, 1, 2), "bead spacing was ${beadBoard.beadSpacing}")
        }

    @Test
    fun draggingABoardTopWidensTheBoardFaceAndCountsTheBoards() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.shiplapWall)
            showWall(viewModel)
            val face =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.BOARD_FACE }
            val viewport = viewport(viewModel)

            press(viewport, face, Offset(0f, -viewport.toScreen(Length.inches(1))))

            val shiplap =
                viewModel.state.value.design
                    .layer(SampleDesigns.shiplap)
                    ?.spec as Shiplap
            assertEquals(Length.inches(6, 1, 4), shiplap.boardFace)
            pill(face).assertTextEquals("6 1/4\"")
            onNodeWithTag(WALL).performTouchInput { up() }
        }

    @Test
    fun selectingPictureFramesShowsTheirGripsUntilTheyAreLetGo() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
            showWall(viewModel)
            val viewport = viewport(viewModel)
            assertEquals(emptyList(), gripNames())

            tapAt(viewport.toScreen(Point(Length.inches(20), Length.inches(17))).let { Offset(it.x, it.y) })

            assertEquals(SampleDesigns.pictureFrames, viewModel.state.value.selection)
            val handles =
                viewModel.state.value.scene.handles
                    .filter { it.id.layer == SampleDesigns.pictureFrames }
            val grips = onAllNodesWithTag(GRIP).fetchSemanticsNodes()
            assertEquals(
                listOf("Side margin", "Gap between boxes", "Box count", "Top margin", "Bottom margin") +
                    listOf("Top left corner", "Top right corner", "Bottom left corner", "Bottom right corner") +
                    "Position",
                gripNames(),
            )
            handles.zip(grips).forEach { (handle, grip) ->
                assertTrue((grip.boundsInRoot.center - viewport.grip(handle)).getDistance() <= 1f)
            }

            tap(viewport, Length.inches(70))

            assertNull(viewModel.state.value.selection)
            assertEquals(emptyList(), gripNames())
        }

    @Test
    fun theWallsGripsShowOnlyWhenAskedFor() =
        runComposeUiTest {
            var wallHandles by mutableStateOf(true)
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel, wallHandles = { wallHandles })
            assertEquals(listOf("Wall width", "Wall height"), gripNames())

            wallHandles = false
            waitForIdle()

            assertEquals(emptyList(), gripNames())
        }

    @Test
    fun theWallsGripsAndValuesStayClearOfTheScreenEdge() =
        runComposeUiTest {
            showWall(WallEditorViewModel(SampleDesigns.chairRailWall), wallHandles = { true })
            val wall = onNodeWithTag(WALL).fetchSemanticsNode()
            val clear = wall.boundsInRoot.deflate(with(density) { 4.dp.toPx() })

            val controls =
                listOf("Wall width", "Wall height").flatMap { name ->
                    onAllNodes(hasContentDescription(name, substring = true)).fetchSemanticsNodes()
                }

            assertEquals(4, controls.size)
            controls.forEach {
                val unclipped = ComposeRect(it.positionInRoot, it.size.toSize())
                assertEquals(unclipped, unclipped.intersect(clear))
            }
        }

    @Test
    fun aHiddenWallEdgeCannotBeDragged() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel)
            val width =
                viewModel.state.value.scene.handles
                    .single { it.id == HandleId.WallWidth }

            drag(viewport(viewModel), width, Offset(-40f, 0f))

            assertEquals(SampleDesigns.chairRailWall.wall, viewModel.state.value.design.wall)
        }

    @Test
    fun eachGripHasAValuePillAndTappingOneOpensItsKeypad() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
            showWall(viewModel)
            runOnIdle { viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames)) }
            waitForIdle()

            onNodeWithContentDescription("Box count 4 boxes").assertExists()
            onNodeWithContentDescription("Gap between boxes 4\"").performClick()
            waitForIdle()

            val gap = Dimension.Of(SampleDesigns.pictureFrames, Measurement.BOX_GAP)
            assertEquals(listOf<Dimension>(gap), tappedDimensions)
            assertEquals(SampleDesigns.pictureFrames, viewModel.state.value.selection)
        }

    @Test
    fun semanticsActionsMoveTheChairRail() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel)
            runOnIdle { viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail)) }
            waitForIdle()
            val start = viewModel.railHeight()
            val sixteenth = Length(Precision.Sixteenth.stepTicks)
            val spoken = MeasurementFormat(system = UnitSystem.Imperial)
            val name = HandleId.Of(SampleDesigns.chairRail, Measurement.RAIL_CENTER_HEIGHT).displayName
            val grip = onNode(hasTestTag(GRIP) and hasContentDescription(name))

            fun spokenAs(height: Length) =
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, height.spoken(spoken))

            grip.assert(spokenAs(start))
            grip.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))

            grip.performCustomAccessibilityActionWithLabel("Move up")
            waitForIdle()
            assertEquals(start + sixteenth, viewModel.railHeight())
            grip.assert(spokenAs(start + sixteenth))

            grip.performCustomAccessibilityActionWithLabel("Move down")
            grip.performCustomAccessibilityActionWithLabel("Move down")
            waitForIdle()
            assertEquals(start - sixteenth, viewModel.railHeight())

            runOnIdle { viewModel.onAction(EditorAction.Undo) }
            assertEquals(start, viewModel.railHeight())

            grip.performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> assertTrue(setProgress(36.5f)) }
            waitForIdle()
            assertEquals(Length.inches(36, 1, 2), viewModel.railHeight())
            assertEquals(36.5f, grip.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current)
        }

    @Test
    fun theWallPillsOpenWallSize() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel, wallHandles = { true })

            onNodeWithContentDescription("Wall height 8'").performClick()
            waitForIdle()

            assertEquals(listOf<Dimension>(Dimension.WallHeight), tappedDimensions)
            assertNull(viewModel.state.value.selection)
        }

    @Test
    fun theGripBeingDraggedIsHighlighted() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
            showWall(viewModel)
            runOnIdle { viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames)) }
            val margin =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.SIDE_MARGIN }

            press(viewport(viewModel), margin, Offset(viewport(viewModel).toScreen(Length.inches(2)), 0f))

            onNodeWithContentDescription("Side margin").assertIsSelected()
            onNodeWithContentDescription("Box count").assertIsNotSelected()
            onNodeWithTag(WALL).performTouchInput { up() }
            waitForIdle()
            onNodeWithContentDescription("Side margin").assertIsNotSelected()
        }

    @Test
    fun draggingTheSplitDownCatchesEqualRows() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.stackedFrameWall)
            showWall(viewModel)
            val split =
                viewModel.state.value.scene.handles
                    .single { it.id is HandleId.RowSplit }
            val viewport = viewport(viewModel)

            press(viewport, split, Offset(0f, viewport.toScreen(Length.inches(2, 1, 2))))

            assertEquals(listOf(Length.inches(7, 1, 8)), viewModel.frames().upperRowHeights)
            pill(split).assertTextEquals("7 1/8\"")
            onNodeWithTag(WALL).performTouchInput { up() }
            waitForIdle()
            assertEquals(listOf(Length.inches(7, 1, 8)), viewModel.frames().upperRowHeights)
            assertTrue(viewModel.state.value.canUndo)
        }

    @Test
    fun addingRowsStopsAtTheMostThatFit() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.fullHeightFrameWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames))
            setContent {
                val state by viewModel.state.collectAsStateWithLifecycle()
                BoxRowsStepper(state, viewModel::onAction)
            }

            repeat(12) { onNodeWithContentDescription("More rows").performClick() }

            assertEquals(10, viewModel.frames().rows)
            onNodeWithText("10").assertExists()
            onNodeWithContentDescription("More rows").assertIsNotEnabled()
            assertEquals(emptyList(), viewModel.state.value.problems)
        }

    @Test
    fun draggingAMiddleSplitDownTradesHeightBetweenTheRowsBesideIt() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.fullHeightFrameWall)
            showWall(viewModel)
            val split = HandleId.RowSplit(SampleDesigns.pictureFrames, 1)
            val middle =
                viewModel.state.value.scene.handles
                    .single { it.id == split }
            val viewport = viewport(viewModel)

            drag(viewport, middle, Offset(0f, viewport.toScreen(Length.inches(6))))

            assertEquals(
                listOf(Length.inches(12, 15, 16), Length.inches(24, 15, 16)),
                viewModel.frames().upperRowHeights,
            )
            assertTrue(viewModel.state.value.canUndo)
        }

    @Test
    fun aDragAwayFromTheRailMovesNothing() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel)
            val handle =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT }
            val viewport = viewport(viewModel)
            val awayFromTheRail = viewport.grip(handle) + Offset(0f, with(density) { 40.dp.toPx() })

            onNodeWithTag(WALL).performTouchInput {
                down(awayFromTheRail)
                moveBy(Offset(0f, -with(density) { BeyondSlop.toPx() }))
                up()
            }
            waitForIdle()

            assertEquals(handle.value, viewModel.railHeight())
            assertFalse(viewModel.state.value.canUndo)
            assertTrue(haptics.performed.isEmpty())
        }

    @Test
    fun tappingAPieceSelectsItsLayerAndTappingBareWallClearsIt() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel)
            val viewport = viewport(viewModel)

            tap(viewport, Length.inches(32))
            assertEquals(LayerId("chair-rail"), viewModel.state.value.selection)

            tap(viewport, Length.inches(70))
            assertNull(viewModel.state.value.selection)

            tap(viewport, Length.inches(2))
            assertEquals(LayerId("baseboard"), viewModel.state.value.selection)
            assertFalse(viewModel.state.value.canUndo)
        }

    @Test
    fun aWallTooShortForTheRailWarnsOnTheScene() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel)
            onNodeWithTag(WARNINGS).assertDoesNotExist()

            runOnIdle { viewModel.onAction(EditorAction.SetWall(Length.feetAndInches(12), Length.inches(30))) }
            waitForIdle()

            onNodeWithText("Chair rail runs 3 1/2\" above the ceiling").assertIsDisplayed()

            runOnIdle { viewModel.onAction(EditorAction.Undo) }
            waitForIdle()
            onNodeWithTag(WARNINGS).assertDoesNotExist()
        }

    @Test
    fun tappingTheSelectedLayerLetsItGoButTappingItsGripDoesNot() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel)
            val viewport = viewport(viewModel)
            val grip =
                viewport.grip(
                    viewModel.state.value.scene.handles
                        .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT },
                )
            val besideGrip = grip + Offset(with(density) { 60.dp.toPx() }, 0f)

            tapAt(besideGrip)
            assertEquals(SampleDesigns.chairRail, viewModel.state.value.selection)

            tapAt(grip)
            assertEquals(SampleDesigns.chairRail, viewModel.state.value.selection)

            tapAt(besideGrip)
            assertNull(viewModel.state.value.selection)
        }

    @Test
    fun aTapJustOffAThinRailStillSelectsIt() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel)

            tap(viewport(viewModel), Length.inches(40))

            assertEquals(LayerId("chair-rail"), viewModel.state.value.selection)
        }

    @Test
    fun draggingTheRailDoesNotChangeTheSelection() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            showWall(viewModel)
            val handle =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT }
            val viewport = viewport(viewModel)

            drag(viewport, handle, Offset(0f, -viewport.toScreen(Length.inches(6))))

            assertNull(viewModel.state.value.selection)
        }

    @Test
    fun aSelectedBaseboardZoomsInSoItsTopDragsAboutAnInchPerTwentyDp() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.baseboard))
            showWall(viewModel)
            val grip = gripAt("Baseboard height")

            onNodeWithTag(WALL).performTouchInput {
                down(grip)
                moveTo(grip + Offset(0f, -BeyondSlop.toPx()))
                moveTo(grip + Offset(0f, -40.dp.toPx()))
                up()
            }
            waitForIdle()

            val height =
                (
                    viewModel.state.value.design
                        .layer(SampleDesigns.baseboard)
                        ?.spec as Baseboard
                ).height
            assertTrue(height in Length.inches(6, 3, 16)..Length.inches(6, 5, 16), "baseboard is $height")
        }

    @Test
    fun pinchingOutZoomsTheWallAroundTheFingers() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail))
            showWall(viewModel)
            val middle = onNodeWithTag(WALL).fetchSemanticsNode().size.let { Offset(it.width / 2f, it.height / 2f) }
            val before = gripAt("Chair rail height").y - middle.y

            onNodeWithTag(WALL).performTouchInput {
                pinch(
                    middle - Offset(30f, 0f),
                    middle - Offset(60f, 0f),
                    middle + Offset(30f, 0f),
                    middle + Offset(60f, 0f),
                )
            }
            waitForIdle()

            val after = gripAt("Chair rail height").y - middle.y
            assertTrue(after > before * 1.6f, "the rail moved from $before to $after below the middle")
            assertEquals(SampleDesigns.chairRailWall, viewModel.state.value.design)
        }

    @Test
    fun aChangeFromTheSettingsSlidesTheRailIntoPlace() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail))
            showWall(viewModel)
            val before = gripAt("Chair rail height").y

            mainClock.autoAdvance = false
            val raised = viewModel.railHeight() + Length.inches(12)
            viewModel.onAction(
                EditorAction.SetMeasurement(SampleDesigns.chairRail, Measurement.RAIL_CENTER_HEIGHT, raised),
            )
            mainClock.advanceTimeBy(140)
            val halfway = gripAt("Chair rail height").y
            mainClock.autoAdvance = true
            waitForIdle()
            val after = gripAt("Chair rail height").y

            assertTrue(after < halfway && halfway < before, "the rail went $before, $halfway, $after")
        }

    @Test
    fun aDragMovesTheRailWithoutLag() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail))
            showWall(viewModel)
            val rail =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT }

            mainClock.autoAdvance = false
            press(viewport(viewModel), rail, Offset(0f, -30f))
            mainClock.advanceTimeByFrame()

            val moved =
                viewModel.state.value.scene.handles
                    .single { it.id.measurement == Measurement.RAIL_CENTER_HEIGHT }
            assertEquals(viewport(viewModel).grip(moved).y, gripAt("Chair rail height").y, 1f)
        }

    @Test
    fun draggingACornerOfTheFramesChangesTheirWidthAndHeight() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames))
            showWall(viewModel)
            val viewport = viewport(viewModel)
            val before = viewModel.frames()
            val corner =
                viewModel.state.value.scene.handles
                    .single { it.id == HandleId.FrameCorner(SampleDesigns.pictureFrames, onLeft = false, onTop = true) }

            drag(viewport, corner, Offset(-viewport.toScreen(Length.inches(30)), viewport.toScreen(Length.inches(6))))

            val after = viewModel.frames()
            assertEquals(before.leftMargin, after.leftMargin)
            assertEquals(before.bottomMargin, after.bottomMargin)
            assertTrue(after.rightMargin > before.rightMargin + Length.inches(25))
            assertTrue(after.topMargin > before.topMargin + Length.inches(4))
        }

    private fun Ui.gripAt(name: String): Offset {
        val wall = onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot
        val grip = onNode(hasTestTag(GRIP) and hasContentDescription(name)).fetchSemanticsNode().boundsInRoot
        return grip.center - wall.topLeft
    }

    private fun Ui.gripNames(): List<String> =
        onAllNodesWithTag(GRIP).fetchSemanticsNodes().map {
            it.config[SemanticsProperties.ContentDescription].single()
        }

    private fun Ui.showWall(
        viewModel: WallEditorViewModel,
        wallHandles: () -> Boolean = { false },
        shown: () -> Boolean = { true },
    ) {
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                if (shown()) {
                    EditableWall(
                        state,
                        viewModel::onAction,
                        Modifier.size(300.dp, 240.dp).testTag(WALL),
                        wallHandles = wallHandles(),
                    ) {
                        tappedDimensions += it
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun Ui.viewport(viewModel: WallEditorViewModel): Viewport {
        val size = onNodeWithTag(WALL).fetchSemanticsNode().size
        val bounds = viewModel.state.value.scene.bounds
        return assertNotNull(with(density) { wallViewport(bounds, size.width.toFloat(), size.height.toFloat()) })
    }

    private fun Ui.drag(
        viewport: Viewport,
        handle: Handle,
        by: Offset,
    ) {
        press(viewport, handle, by)
        onNodeWithTag(WALL).performTouchInput { up() }
        waitForIdle()
    }

    /**
     * Presses [handle] and holds it [by] away, first moving up past the touch slop so the drag starts whatever the
     * platform's slop.
     */
    private fun Ui.press(
        viewport: Viewport,
        handle: Handle,
        by: Offset,
    ) {
        val grip = viewport.grip(handle)
        onNodeWithTag(WALL).performTouchInput {
            down(grip)
            moveTo(grip + Offset(0f, -BeyondSlop.toPx()))
            moveTo(grip + by)
        }
        waitForIdle()
    }

    private fun Ui.tap(
        viewport: Viewport,
        height: Length,
    ) {
        val at = viewport.toScreen(Point(viewport.bounds.width / 2, height))
        onNodeWithTag(WALL).performTouchInput { click(Offset(at.x, at.y)) }
        waitForIdle()
    }

    private fun Ui.tapAt(at: Offset) {
        onNodeWithTag(WALL).performTouchInput { click(at) }
        waitForIdle()
    }

    private fun Viewport.grip(handle: Handle): Offset = toScreen(handle.at).let { Offset(it.x, it.y) }

    private fun WallEditorViewModel.railHeight(): Length =
        state.value.design.layers
            .firstNotNullOf { it.spec as? ChairRail }
            .centerHeight

    private fun WallEditorViewModel.frames(): PictureFrame =
        state.value.design
            .layer(SampleDesigns.pictureFrames)
            ?.spec as PictureFrame

    private fun WallDesign.withFrames(change: (PictureFrame) -> PictureFrame): WallDesign =
        copy(
            layers =
                layers.map {
                    if (it.id == SampleDesigns.pictureFrames) it.copy(spec = change(it.spec as PictureFrame)) else it
                },
        )

    private fun WallDesign.withRailAt(height: Length): WallDesign =
        copy(
            layers =
                layers.map { layer ->
                    val spec = layer.spec
                    if (spec is ChairRail) layer.copy(spec = spec.copy(centerHeight = height)) else layer
                },
        )

    private companion object {
        const val WALL = "wall"
        val BeyondSlop = 40.dp
    }

    private fun Ui.pill(handle: Handle) =
        onNode(hasTestTag(VALUE_PILL) and hasContentDescription(handle.id.displayName, substring = true))
}
