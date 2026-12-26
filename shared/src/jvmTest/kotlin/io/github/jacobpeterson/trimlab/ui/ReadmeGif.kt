package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.LocalSystemTheme
import androidx.compose.ui.SystemTheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.ui.canvas.wallViewport
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.Hint
import io.github.jacobpeterson.trimlab.ui.design.InMemoryHints
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.layers.ADD_BUTTON
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import androidx.compose.ui.test.DesktopComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class ReadmeGif {
    private val frames = File("build/readme-gif")
    private var frame = 0

    @Test
    fun panelTrimsThenTheCutList() =
        runDesktopComposeUiTest(WIDTH * SCALE, HEIGHT * SCALE) {
            frames.deleteRecursively()
            frames.mkdirs()
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            setContent { Phone(viewModel) }
            mainClock.autoAdvance = false
            hold(PAUSE)

            add(TrimKind.PICTURE_FRAME)
            drag(viewModel, HandleId.Of(viewModel.selected(), Measurement.SIDE_MARGIN), Length.inches(8))
            drag(viewModel, HandleId.Of(viewModel.selected(), Measurement.BOX_GAP), Length.inches(4))
            repeat(3) { tap { onNodeWithContentDescription("Undo") } }

            add(TrimKind.BOARD_AND_BATTEN)
            drag(viewModel, HandleId.Of(viewModel.selected(), Measurement.BATTEN_SPACING), Length.inches(8))

            add(TrimKind.SHIPLAP)
            tap { onNodeWithText("Above rail").scrolledTo(this) }
            drag(viewModel, HandleId.Of(viewModel.selected(), Measurement.BOARD_FACE), Length.inches(3))

            onNodeWithContentDescription("More").performClick()
            mainClock.advanceTimeBy(PAUSE)
            tap { onNodeWithText("Cut list") }
            hold(PAUSE * 3)
        }

    private fun Ui.add(kind: TrimKind) {
        tap { onNodeWithTag(ADD_BUTTON) }
        tap { onNodeWithContentDescription("Add ${kind.displayName.lowercase()}").scrolledTo(this) }
        hold(PAUSE)
    }

    private fun Ui.tap(node: Ui.() -> SemanticsNodeInteraction) {
        node().performClick()
        hold(PAUSE)
    }

    private fun Ui.drag(
        viewModel: WallEditorViewModel,
        handle: HandleId,
        by: Length,
    ) {
        val state = viewModel.state.value
        val wall = onNodeWithTag(WALL).fetchSemanticsNode()
        val viewport =
            with(density) { wallViewport(state.frame, wall.size.width.toFloat(), wall.size.height.toFloat()) }
                ?: return
        val grip = state.scene.handles.single { it.id == handle }
        val start = viewport.toScreen(grip.at).let { Offset(it.x, it.y) }
        val shift = viewport.toScreen(by)
        val along = if (grip.axis == Axis.HORIZONTAL) Offset(shift, 0f) else Offset(0f, -shift)
        onNodeWithTag(WALL).performTouchInput { down(start) }
        for (step in 1..DRAG_STEPS) {
            onNodeWithTag(WALL).performTouchInput { moveTo(start + along * (step.toFloat() / DRAG_STEPS)) }
            shoot()
        }
        onNodeWithTag(WALL).performTouchInput { up() }
        hold(PAUSE)
    }

    private fun SemanticsNodeInteraction.scrolledTo(ui: Ui): SemanticsNodeInteraction {
        ui.mainClock.autoAdvance = true
        performScrollTo()
        ui.mainClock.autoAdvance = false
        return this
    }

    private fun Ui.hold(millis: Long) {
        repeat((millis / FRAME_MILLIS).toInt()) { shoot() }
    }

    private fun Ui.shoot() {
        mainClock.advanceTimeBy(FRAME_MILLIS)
        waitForIdle()
        val image = onAllNodes(isRoot()).onFirst().captureToImage().toAwtImage()
        ImageIO.write(image, "png", File(frames, "frame-%04d.png".format(frame++)))
    }

    private fun WallEditorViewModel.selected() = checkNotNull(state.value.selection)

    private companion object {
        const val WIDTH = 400
        const val HEIGHT = 820
        const val SCALE = 2
        const val FRAME_MILLIS = 50L
        const val PAUSE = 600L
        const val DRAG_STEPS = 16
    }
}

@Suppress("DEPRECATION")
@OptIn(InternalComposeUiApi::class)
@Composable
private fun Phone(viewModel: WallEditorViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalDensity provides Density(2f), LocalSystemTheme provides SystemTheme.Light) {
        SystemBack().Provide {
            TrimLabApp(state, viewModel::onAction, InMemoryHints(Hint.DRAG))
        }
    }
}

@Preview(widthDp = 400, heightDp = 820)
@Composable
private fun PhonePreview() = Phone(WallEditorViewModel(SampleDesigns.chairRailWall))
