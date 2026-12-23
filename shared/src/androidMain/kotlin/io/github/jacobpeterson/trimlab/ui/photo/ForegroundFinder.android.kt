package io.github.jacobpeterson.trimlab.ui.photo

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import io.github.jacobpeterson.trimlab.scene.view.Cover
import kotlin.math.roundToInt

@Composable
internal actual fun rememberForegroundFinder(): ForegroundFinder? {
    val assets = LocalContext.current.applicationContext.assets
    return remember(assets) { DepthForegroundFinder(DepthModel(assets)::depthOf) }
}

internal actual fun coverImage(cover: Cover): ImageBitmap {
    val pixels =
        IntArray(cover.width * cover.height) {
            (cover.at(it % cover.width, it / cover.width) * 0xFF).roundToInt() shl ALPHA_SHIFT
        }
    return Bitmap.createBitmap(pixels, cover.width, cover.height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private const val ALPHA_SHIFT = 24
