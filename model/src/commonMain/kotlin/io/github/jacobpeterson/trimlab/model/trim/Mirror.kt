package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Wall

enum class MirrorShape(
    override val usualWidth: Length,
    override val usualHeight: Length,
) : HungLook {
    ARCHED(Length.inches(30), Length.inches(44)),
    ROUND(Length.inches(34), Length.inches(34)),
    RECTANGLE(Length.inches(30), Length.inches(40)),
}

data class Mirror(
    val shape: MirrorShape,
    override val hanging: Hanging,
) : HungSpec {
    override val kind: TrimKind get() = TrimKind.MIRROR

    override val look: HungLook get() = shape

    override val keepsShape: Boolean get() = shape == MirrorShape.ROUND

    fun withShape(shape: MirrorShape): Mirror = Mirror(shape, hanging.inShapeOf(shape))

    companion object {
        fun of(
            shape: MirrorShape,
            arrangement: ArtArrangement = ArtArrangement.SINGLE,
        ): Mirror = Mirror(shape, Hanging.of(shape, arrangement))

        fun forWall(wall: Wall): Mirror = Mirror(MirrorShape.ARCHED, Hanging.forWall(MirrorShape.ARCHED, wall))
    }
}
