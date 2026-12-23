package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.view.Homography
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.scene.view.WarpedView
import io.github.jacobpeterson.trimlab.scene.view.between
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.WallMarks
import io.github.jacobpeterson.trimlab.ui.canvas.drawMarks
import io.github.jacobpeterson.trimlab.ui.canvas.drawOutline
import io.github.jacobpeterson.trimlab.ui.canvas.toComposeRect
import io.github.jacobpeterson.trimlab.ui.canvas.toOffset
import io.github.jacobpeterson.trimlab.ui.photo.PhotoWall
import io.github.jacobpeterson.trimlab.ui.photo.PhotoZoom
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import io.github.jacobpeterson.trimlab.ui.photo.fittedIn
import io.github.jacobpeterson.trimlab.ui.photo.grayPhoto
import io.github.jacobpeterson.trimlab.ui.photo.on
import io.github.jacobpeterson.trimlab.ui.photo.toMatrix
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.sqrt

@Composable
internal fun EditablePhoto(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    photo: ImageBitmap,
    corners: PhotoCorners,
    modifier: Modifier = Modifier,
    foreground: ImageBitmap? = null,
    highlight: Dimension? = null,
    onDimension: (Dimension) -> Unit = {},
) {
    var zoom by remember(photo) { mutableStateOf(PhotoZoom()) }
    val change = rememberTweenedScene(state)
    val drawn = change.from.between(change.to, change.progress) ?: change.to

    WallControls(
        state = state.withoutHiddenLayers(),
        onAction = onAction,
        view = { space ->
            val shown = photo.fittedIn(space.toSize())
            val placed = corners.on(shown.left, shown.top, shown.width, shown.height)
            WarpedView.onto(placed.map { zoom.zoomed(it.toOffset()).toScreenPoint() }, state.scene.bounds)
        },
        modifier =
            modifier.clipToBounds().pointerInput(photo) {
                pinches { by, pan, around -> zoom = zoom.changedBy(by, pan, around, size.toSize()) }
            },
        handles = drawn.handles,
        highlight = highlight,
        onDimension = onDimension,
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = zoom.scale
                scaleY = zoom.scale
                translationX = zoom.offset.x
                translationY = zoom.offset.y
            },
        ) {
            PhotoWall(drawn, state.design.units, photo, corners, Modifier.fillMaxSize(), foreground)
            WarpedMarks(state, drawn, photo, corners, zoom.scale)
        }
    }
}

@Composable
private fun WarpedMarks(
    state: EditorState,
    scene: Scene,
    photo: ImageBitmap,
    corners: PhotoCorners,
    zoom: Float,
) = Canvas(Modifier.fillMaxSize()) {
    val shown = photo.fittedIn(size)
    val placed = corners.on(shown.left, shown.top, shown.width, shown.height)
    val viewport = Viewport.fitting(scene.bounds, size.width, size.height) ?: return@Canvas
    val wall = viewport.toScreen(scene.bounds)
    val warp = Homography.between(wall, placed) ?: return@Canvas
    val strokeScale = sqrt(wall.width * wall.height / placed.area).toFloat() / zoom
    withTransform({ transform(warp.toMatrix()) }) {
        val marks = WallMarks(state.guidedHandles, state.selection, state.layersWithProblems)
        drawMarks(scene, viewport, marks, strokeScale)
        scene.openings.firstOrNull { it.id == state.selectedOpening }?.let {
            drawOutline(Path().apply { addRect(viewport.toScreen(it.rect).toComposeRect()) }, strokeScale)
        }
    }
}

private fun EditorState.withoutHiddenLayers(): EditorState {
    val hidden = design.layers.filter { !it.overPhoto && it.id != selection }.mapTo(mutableSetOf()) { it.id }
    return copy(scene = scene.without(hidden))
}

@Preview
@Composable
private fun EditablePhotoPreview() =
    TrimLabPreview {
        EditablePhoto(
            SampleDesigns.state(SampleDesigns.pictureFrameWall, selection = SampleDesigns.pictureFrames),
            onAction = {},
            photo = grayPhoto(),
            corners = StartingCorners,
            modifier = Modifier.size(400.dp, 300.dp),
        )
    }

@Preview
@Composable
private fun WarpedMarksPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(selection = SampleDesigns.chairRail)
        Box(Modifier.size(400.dp, 300.dp)) { WarpedMarks(state, state.scene, grayPhoto(), StartingCorners, zoom = 1f) }
    }
