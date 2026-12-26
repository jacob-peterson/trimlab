package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.view.Cover
import io.github.jacobpeterson.trimlab.scene.view.DepthMap
import io.github.jacobpeterson.trimlab.scene.view.WallHole
import io.github.jacobpeterson.trimlab.scene.view.withItsCasing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

fun interface PhotoFinder {
    suspend fun find(photo: WallPhoto): FoundInPhoto?
}

class FoundInPhoto(
    val foreground: ByteArray,
    val openings: List<WallHole> = emptyList(),
)

internal class DepthFinder(
    private val depthOf: (image: ByteArray) -> DepthMap?,
) : PhotoFinder {
    private val measuring = Mutex()
    private var measured: MeasuredPhoto? = null

    override suspend fun find(photo: WallPhoto): FoundInPhoto? =
        withContext(Dispatchers.Default) {
            val depth = depthIn(photo.image) ?: return@withContext null
            val wall = photo.corners.on(left = 0f, top = 0f, width = 1f, height = 1f)
            val cover = depth.coverInFrontOf(wall) ?: return@withContext null
            val pixels =
                photo.image
                    .decodeToImageBitmap()
                    .shrunk()
                    .toPixels()
            FoundInPhoto(
                foreground = coverImage(cover.sharpenedTo(pixels)).toPng(),
                openings = depth.holesIn(wall).map { it.withItsCasing(pixels, wall) },
            )
        }

    private suspend fun depthIn(image: ByteArray): DepthMap? =
        measuring.withLock {
            val known = measured?.takeIf { it.image === image }
            (known ?: depthOf(image)?.let { MeasuredPhoto(image, it) }?.also { measured = it })?.depth
        }
}

private class MeasuredPhoto(
    val image: ByteArray,
    val depth: DepthMap,
)

@Composable
internal expect fun rememberPhotoFinder(): PhotoFinder?

internal expect fun coverImage(cover: Cover): ImageBitmap
