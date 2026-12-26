package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.SystemBack
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.canvas.wallViewport
import io.github.jacobpeterson.trimlab.ui.components.WALL
import io.github.jacobpeterson.trimlab.ui.format.displayName
import io.github.jacobpeterson.trimlab.ui.layers.ADD_BUTTON
import io.github.jacobpeterson.trimlab.ui.layers.OPENING_SETTINGS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class OpeningLayersTest : ComposeUiTest() {
    private val back = SystemBack()
    private val door = OpeningId("door")
    private val window = OpeningId("window")

    @Test
    fun eachOpeningIsALayerOfItsOwn() =
        runComposeUiTest {
            show(SampleDesigns.casingWall)

            onNodeWithText("Door").assertExists()
            onNodeWithText("Window").assertExists()
            onNodeWithText("3' × 6' 8\"").assertExists()
            onNodeWithTag(OPENING_SETTINGS).assertDoesNotExist()
        }

    @Test
    fun selectingAnOpeningShowsOnlyItsGripsAndSettings() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.casingWall)

            onNodeWithText("Window").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            assertEquals(window, viewModel.state.value.selectedOpening)
            assertEquals(
                listOf("Opening position", "Opening sill height", "Opening width", "Opening height"),
                gripNames(),
            )
            onNodeWithText("Frame color").assertExists()
            onNodeWithText("Sill height").assertExists()
        }

    @Test
    fun aStoneFireplaceBorderHasNoColorToPick() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.fireplaceWall)
            onNodeWithText("Fireplace").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
            onNodeWithText("Border color").assertExists()

            onNodeWithContentDescription("Stacked stone").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            assertEquals(
                WallFinish.STACKED_STONE,
                viewModel.state.value.design.openings
                    .single()
                    .borderFinish,
            )
            onNodeWithText("Border color").assertDoesNotExist()

            onNodeWithContentDescription("Tile").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            assertNull(
                viewModel.state.value.design.openings
                    .single()
                    .borderFinish,
            )
            onNodeWithText("Border color").assertExists()
        }

    @Test
    fun anOutletHasOneGripThatMovesItAnyWay() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.outletWall)
            onNodeWithText("Outlet").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            assertEquals(listOf("Opening position"), gripNames())
            onNodeWithText("Width").assertExists()
            onNodeWithText("Sill height").assertExists()

            val before =
                viewModel.state.value.design.openings
                    .single()
            onNodeWithTag(GRIP).performTouchInput { click(center) }
            waitForIdle()
            assertEquals(before.id, viewModel.state.value.selectedOpening)

            onNodeWithTag(GRIP).performTouchInput {
                down(center)
                moveBy(Offset(40.dp.toPx(), -40.dp.toPx()))
                moveBy(Offset(20.dp.toPx(), -20.dp.toPx()))
                up()
            }
            waitForIdle()

            val after =
                viewModel.state.value.design.openings
                    .single()
            assertTrue(after.left > before.left)
            assertTrue(after.bottom > before.bottom)
            assertEquals(before.width to before.height, after.width to after.height)
        }

    @Test
    fun theOutletGripSitsToItsRightUnlessTheCanvasEndsThere() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.outletWall)
            onNodeWithText("Outlet").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
            val outlet =
                viewModel.state.value.design.openings
                    .single()

            assertTrue(gripCentreX() > screenX(viewModel, outlet.right))

            val wallWidth = viewModel.state.value.design.wall.width
            viewModel.onAction(EditorAction.SetHandle(HandleId.OpeningPosition(outlet.id), wallWidth))
            waitForIdle()

            assertTrue(gripCentreX() < screenX(viewModel, wallWidth - outlet.width))
        }

    @Test
    fun aDoorHasNoSillToSet() =
        runComposeUiTest {
            show(SampleDesigns.casingWall)

            onNodeWithText("Door").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            onNodeWithText("From left").assertExists()
            onNodeWithText("Sill height").assertDoesNotExist()
        }

    @Test
    fun tappingAnOpeningOnTheWallSelectsIt() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.casingWall)
            val size = onNodeWithTag(WALL).fetchSemanticsNode().size
            val bounds = viewModel.state.value.scene.bounds
            val viewport =
                assertNotNull(with(density) { wallViewport(bounds, size.width.toFloat(), size.height.toFloat()) })
            val inside = viewport.toScreen(Point(Length.inches(30), Length.inches(40)))

            onNodeWithTag(WALL).performTouchInput { click(Offset(inside.x, inside.y)) }
            waitForIdle()

            assertEquals(door, viewModel.state.value.selectedOpening)
            assertNull(viewModel.state.value.selection)
        }

    @Test
    fun tappingTheSelectedOutletLetsItGo() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.outletWall)
            val outlet =
                viewModel.state.value.design.openings
                    .single()
            val size = onNodeWithTag(WALL).fetchSemanticsNode().size
            val bounds = viewModel.state.value.scene.bounds
            val viewport =
                assertNotNull(with(density) { wallViewport(bounds, size.width.toFloat(), size.height.toFloat()) })
            val centre = Point(outlet.left + outlet.width / 2, outlet.bottom + outlet.height / 2)
            val inside = viewport.toScreen(centre).let { Offset(it.x, it.y) }

            onNodeWithTag(WALL).performTouchInput { click(inside) }
            waitForIdle()
            assertEquals(outlet.id, viewModel.state.value.selectedOpening)

            onNodeWithTag(WALL).performTouchInput { click(inside) }
            waitForIdle()
            assertNull(viewModel.state.value.selectedOpening)
        }

    @Test
    fun draggingAnOpeningThatIsNotSelectedSlidesIt() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.casingWall)
            val size = onNodeWithTag(WALL).fetchSemanticsNode().size
            val bounds = viewModel.state.value.scene.bounds
            val viewport =
                assertNotNull(with(density) { wallViewport(bounds, size.width.toFloat(), size.height.toFloat()) })
            val inside = viewport.toScreen(Point(Length.inches(20), Length.inches(20))).let { Offset(it.x, it.y) }

            onNodeWithTag(WALL).performTouchInput {
                down(inside)
                moveTo(inside + Offset(40.dp.toPx(), 0f))
                moveTo(inside + Offset(80.dp.toPx(), 0f))
                up()
            }
            waitForIdle()

            val moved =
                viewModel.state.value.design
                    .opening(door)!!
            assertTrue(moved.left > Length.inches(12))
            assertEquals(OpeningKind.DOOR.defaultWidth, moved.width)
            assertNull(viewModel.state.value.selectedOpening)
            viewModel.onAction(EditorAction.Undo)
            assertEquals(
                Length.inches(12),
                viewModel.state.value.design
                    .opening(door)!!
                    .left,
            )
        }

    @Test
    fun pressingTheInnerHalfOfAnEdgeGripDragsThatEdge() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.casingWall)
            onNodeWithText("Window").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
            val towardsMiddle =
                mapOf(
                    "Opening sill height" to Offset(0f, -1f),
                    "Opening height" to Offset(0f, 1f),
                    "Opening width" to Offset(-1f, 0f),
                )

            for ((name, inward) in towardsMiddle) {
                val grip = onNode(hasTestTag(GRIP) and hasContentDescription(name))
                grip.performTouchInput {
                    down(center + inward * 6.dp.toPx())
                    moveBy(inward * 40.dp.toPx())
                }
                waitForIdle()

                val dragging = viewModel.state.value.dragging
                assertEquals(name, dragging?.displayName)
                onNodeWithTag(WALL).performTouchInput { up() }
                viewModel.onAction(EditorAction.Undo)
                waitForIdle()
            }
        }

    @Test
    fun theSteppersResizeTheSelectedOpening() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.casingWall)
            onNodeWithText("Door").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            onNodeWithContentDescription("Increase width").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            val resized =
                viewModel.state.value.design
                    .opening(door)!!
            assertEquals(OpeningKind.DOOR.defaultWidth + Length.inches(0, 1, 8), resized.width)
            assertEquals(Length.inches(12), resized.left)
        }

    @Test
    fun pickingAColorPaintsTheOpening() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.casingWall)
            onNodeWithText("Door").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
            val before =
                viewModel.state.value.design
                    .opening(door)!!
                    .color

            onNode(hasContentDescription("Sage") and hasAnyAncestor(hasTestTag(OPENING_SETTINGS)))
                .performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            assertEquals(
                Rgb(0xB7C4A8),
                viewModel.state.value.design
                    .opening(door)!!
                    .color,
            )
            assertTrue(before != Rgb(0xB7C4A8))
        }

    @Test
    fun addingADoorSelectsIt() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.chairRailWall)

            onNodeWithTag(ADD_BUTTON).performClick()
            onNodeWithContentDescription("Add door").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            assertEquals(door, viewModel.state.value.selectedOpening)
            onNodeWithTag(OPENING_SETTINGS).assertExists()
        }

    @Test
    fun deletingTheSelectedOpeningRemovesIt() =
        runComposeUiTest {
            val viewModel = show(SampleDesigns.casingWall)
            onNodeWithText("Window").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            onNodeWithText("Delete").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            assertEquals(
                listOf(door),
                viewModel.state.value.design.openings
                    .map { it.id },
            )
            assertNull(viewModel.state.value.selectedOpening)
            viewModel.onAction(EditorAction.Undo)
            assertEquals(2, viewModel.state.value.design.openings.size)
        }

    private fun Ui.show(design: WallDesign): WallEditorViewModel {
        val viewModel = WallEditorViewModel(design)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            back.Provide {
                DesignScreen(
                    state = state,
                    onAction = viewModel::onAction,
                    onWallSize = {},
                    onCutList = {},
                    onDimension = {},
                    onCustom = { _, _ -> },
                    hints = InMemoryHints(Hint.DRAG),
                )
            }
        }
        waitForIdle()
        return viewModel
    }

    private fun Ui.gripCentreX(): Float =
        onNodeWithTag(GRIP)
            .fetchSemanticsNode()
            .boundsInRoot.center.x -
            onNodeWithTag(WALL)
                .fetchSemanticsNode()
                .boundsInRoot.left

    private fun Ui.screenX(
        viewModel: WallEditorViewModel,
        x: Length,
    ): Float {
        val size = onNodeWithTag(WALL).fetchSemanticsNode().size
        val bounds = viewModel.state.value.scene.bounds
        val viewport =
            assertNotNull(with(density) { wallViewport(bounds, size.width.toFloat(), size.height.toFloat()) })
        return viewport.toScreen(Point(x, Length.Zero)).x
    }

    private fun Ui.gripNames(): List<String> =
        onAllNodesWithTag(GRIP).fetchSemanticsNodes().map {
            it.config[SemanticsProperties.ContentDescription].single()
        }
}
