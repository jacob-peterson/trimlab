package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.canvas.WallMarks
import io.github.jacobpeterson.trimlab.ui.design.WarpedMarks
import io.github.jacobpeterson.trimlab.ui.photo.LocalPictureDispatcher
import io.github.jacobpeterson.trimlab.ui.photo.RoomPhoto
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import io.github.jacobpeterson.trimlab.ui.photo.drawPhotoWall
import io.github.jacobpeterson.trimlab.ui.photo.grayPhoto
import io.github.jacobpeterson.trimlab.ui.photo.pictureOf
import io.github.jacobpeterson.trimlab.ui.photo.rememberRoomPhoto
import io.github.jacobpeterson.trimlab.ui.photo.roomLight
import io.github.jacobpeterson.trimlab.ui.photo.scaledTo
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

@Composable
internal fun rememberPreviewPhoto(
    image: ImageBitmap,
    corners: PhotoCorners,
    foreground: ImageBitmap?,
): RoomPhoto {
    val small = remember(image) { image.scaledTo(PREVIEW_PHOTO_SIDE) }
    val smallForeground = remember(foreground) { foreground?.scaledTo(PREVIEW_PHOTO_SIDE) }
    return rememberRoomPhoto(small, corners, smallForeground)
}

internal fun WallPhoto.forPreview(): RoomPhoto? =
    runCatching {
        val small = image.decodeToImageBitmap().scaledTo(PREVIEW_PHOTO_SIDE)
        val smallForeground = foreground?.decodeToImageBitmap()?.scaledTo(PREVIEW_PHOTO_SIDE)
        RoomPhoto(small, corners, smallForeground, small.roomLight(corners, smallForeground))
    }.getOrNull()

@Composable
internal fun DesignPreview(
    design: WallDesign,
    scene: Scene,
    photo: RoomPhoto?,
    modifier: Modifier = Modifier,
    highlight: LayerId? = null,
    outlined: OpeningId? = null,
    ratio: Float = photo?.previewRatio ?: design.wall.previewRatio,
) {
    if (photo != null) {
        PhotoPreview(scene, photo, highlight, outlined, modifier, ratio)
    } else {
        WallCanvas(
            scene = scene,
            units = design.units,
            modifier = modifier.aspectRatio(ratio),
            selection = highlight,
            strokeScale = PREVIEW_STROKE_SCALE,
        )
    }
}

private val Wall.previewRatio: Float
    get() =
        (width.ticks.toFloat() / height.ticks.coerceAtLeast(1)).coerceIn(MIN_PREVIEW_RATIO, MAX_PREVIEW_RATIO)

private val RoomPhoto.imageRatio: Float
    get() = image.width.toFloat() / image.height

private val RoomPhoto.previewRatio: Float
    get() = maxOf(imageRatio, MIN_PHOTO_RATIO)

private fun Modifier.centerCrop(
    contentRatio: Float,
    frameRatio: Float,
): Modifier =
    if (contentRatio > frameRatio) {
        wrapContentWidth(unbounded = true).fillMaxHeight().aspectRatio(contentRatio, matchHeightConstraintsFirst = true)
    } else {
        wrapContentHeight(unbounded = true).fillMaxWidth().aspectRatio(contentRatio)
    }

@Composable
private fun PhotoPreview(
    scene: Scene,
    photo: RoomPhoto,
    highlight: LayerId?,
    outlined: OpeningId?,
    modifier: Modifier = Modifier,
    ratio: Float = photo.previewRatio,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(modifier.aspectRatio(ratio).clipToBounds()) {
        Box(Modifier.centerCrop(photo.imageRatio, ratio)) {
            Image(
                rememberPicture(scene, photo, size),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().onSizeChanged { size = it },
                contentScale = ContentScale.FillBounds,
            )
            WarpedMarks(
                scene,
                WallMarks(emptyList(), highlight, emptySet()),
                photo.image,
                photo.corners,
                zoom = 1 / PREVIEW_STROKE_SCALE,
                opening = outlined,
            )
        }
    }
}

@Composable
private fun rememberPicture(
    scene: Scene,
    photo: RoomPhoto,
    size: IntSize,
): ImageBitmap {
    val density = LocalDensity.current
    val dispatcher = LocalPictureDispatcher.current
    val picture by produceState(photo.image, scene, photo, size, density) {
        if (size.width > 0 && size.height > 0) {
            value =
                withContext(dispatcher) {
                    pictureOf(size, density) {
                        drawPhotoWall(scene, photo)
                    }
                }
        }
    }
    return picture
}

private const val PREVIEW_STROKE_SCALE = 0.5f
private const val PREVIEW_PHOTO_SIDE = 800f
private const val MIN_PREVIEW_RATIO = 1f
private const val MAX_PREVIEW_RATIO = 2.5f
private const val MIN_PHOTO_RATIO = 0.75f

@Preview(widthDp = 180)
@Composable
private fun DesignPreviewPreview() =
    TrimLabPreview {
        DesignPreview(SampleDesigns.chairRailWall, SampleDesigns.state().scene, photo = null, Modifier.fillMaxWidth())
    }

@Preview(widthDp = 180)
@Composable
private fun PhotoPreviewPreview() =
    TrimLabPreview {
        PhotoPreview(
            SampleDesigns.state().scene,
            rememberPreviewPhoto(grayPhoto(), StartingCorners, foreground = null),
            highlight = SampleDesigns.chairRail,
            outlined = null,
        )
    }
