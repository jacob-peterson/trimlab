package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

internal data class PhotoZoom(
    val scale: Float = 1f,
    val offset: Offset = Offset.Zero,
) {
    fun zoomed(point: Offset): Offset = point * scale + offset

    fun unzoomed(point: Offset): Offset = (point - offset) / scale

    fun changedBy(
        zoom: Float,
        pan: Offset,
        around: Offset,
        space: Size,
    ): PhotoZoom {
        val next = (scale * zoom).coerceIn(1f, MAX_ZOOM)
        val moved = around + pan - (around - offset) * (next / scale)
        return PhotoZoom(
            next,
            Offset(
                moved.x.coerceIn(space.width * (1 - next), 0f),
                moved.y.coerceIn(space.height * (1 - next), 0f),
            ),
        )
    }

    private companion object {
        const val MAX_ZOOM = 8f
    }
}
