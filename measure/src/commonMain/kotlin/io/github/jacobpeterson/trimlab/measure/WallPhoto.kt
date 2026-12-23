package io.github.jacobpeterson.trimlab.measure

class WallPhoto(
    val image: ByteArray,
    val corners: PhotoCorners,
    val foreground: ByteArray? = null,
) {
    fun copy(
        corners: PhotoCorners = this.corners,
        foreground: ByteArray? = this.foreground,
    ): WallPhoto = WallPhoto(image, corners, foreground)
}
