package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp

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

    fun between(
        to: PhotoZoom,
        t: Float,
    ): PhotoZoom = PhotoZoom(lerp(scale, to.scale, t), lerp(offset, to.offset, t))

    companion object {
        private const val MAX_ZOOM = 8f
        private const val ROOM = 1.2f

        fun framing(
            target: Rect,
            shown: Rect,
            space: Size,
        ): PhotoZoom {
            if (shown.isEmpty || target.isEmpty) return PhotoZoom()
            val scale =
                minOf(space.width / shown.width, space.height / (target.height * ROOM)).coerceIn(1f, MAX_ZOOM)
            return PhotoZoom(
                scale,
                Offset(
                    space.width * (1 - scale) / 2,
                    (space.height / 2 - target.center.y * scale).coerceIn(space.height * (1 - scale), 0f),
                ),
            )
        }
    }
}
