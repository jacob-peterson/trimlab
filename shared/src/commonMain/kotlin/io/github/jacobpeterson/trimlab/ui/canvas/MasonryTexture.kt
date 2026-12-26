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
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.SceneElement.Masonry
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.resources.Res
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.ceil
import kotlin.math.floor

internal class MasonryTexture(
    private val name: String,
) {
    private val full = lazy { MasonryTile(load(name), FULL_BORDER) }
    private val smaller =
        lazy {
            generateSequence(
                MasonryTile(load("${name}_small"), FULL_BORDER / 2),
            ) { it.halved() }.take(SMALLER_SIZES).toList()
        }

    fun tileFor(pixelsAcross: Float): MasonryTile {
        val sizes = smaller.value
        return when {
            pixelsAcross <= sizes.first().width -> sizes.last { it.width >= pixelsAcross }
            full.isInitialized() -> full.value
            else -> sizes.first()
        }
    }

    fun isLoaded(detailed: Boolean): Boolean = smaller.isInitialized() && (!detailed || full.isInitialized())

    fun load(detailed: Boolean) {
        val _ = smaller.value
        if (detailed) {
            val _ = full.value
        }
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
    val area = viewport.toScreen(masonry.within)
    val origin = viewport.toScreen(WallOrigin)
    val across = viewport.toScreen(TileWidth)
    val tile = masonry.material.texture.tileFor(across * minOf(shrunk.scaleX, shrunk.scaleY))
    val scale = across / tile.width
    val up = tile.height * scale
    val columns = floor((area.left - origin.x) / across).toInt()..<ceil((area.right - origin.x) / across).toInt()
    val rows = floor((area.top - origin.y) / up).toInt()..<ceil((area.bottom - origin.y) / up).toInt()
    val corners = rows.flatMap { row -> columns.map { IntOffset(it * tile.width, row * tile.height) } }
    withTransform({
        translate(origin.x, origin.y)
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
private val WallOrigin = Point(Length.Zero, Length.Zero)
private val TileWidth = Length.inches(128)
