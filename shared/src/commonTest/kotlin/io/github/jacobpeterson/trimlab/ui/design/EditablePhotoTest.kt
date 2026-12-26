package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.PhotoPoint
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.view.WarpedView
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.canvas.toOffset
import io.github.jacobpeterson.trimlab.ui.components.WALL
import io.github.jacobpeterson.trimlab.ui.photo.on
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class EditablePhotoTest : ComposeUiTest() {
    private val leaning =
        PhotoCorners(PhotoPoint(0.1, 0.1), PhotoPoint(0.9, 0.3), PhotoPoint(0.9, 0.7), PhotoPoint(0.1, 0.9))
    private val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
    private val state get() = viewModel.state.value

    @Test
    fun tappingTrimOnThePhotoSelectsItAndTheWallLetsItGo() =
        runComposeUiTest {
            show()

            tap(railAt(Length.inches(120)))
            assertEquals(SampleDesigns.chairRail, state.selection)
            onNode(hasTestTag(GRIP)).assertExists()

            tap(Point(Length.inches(120), Length.inches(70)))
            assertNull(state.selection)
        }

    @Test
    fun theRailFollowsTheFingerThroughThePerspective() =
        runComposeUiTest {
            show()
            val start = railAt(Length.inches(20))
            val end = start.copy(y = start.y + Length.inches(12))

            drag(start, end)

            assertNear(end.y, railHeight())
            assertTrue(state.canUndo)
        }

    @Test
    fun aTrimHiddenFromThePhotoIsNotInTheWay() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.SetOverPhoto(Surface.Layer(SampleDesigns.chairRail), false))
            show()
            val before = railHeight()
            val rail = railAt(Length.inches(120))

            tap(rail)
            drag(rail, rail.copy(y = rail.y + Length.inches(15)))

            assertNull(state.selection)
            assertEquals(before, railHeight())
        }

    @Test
    fun aDoorIsMovedOntoTheOneInThePhoto() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.AddOpening(OpeningKind.DOOR))
            show()
            val door =
                state.design.openings
                    .single()
            val start = Point(door.left + door.width / 2, Length.inches(60))

            drag(start, start.copy(x = start.x - Length.inches(15)))

            assertNear(
                door.left - Length.inches(15),
                state.design.openings
                    .single()
                    .left,
            )
        }

    @Test
    fun theWallsOwnSizeIsNotDraggedOnThePhoto() =
        runComposeUiTest {
            show()

            assertTrue(state.scene.handles.any { it.id == HandleId.WallWidth })
            onNode(hasTestTag(GRIP)).assertDoesNotExist()
        }

    @Test
    fun aPinchZoomsInAndTheTrimStaysUnderTheFinger() =
        runComposeUiTest {
            show()
            viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail))
            waitForIdle()
            val before = gripCentre()

            onNodeWithTag(WALL).performTouchInput {
                pinch(
                    center - Offset(20f, 0f),
                    center - Offset(60f, 0f),
                    center + Offset(20f, 0f),
                    center + Offset(60f, 0f),
                )
            }
            waitForIdle()

            assertEquals(SampleDesigns.chairRail, state.selection)
            val middle = Offset(density.run { 150.dp.toPx() }, density.run { 112.5.dp.toPx() })
            assertTrue((gripCentre() - middle).getDistance() >= (before - middle).getDistance())
            onNodeWithTag(WALL).performTouchInput { click(gripCentre() + Offset(40f, 0f)) }
        }

    private fun Ui.gripCentre() = onNode(hasTestTag(GRIP)).fetchSemanticsNode().boundsInRoot.center

    private fun railAt(x: Length) = Point(x, railHeight())

    private fun railHeight() =
        (assertNotNull(state.design.layer(SampleDesigns.chairRail)).spec as ChairRail).centerHeight

    private fun Ui.onScreen(point: Point): Offset {
        val (width, height) = with(density) { 300.dp.toPx() to 225.dp.toPx() }
        return assertNotNull(WarpedView.onto(leaning.on(0f, 0f, width, height), state.scene.bounds))
            .toScreen(point)
            .toOffset()
    }

    private fun Ui.tap(point: Point) {
        val at = onScreen(point)
        onNodeWithTag(WALL).performTouchInput { click(at) }
        waitForIdle()
    }

    private fun Ui.drag(
        from: Point,
        to: Point,
    ) {
        val start = onScreen(from)
        val end = onScreen(to)
        onNodeWithTag(WALL).performTouchInput {
            down(start)
            moveTo((start + end) / 2f)
            moveTo(end)
            up()
        }
        waitForIdle()
    }

    private fun assertNear(
        expected: Length,
        actual: Length,
    ) = assertTrue(abs((expected - actual).ticks) <= Length.inches(1).ticks, "$expected but was $actual")

    private fun Ui.show() {
        val photo = ImageBitmap(400, 300)
        setContent {
            val current by viewModel.state.collectAsStateWithLifecycle()
            EditablePhoto(
                current,
                viewModel::onAction,
                photo,
                leaning,
                Modifier.size(300.dp, 225.dp).testTag(WALL),
            )
        }
        waitForIdle()
    }
}
