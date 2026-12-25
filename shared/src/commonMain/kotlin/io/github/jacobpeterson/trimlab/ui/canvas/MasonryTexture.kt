package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.scene.SceneElement.Masonry
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.color.toColor
import io.github.jacobpeterson.trimlab.ui.photo.scaledTo
import io.github.jacobpeterson.trimlab.ui.resources.Res
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.ceil

internal class MasonryTexture(
    private val name: String,
) {
    private val full by lazy { MasonryTile(load(name), FULL_BORDER) }
    private val smaller by lazy {
        generateSequence(
            MasonryTile(load("${name}_small"), FULL_BORDER / 2),
        ) { it.halved() }.take(SMALLER_SIZES).toList()
    }

    fun tileFor(pixelsAcross: Float): MasonryTile =
        if (pixelsAcross > smaller.first().width) {
            full
        } else {
            smaller.last { it.width >= pixelsAcross || it === smaller.first() }
        }

    private fun load(file: String): ImageBitmap =
        runBlocking { Res.readBytes("files/masonry/$file.jpg") }.decodeToImageBitmap()
}

internal class MasonryTile(
    val image: ImageBitmap,
    val border: Int,
) {
    val width = image.width - 2 * border
    val height = image.height - 2 * border

    fun halved() = MasonryTile(image.scaledTo(image.width / 2f), border / 2)
}

internal fun DrawScope.drawMasonry(
    viewport: Viewport,
    masonry: Masonry,
    shrunk: ScaleFactor,
) = clipPath(viewport.outlineOf(masonry.within)) {
    val wall = viewport.toScreen(masonry.within)
    val across = viewport.toScreen(TileWidth)
    val tile = masonry.material.texture.tileFor(across * minOf(shrunk.scaleX, shrunk.scaleY))
    val scale = across / tile.width
    val columns = ceil(wall.width / across).toInt()
    val rows = ceil(wall.height / (tile.height * scale)).toInt()
    val corners =
        List(rows) { row -> List(columns) { IntOffset(it * tile.width, -(row + 1) * tile.height) } }.flatten()
    withTransform({
        translate(wall.left, wall.bottom)
        scale(scale, scale, Offset.Zero)
    }) {
        corners.forEach { drawOverlapping(tile, it, masonry.tint.toColor()) }
        if (masonry.shadeOnDarkPaint > 0f) corners.forEach { drawShading(tile, it, masonry.shadeOnDarkPaint) }
    }
}

private fun DrawScope.drawOverlapping(
    tile: MasonryTile,
    corner: IntOffset,
    tint: Color,
) = drawImage(
    tile.image,
    dstOffset = corner - IntOffset(tile.border, tile.border),
    colorFilter = ColorFilter.tint(tint, BlendMode.Modulate),
    filterQuality = FilterQuality.Low,
)

private fun DrawScope.drawShading(
    tile: MasonryTile,
    corner: IntOffset,
    strength: Float,
) = drawImage(
    tile.image,
    srcOffset = IntOffset(tile.border, tile.border),
    srcSize = IntSize(tile.width, tile.height),
    dstOffset = corner,
    alpha = strength,
    blendMode = BlendMode.Multiply,
    filterQuality = FilterQuality.Low,
)

internal val WallFinish.texture: MasonryTexture get() = Textures.getValue(this)

private val Textures =
    WallFinish.entries.filter { it.masonry }.associateWith { MasonryTexture(it.name.lowercase()) }

private const val FULL_BORDER = 16
private const val SMALLER_SIZES = 4
private val TileWidth = Length.inches(128)
