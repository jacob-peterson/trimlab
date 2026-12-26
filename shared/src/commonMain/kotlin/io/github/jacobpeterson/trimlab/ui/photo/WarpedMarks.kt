package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.view.Homography
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.scene.view.between
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.WallMarks
import io.github.jacobpeterson.trimlab.ui.canvas.drawMarks
import io.github.jacobpeterson.trimlab.ui.canvas.drawOutline
import io.github.jacobpeterson.trimlab.ui.canvas.toComposeRect
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.sqrt
import io.github.jacobpeterson.trimlab.layout.Rect as WallArea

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

@Preview
@Composable
private fun WarpedMarksPreview() =
    TrimLabPreview {
        val marks = WallMarks(emptyList(), SampleDesigns.chairRail, emptySet())
        Box(Modifier.size(400.dp, 300.dp)) {
            WarpedMarks(SampleDesigns.state().scene, marks, grayPhoto(), StartingCorners, zoom = 1f)
        }
    }
