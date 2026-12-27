package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Wall

enum class ArtPicture(
    override val usualWidth: Length,
    override val usualHeight: Length,
) : HungLook {
    ABSTRACT(Length.inches(36), Length.inches(44)),
    LANDSCAPE(Length.inches(48), Length.inches(34)),
    BOTANICAL(Length.inches(32), Length.inches(42)),
    LINES(Length.inches(32), Length.inches(42)),
}

data class WallArt(
    val picture: ArtPicture,
    override val hanging: Hanging,
) : HungSpec {
    override val kind: TrimKind get() = TrimKind.WALL_ART

    override val look: HungLook get() = picture

    fun withPicture(picture: ArtPicture): WallArt = WallArt(picture, hanging.inShapeOf(picture))

    companion object {
        fun of(
            picture: ArtPicture,
            arrangement: ArtArrangement = ArtArrangement.SINGLE,
        ): WallArt = WallArt(picture, Hanging.of(picture, arrangement))

        fun forWall(wall: Wall): WallArt = WallArt(ArtPicture.ABSTRACT, Hanging.forWall(ArtPicture.ABSTRACT, wall))
    }
}
