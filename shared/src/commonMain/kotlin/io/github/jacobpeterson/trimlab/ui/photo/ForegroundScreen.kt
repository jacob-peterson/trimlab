package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.view.ScreenQuad
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.LocalPictureDispatcher
import io.github.jacobpeterson.trimlab.ui.components.AppIcon
import io.github.jacobpeterson.trimlab.ui.components.ScreenHeader
import io.github.jacobpeterson.trimlab.ui.components.bottomInsetPadding
import io.github.jacobpeterson.trimlab.ui.theme.OnWallColors
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

@Composable
internal fun ForegroundScreen(
    scene: Scene,
    units: UnitSystem,
    photo: WallPhoto,
    onDone: (foreground: ByteArray) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    finder: PhotoFinder? = null,
) {
    val dispatcher = LocalPictureDispatcher.current
    val image = rememberImage(photo.image)
    val found = rememberImage(photo.foreground)
    if (image == null || (found == null && photo.foreground != null)) {
        ScreenHeader(IN_FRONT, onCancel, modifier.padding(contentPadding))
        return
    }
    ForegroundScreen(
        scene,
        units,
        image,
        photo.corners,
        found,
        { painted -> onDone(withContext(dispatcher) { painted.toPng() }) },
        onCancel,
        modifier,
        contentPadding,
        finder?.let { { withContext(dispatcher) { it.find(photo)?.foreground?.decodeToImageBitmap() } } },
    )
}

@Composable
private fun ForegroundScreen(
    scene: Scene,
    units: UnitSystem,
    photo: ImageBitmap,
    corners: PhotoCorners,
    found: ImageBitmap?,
    onDone: suspend (ImageBitmap) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
    find: (suspend () -> ImageBitmap?)? = null,
) {
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var finding by remember { mutableStateOf(false) }
    var steps by remember { mutableStateOf(emptyList<PaintingStep>()) }
    var brush by remember { mutableStateOf(Brush.PAINT) }
    val foreground = remember(photo, found, steps) { found.paintedOver(photo, steps) }
    val sides = Modifier.padding(contentPadding)
    Column(modifier.bottomInsetPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader(IN_FRONT, onCancel, sides)
        Text(
            "Paint over the couch or anything else in front of the wall, and the trim goes behind it. " +
                "Zoom in with two fingers to follow an edge.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = sides,
        )
        PaintedPhoto(
            photo = photo,
            foreground = foreground,
            corners = corners,
            brush = brush,
            onStroke = { steps += it },
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { still ->
            PhotoWall(scene, units, photo, corners, Modifier.fillMaxSize().graphicsLayer(), foreground, still = still)
        }
        Row(
            sides.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Brush.entries.forEach {
                FilterChip(selected = brush == it, onClick = { brush = it }, label = { Text(it.label) })
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { steps = steps.dropLast(1) }, enabled = steps.isNotEmpty()) {
                AppIcon(AppIcon.UNDO, "Undo")
            }
            TextButton(onClick = { steps += PaintingStep.StartOver() }) { Text("Clear") }
        }
        Row(
            sides.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (find != null) {
                TextButton(
                    onClick = {
                        finding = true
                        scope.launch {
                            find()?.let { steps += PaintingStep.StartOver(it) }
                            finding = false
                        }
                    },
                    enabled = !finding,
                ) { Text(if (finding) "Looking…" else FIND) }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    saving = true
                    scope.launch {
                        onDone(foreground)
                        saving = false
                    }
                },
                enabled = steps.isNotEmpty() && !saving,
            ) { Text("Done") }
        }
    }
}

@Composable
private fun PaintedPhoto(
    photo: ImageBitmap,
    foreground: ImageBitmap,
    corners: PhotoCorners,
    brush: Brush,
    onStroke: (PaintingStep.Stroke) -> Unit,
    modifier: Modifier = Modifier,
    wall: @Composable (still: Boolean) -> Unit,
) {
    var zoom by remember { mutableStateOf(PhotoZoom()) }
    var painting by remember { mutableStateOf<PaintingStep.Stroke?>(null) }
    val still by remember { derivedStateOf { painting == null } }
    val currentBrush by rememberUpdatedState(brush)
    val finish by rememberUpdatedState(onStroke)
    Box(
        modifier
            .clipToBounds()
            .testTag(PAINTED_PHOTO)
            .pointerInput(photo) {
                val shown = photo.fittedIn(size.toSize())

                fun onPhoto(point: Offset): Offset {
                    val place = zoom.unzoomed(point)
                    return Offset((place.x - shown.left) / shown.width, (place.y - shown.top) / shown.height)
                }
                paintOrZoom(
                    onStart = {
                        val width = BrushWidth.toPx() / zoom.scale / shown.width
                        painting = PaintingStep.Stroke(currentBrush, width, listOf(onPhoto(it)))
                    },
                    onMove = { point -> painting = painting?.let { it.copy(points = it.points + onPhoto(point)) } },
                    onEnd = {
                        painting?.let(finish)
                        painting = null
                    },
                    onCancel = { painting = null },
                    onZoom = { by, pan, around -> zoom = zoom.changedBy(by, pan, around, size.toSize()) },
                )
            },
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
            wall(still)
            Canvas(Modifier.fillMaxSize()) {
                val shown = photo.fittedIn(size)
                val wall = corners.on(shown.left, shown.top, shown.width, shown.height).toPath()
                clipPath(wall) {
                    drawFilling(shown, foreground, alpha = TINT, colorFilter = ColorFilter.tint(OnWallColors.accent))
                }
                painting?.let {
                    val color = if (it.brush == Brush.ERASE) OnWallColors.surface else OnWallColors.accent
                    drawStroke(it, shown, color.copy(alpha = TINT))
                }
            }
        }
    }
}

private suspend fun PointerInputScope.paintOrZoom(
    onStart: (Offset) -> Unit,
    onMove: (Offset) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
    onZoom: (by: Float, pan: Offset, around: Offset) -> Unit,
) = awaitEachGesture {
    val finger = awaitFirstDown()
    finger.consume()
    onStart(finger.position)
    var zooming = false
    while (true) {
        val event = awaitPointerEvent()
        val down = event.changes.filter { it.pressed }
        if (down.isEmpty()) break
        if (down.size > 1) {
            if (!zooming) onCancel()
            zooming = true
            onZoom(event.calculateZoom(), event.calculatePan(), event.calculateCentroid(useCurrent = false))
        } else if (!zooming) {
            onMove(down.single().position)
        }
        event.changes.forEach { it.consume() }
    }
    if (!zooming) onEnd()
}

private fun ScreenQuad.toPath() =
    Path().apply {
        corners.forEachIndexed { index, corner ->
            if (index == 0) moveTo(corner.x, corner.y) else lineTo(corner.x, corner.y)
        }
        close()
    }

internal const val FIND = "Find for me"
internal const val PAINTED_PHOTO = "painted photo"

private const val TINT = 0.45f
private val BrushWidth: Dp = 32.dp

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun ForegroundScreenPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.pictureFrameWall)
        val photo = grayPhoto()
        val couch =
            remember(photo) {
                null.paintedOver(
                    photo,
                    listOf(PaintingStep.Stroke(Brush.PAINT, 0.2f, listOf(Offset(0.35f, 0.75f), Offset(0.65f, 0.75f)))),
                )
            }
        ForegroundScreen(
            state.scene,
            state.design.units,
            photo,
            StartingCorners,
            couch,
            onDone = {},
            onCancel = {},
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            find = { couch },
        )
    }
