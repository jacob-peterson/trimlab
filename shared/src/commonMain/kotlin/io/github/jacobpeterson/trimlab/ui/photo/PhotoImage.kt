package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.measure.PhotoPoint
import io.github.jacobpeterson.trimlab.scene.view.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.view.ScreenQuad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

@Composable
internal fun rememberImage(encoded: ByteArray?): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, encoded) {
        value =
            withContext(Dispatchers.Default) { encoded?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() } }
    }
    return image
}

internal fun PhotoCorners.on(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
): ScreenQuad {
    fun PhotoPoint.placed() = ScreenPoint((left + across * width).toFloat(), (top + down * height).toFloat())
    return ScreenQuad(topLeft.placed(), topRight.placed(), bottomRight.placed(), bottomLeft.placed())
}

internal val StartingCorners =
    PhotoCorners(
        topLeft = PhotoPoint(0.15, 0.2),
        topRight = PhotoPoint(0.85, 0.2),
        bottomRight = PhotoPoint(0.85, 0.8),
        bottomLeft = PhotoPoint(0.15, 0.8),
    )
