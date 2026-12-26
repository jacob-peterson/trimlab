package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.WallPhoto

internal class DecodedPhoto(
    val image: ImageBitmap,
    val corners: PhotoCorners,
    val foreground: ImageBitmap?,
)

@Composable
internal fun rememberDecoded(photo: WallPhoto?): DecodedPhoto? {
    val image = rememberImage(photo?.image)
    val foreground = rememberImage(photo?.foreground)
    if (photo == null || image == null) return null
    return remember(image, photo.corners, foreground) { DecodedPhoto(image, photo.corners, foreground) }
}
