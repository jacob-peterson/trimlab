package io.github.jacobpeterson.trimlab.scene.view

class Cover(
    val width: Int,
    val height: Int,
    private val levels: FloatArray,
) {
    init {
        require(levels.size == width * height) { "$width by $height needs ${width * height} levels" }
    }

    fun at(
        x: Int,
        y: Int,
    ): Float = levels[y * width + x]

    fun sharpenedTo(photo: PhotoPixels): Cover = EdgeSharpener(this, photo).sharpened()
}

class PhotoPixels(
    val width: Int,
    val height: Int,
    private val rgb: IntArray,
) {
    init {
        require(rgb.size == width * height) { "$width by $height needs ${width * height} pixels" }
    }

    internal fun colorAt(
        x: Int,
        y: Int,
    ): Int = rgb[y * width + x]

    internal fun brightnessAt(
        x: Int,
        y: Int,
    ): Float {
        val color = colorAt(x, y)

        fun channel(shift: Int) = ((color shr shift) and 0xFF) / FULL
        return LightColor(channel(16), channel(8), channel(0)).brightness
    }
}

private const val FULL = 255f
