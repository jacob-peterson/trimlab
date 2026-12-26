package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.ui.canvas.sizeScaledTo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class RoomPhoto(
    val image: ImageBitmap,
    val corners: PhotoCorners,
    val foreground: ImageBitmap?,
    val light: RoomLight,
)

@Composable
internal fun rememberRoomPhoto(
    image: ImageBitmap,
    corners: PhotoCorners,
    foreground: ImageBitmap?,
): RoomPhoto {
    val light = rememberRoomLight(image, corners, foreground)
    return remember(image, corners, foreground, light) { RoomPhoto(image, corners, foreground, light) }
}

private class FinishedPicture(
    val scene: Scene,
    val room: RoomPhoto,
    val image: ImageBitmap,
)

@Composable
internal fun rememberFinishedPicture(
    scene: Scene,
    room: RoomPhoto,
    longSide: Float,
    settled: Boolean,
): ImageBitmap? {
    val density = LocalDensity.current
    val dispatcher = LocalPictureDispatcher.current
    val measured = longSide > 0f
    val side = PictureSides.firstOrNull { it >= longSide } ?: PictureSides.last()
    var finished by remember { mutableStateOf<FinishedPicture?>(null) }
    LaunchedEffect(scene, room, side, settled, measured) {
        if (!settled || !measured) return@LaunchedEffect
        val image =
            withContext(dispatcher) {
                val scale = side / longSide
                pictureOf(room.image.sizeScaledTo(side), Density(density.density * scale, density.fontScale)) {
                    drawPhotoWall(scene, room)
                }
            }
        finished = FinishedPicture(scene, room, image)
    }
    return finished?.takeIf { it.scene == scene && it.room == room }?.image
}

internal val LocalPictureDispatcher = staticCompositionLocalOf<CoroutineDispatcher> { Dispatchers.Default }

private val PictureSides = listOf(512f, 1024f, 2048f, 4096f)
