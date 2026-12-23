package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import io.github.jacobpeterson.trimlab.measure.WallPhoto
import io.github.jacobpeterson.trimlab.scene.view.DepthMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun interface ForegroundFinder {
    suspend fun find(photo: WallPhoto): ByteArray?
}

internal class DepthForegroundFinder(
    private val depthOf: (image: ByteArray) -> DepthMap?,
) : ForegroundFinder {
    override suspend fun find(photo: WallPhoto): ByteArray? =
        withContext(Dispatchers.Default) {
            val depth = depthOf(photo.image) ?: return@withContext null
            val wall = photo.corners.on(left = 0f, top = 0f, width = 1f, height = 1f)
            depth.coverInFrontOf(wall)?.let { coverImage(depth.width, depth.height, it).toPng() }
        }
}

@Composable
internal expect fun rememberForegroundFinder(): ForegroundFinder?

internal expect fun coverImage(
    width: Int,
    height: Int,
    cover: FloatArray,
): ImageBitmap
