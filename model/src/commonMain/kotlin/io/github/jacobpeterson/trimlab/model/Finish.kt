package io.github.jacobpeterson.trimlab.model

sealed interface Finish {
    val color: Rgb
    val sheen: Sheen

    data class Painted(
        override val color: Rgb,
        override val sheen: Sheen = Sheen.SEMI_GLOSS,
    ) : Finish
}

enum class Wood(
    override val color: Rgb,
    val grain: Rgb,
) : Finish {
    NATURAL_OAK(color = Rgb(0xC9A273), grain = Rgb(0x7E5630)),
    WALNUT(color = Rgb(0x74513A), grain = Rgb(0x32200F)),
    BLACK_STAINED(color = Rgb(0x2E2B29), grain = Rgb(0x7A6F66)),
    ;

    override val sheen: Sheen get() = Sheen.SATIN
}

fun Finish.repainted(color: Rgb): Finish.Painted =
    when (this) {
        is Finish.Painted -> copy(color = color)
        is Wood -> Finish.Painted(color)
    }
