package io.github.jacobpeterson.trimlab.measure

data class Lens(
    val focalX: Double,
    val focalY: Double,
    val centerX: Double,
    val centerY: Double,
    val width: Double,
    val height: Double,
)

data class PhotoCamera(
    val place: Vec3,
    val right: Vec3,
    val up: Vec3,
    val lens: Lens,
) {
    val turnsToUpright: Int get() = (0 until QUARTER_TURNS).maxBy { turnedClockwise(it).up.y }

    fun turnedClockwise(quarterTurns: Int): PhotoCamera =
        (0 until quarterTurns).fold(this) { camera, _ -> camera.turnedClockwise() }

    fun onPhoto(point: Vec3): PhotoPoint? {
        val offset = point - place
        val ahead = offset dot (up cross right)
        if (ahead < NEAREST) return null
        return PhotoPoint(
            across = (lens.centerX + lens.focalX * (offset dot right) / ahead) / lens.width,
            down = (lens.centerY - lens.focalY * (offset dot up) / ahead) / lens.height,
        )
    }

    fun onPhoto(corners: WallCorners): PhotoCorners? {
        val topLeft = onPhoto(corners.topLeft) ?: return null
        val topRight = onPhoto(corners.topRight) ?: return null
        val bottomRight = onPhoto(corners.bottomRight) ?: return null
        val bottomLeft = onPhoto(corners.bottomLeft) ?: return null
        return if (topLeft.across <= topRight.across) {
            PhotoCorners(topLeft, topRight, bottomRight, bottomLeft)
        } else {
            PhotoCorners(topRight, topLeft, bottomLeft, bottomRight)
        }
    }

    private fun turnedClockwise() =
        PhotoCamera(
            place = place,
            right = up,
            up = right * -1.0,
            lens =
                Lens(
                    focalX = lens.focalY,
                    focalY = lens.focalX,
                    centerX = lens.height - lens.centerY,
                    centerY = lens.centerX,
                    width = lens.height,
                    height = lens.width,
                ),
        )

    private companion object {
        const val QUARTER_TURNS = 4
        const val NEAREST = 0.01
    }
}
