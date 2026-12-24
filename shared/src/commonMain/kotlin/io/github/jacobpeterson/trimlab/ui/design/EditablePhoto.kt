package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Point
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
import io.github.jacobpeterson.trimlab.ui.canvas.rememberTweened
import io.github.jacobpeterson.trimlab.ui.canvas.toComposeRect
import io.github.jacobpeterson.trimlab.ui.canvas.toOffset
import io.github.jacobpeterson.trimlab.ui.photo.PhotoZoom
import io.github.jacobpeterson.trimlab.ui.photo.RoomPhoto
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import io.github.jacobpeterson.trimlab.ui.photo.drawFilling
import io.github.jacobpeterson.trimlab.ui.photo.drawPhotoWall
import io.github.jacobpeterson.trimlab.ui.photo.fittedIn
import io.github.jacobpeterson.trimlab.ui.photo.grayPhoto
import io.github.jacobpeterson.trimlab.ui.photo.on
import io.github.jacobpeterson.trimlab.ui.photo.rememberFinishedPicture
import io.github.jacobpeterson.trimlab.ui.photo.rememberPhotoDescription
import io.github.jacobpeterson.trimlab.ui.photo.rememberRoomPhoto
import io.github.jacobpeterson.trimlab.ui.photo.toMatrix
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt
import io.github.jacobpeterson.trimlab.layout.Rect as WallArea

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
    val change = rememberTweenedScene(state)
    val settled = state.still && change.progress == 1f
    val drawn = if (settled) change.to else change.from.between(change.to, change.progress) ?: change.to
    var size by remember { mutableStateOf(IntSize.Zero) }
    var pinched by remember(photo) { mutableStateOf<PhotoZoom?>(null) }
    LaunchedEffect(state.selection, state.selectedOpening, size) { if (state.still) pinched = null }

    val shown = photo.fittedIn(size.toSize())
    val area = (state.selectedArea ?: state.scene.bounds).onPhoto(state.scene.bounds, corners, shown)
    val framed =
        rememberFraming(
            subject = listOf(state.selection, state.selectedOpening, photo, corners, size),
            still = state.still,
            shows = { it.zoomed(area.topLeft).y >= 0f && it.zoomed(area.bottomRight).y <= size.height },
        ) { PhotoZoom.framing(area, shown, size.toSize()) }
    val zoom =
        rememberTweened(pinched ?: framed, state.still && pinched == null) { a, b, t -> a.between(b, t) }.let {
            it.from.between(it.to, it.progress)
        }
    val latestZoom by rememberUpdatedState(zoom)
    val room = rememberRoomPhoto(photo, corners, foreground)

    WallControls(
        state = state.withoutHiddenLayers(),
        onAction = onAction,
        view = { space ->
            val shown = photo.fittedIn(space.toSize())
            val placed = corners.on(shown.left, shown.top, shown.width, shown.height)
            WarpedView.onto(placed.map { zoom.zoomed(it.toOffset()).toScreenPoint() }, state.scene.bounds)
        },
        modifier =
            modifier.clipToBounds().onSizeChanged { size = it }.pointerInput(photo) {
                pinches { by, pan, around ->
                    pinched = (pinched ?: latestZoom).changedBy(by, pan, around, this@pointerInput.size.toSize())
                }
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
            PhotoInHand(drawn, state.design.units, room, zoom.scale, settled)
            WarpedMarks(
                drawn,
                WallMarks(state.guidedHandles, state.selection, state.layersWithProblems),
                photo,
                corners,
                zoom.scale,
                opening = state.selectedOpening,
            )
        }
    }
}

@Composable
private fun PhotoInHand(
    scene: Scene,
    units: UnitSystem,
    room: RoomPhoto,
    zoom: Float,
    settled: Boolean,
) {
    val description = rememberPhotoDescription(scene, units)
    var longSide by remember { mutableStateOf(0f) }
    val finished = rememberFinishedPicture(scene, room, longSide * zoom, settled)
    val sharpness = zoom.toNearestDoubling()

    Canvas(
        Modifier.fillMaxSize().clipToBounds().onSizeChanged {
            longSide = room.image.fittedIn(it.toSize()).maxDimension
        },
        contentDescription = description,
    ) {
        if (finished != null) {
            drawFilling(room.image.fittedIn(size), finished)
        } else {
            drawPhotoWall(scene, room, zoom = sharpness, soft = false)
        }
    }
}

@Composable
internal fun WarpedMarks(
    scene: Scene,
    marks: WallMarks,
    photo: ImageBitmap,
    corners: PhotoCorners,
    zoom: Float,
    opening: OpeningId? = null,
) = Canvas(Modifier.fillMaxSize()) {
    val shown = photo.fittedIn(size)
    val placed = corners.on(shown.left, shown.top, shown.width, shown.height)
    val viewport = Viewport.fitting(scene.bounds, size.width, size.height) ?: return@Canvas
    val wall = viewport.toScreen(scene.bounds)
    val warp = Homography.between(wall, placed) ?: return@Canvas
    val strokeScale = sqrt(wall.width * wall.height / placed.area).toFloat() / zoom
    withTransform({ transform(warp.toMatrix()) }) {
        drawMarks(scene, viewport, marks, strokeScale)
        scene.openings.firstOrNull { it.id == opening }?.let {
            drawOutline(Path().apply { addRect(viewport.toScreen(it.rect).toComposeRect()) }, strokeScale)
        }
    }
}

private fun WallArea.onPhoto(
    wall: WallArea,
    corners: PhotoCorners,
    shown: Rect,
): Rect {
    val view = WarpedView.onto(corners.on(shown.left, shown.top, shown.width, shown.height), wall) ?: return shown
    val placed =
        listOf(Point(left, bottom), Point(left, top), Point(right, bottom), Point(right, top)).map {
            view.toScreen(it).toOffset()
        }
    return Rect(placed.minOf { it.x }, placed.minOf { it.y }, placed.maxOf { it.x }, placed.maxOf { it.y })
}

private fun EditorState.withoutHiddenLayers(): EditorState {
    val hidden = design.layers.filter { !it.overPhoto && it.id != selection }.mapTo(mutableSetOf()) { it.id }
    return copy(scene = scene.without(hidden))
}

private fun Float.toNearestDoubling() = 2f.pow(round(log2(this)))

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
        val marks = WallMarks(emptyList(), SampleDesigns.chairRail, emptySet())
        Box(Modifier.size(400.dp, 300.dp)) {
            WarpedMarks(SampleDesigns.state().scene, marks, grayPhoto(), StartingCorners, zoom = 1f)
        }
    }
