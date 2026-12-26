package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.view.ScreenQuad
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.toOffset
import io.github.jacobpeterson.trimlab.ui.components.ScreenHeader
import io.github.jacobpeterson.trimlab.ui.components.bottomInsetPadding
import io.github.jacobpeterson.trimlab.ui.theme.OnWallColors
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.roundToInt

@Composable
internal fun CornersScreen(
    scene: Scene,
    units: UnitSystem,
    photo: WallPhoto,
    onDone: (PhotoCorners) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val image = rememberImage(photo.image)
    if (image == null) {
        ScreenHeader(CORNERS_TITLE, onCancel, modifier.padding(contentPadding))
        return
    }
    CornersScreen(scene, units, image, photo.corners, onDone, onCancel, modifier, contentPadding)
}

@Composable
private fun CornersScreen(
    scene: Scene,
    units: UnitSystem,
    photo: ImageBitmap,
    initial: PhotoCorners,
    onDone: (PhotoCorners) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
) {
    var corners by remember(initial) { mutableStateOf(initial) }
    var dragged by remember { mutableStateOf<PhotoCorner?>(null) }
    val sides = Modifier.padding(contentPadding)
    Column(modifier.bottomInsetPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader(CORNERS_TITLE, onCancel, sides)
        Text(
            if (corners.holdAWall) {
                "Drag each dot onto a corner of the wall, where it meets the ceiling and the floor."
            } else {
                "The corners cross. Drag them apart until the outline comes back."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = sides,
        )
        Box(Modifier.fillMaxWidth().weight(1f)) {
            PhotoWall(
                scene,
                units,
                photo,
                corners,
                Modifier.fillMaxSize(),
                opacity = SEE_THROUGH,
                still = dragged == null,
            )
            if (corners.holdAWall) WallOutline(photo, corners)
            CornerDots(
                photo = photo,
                corners = corners,
                dragged = dragged,
                onDrag = { dragged = it },
                onMove = { corner, across, down -> corners = corners.moved(corner, across, down) },
            )
            dragged?.let { corner ->
                val aside = if (corner == PhotoCorner.TOP_LEFT) Alignment.TopEnd else Alignment.TopStart
                Loupe(photo, corners, corner, Modifier.align(aside).padding(8.dp))
            }
        }
        Row(
            sides.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            Button(onClick = { onDone(corners) }, enabled = corners.holdAWall) { Text("Done") }
        }
    }
}

@Composable
private fun WallOutline(
    photo: ImageBitmap,
    corners: PhotoCorners,
) = Canvas(Modifier.fillMaxSize()) {
    val shown = photo.fittedIn(size)
    drawOutline(corners.on(shown.left, shown.top, shown.width, shown.height))
}

@Composable
private fun CornerDots(
    photo: ImageBitmap,
    corners: PhotoCorners,
    dragged: PhotoCorner?,
    onDrag: (PhotoCorner?) -> Unit,
    onMove: (corner: PhotoCorner, across: Double, down: Double) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val shown = photo.fittedIn(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()))
    val area by rememberUpdatedState(shown)
    val move by rememberUpdatedState(onMove)
    PhotoCorner.entries.forEach { corner ->
        val point = corners[corner]
        Box(
            Modifier
                .offset {
                    val reach = DotReach.toPx() / 2
                    IntOffset(
                        (shown.left + point.across * shown.width - reach).roundToInt(),
                        (shown.top + point.down * shown.height - reach).roundToInt(),
                    )
                }.size(DotReach)
                .semantics {
                    contentDescription = corner.description
                    customActions = nudges { across, down -> move(corner, across, down) }
                }.pointerInput(corner) {
                    detectDragGestures(
                        onDragStart = { onDrag(corner) },
                        onDragEnd = { onDrag(null) },
                        onDragCancel = { onDrag(null) },
                    ) { change, by ->
                        change.consume()
                        move(corner, (by.x / area.width).toDouble(), (by.y / area.height).toDouble())
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (corner != dragged) {
                Box(
                    Modifier
                        .size(DotSize)
                        .background(OnWallColors.accent, CircleShape)
                        .border(2.dp, OnWallColors.surface, CircleShape),
                )
            }
        }
    }
}

private fun nudges(move: (across: Double, down: Double) -> Unit): List<CustomAccessibilityAction> {
    fun nudge(
        label: String,
        across: Double,
        down: Double,
    ) = CustomAccessibilityAction(label) {
        move(across, down)
        true
    }
    return listOf(
        nudge("Move left", -NUDGE, 0.0),
        nudge("Move right", NUDGE, 0.0),
        nudge("Move up", 0.0, -NUDGE),
        nudge("Move down", 0.0, NUDGE),
    )
}

@Composable
private fun Loupe(
    photo: ImageBitmap,
    corners: PhotoCorners,
    corner: PhotoCorner,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier
            .size(LoupeSize)
            .clip(CircleShape)
            .background(Color.Black)
            .border(2.dp, OnWallColors.surface, CircleShape)
            .testTag(LOUPE),
    ) {
        val magnified = photo.magnifiedTo(LoupeSpan.toPx())
        val point = corners[corner]
        val origin =
            center - Offset((point.across * magnified.width).toFloat(), (point.down * magnified.height).toFloat())
        drawImage(
            photo,
            dstOffset = IntOffset(origin.x.roundToInt(), origin.y.roundToInt()),
            dstSize = IntSize(magnified.width.roundToInt(), magnified.height.roundToInt()),
        )
        drawOutline(corners.on(origin.x, origin.y, magnified.width, magnified.height))
    }
}

private fun DrawScope.drawOutline(wall: ScreenQuad) {
    val edges = wall.corners.map { it.toOffset() }
    (edges + edges.first()).zipWithNext().forEach { (from, to) ->
        drawLine(OnWallColors.accent, from, to, 2.dp.toPx())
    }
}

private fun ImageBitmap.magnifiedTo(longSide: Float): Size {
    val scale = longSide / maxOf(width, height)
    return Size(width * scale, height * scale)
}

internal const val LOUPE = "loupe"

private const val CORNERS_TITLE = "Place the wall's corners"
private const val SEE_THROUGH = 0.6f
private const val NUDGE = 0.01
private val DotReach = 48.dp
private val DotSize = 20.dp
private val LoupeSize = 128.dp
private val LoupeSpan = 1600.dp

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun CornersScreenPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.pictureFrameWall)
        CornersScreen(
            state.scene,
            state.design.units,
            grayPhoto(),
            StartingCorners,
            onDone = {},
            onCancel = {},
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }

@Preview
@Composable
private fun WallOutlinePreview() = TrimLabPreview { WallOutline(grayPhoto(), StartingCorners) }

@Preview
@Composable
private fun LoupePreview() = TrimLabPreview { Loupe(grayPhoto(), StartingCorners, PhotoCorner.TOP_LEFT) }
