package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.trim.SconceStyle
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.scene.SceneElement.Glow
import io.github.jacobpeterson.trimlab.scene.SceneElement.Inside
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding
import io.github.jacobpeterson.trimlab.scene.SceneElement.Polygon

internal fun Piece.sconce(paint: Rgb): List<SceneElement> =
    when ((layer.spec as? Sconces)?.style) {
        SconceStyle.SHADED -> shaded(paint)
        SconceStyle.GLOBE -> globe(paint)
        SconceStyle.LINEAR -> linear(paint)
        SconceStyle.DOME -> dome(paint)
        null -> emptyList()
    }

internal fun Piece.sconceCasters(): List<Caster> =
    when ((layer.spec as? Sconces)?.style) {
        SconceStyle.SHADED -> {
            listOf(uncut.at(ShadeSide.mirroredAcross()).caster(), Caster(uncut.part(CandleArm)))
        }

        SconceStyle.GLOBE -> {
            listOf(uncut.part(GlobeArea).ellipse().caster(), Caster(uncut.part(GlobeArm)))
        }

        SconceStyle.LINEAR -> {
            listOf(Caster(uncut.part(Tube)), Caster(uncut.part(TubePlate)))
        }

        SconceStyle.DOME -> {
            listOf(
                uncut.at(DomeSide.smoothed().mirroredAcross()).caster(),
                Caster(uncut.part(DomeNeck)),
            )
        }

        null -> {
            emptyList()
        }
    }

private fun Piece.shaded(paint: Rgb): List<SceneElement> {
    val shade = uncut.at(ShadeSide.mirroredAcross())
    val shadeArea = uncut.part(ShadeArea)
    return listOf(
        glow(SHADE_LIGHT, SHADE_REACH, SHADE_STRENGTH),
        disc(PlateArea, paint),
        tube(CandleArm, paint),
        disc(PlateBoss, paint),
        disc(CandleCup, paint),
        rounded(shadeArea, shade, LitLinen),
        Inside(
            shade,
            listOf(
                Glow(shadeArea.middle, uncut.width / 2, Bulb, LINEN_STRENGTH),
                Light(uncut.part(ShadeTopHem), 0f, HEM_DARKEN),
                Light(uncut.part(ShadeBottomHem), 0f, HEM_DARKEN),
            ),
        ),
    )
}

private fun Piece.globe(paint: Rgb): List<SceneElement> {
    val glass = uncut.part(GlobeArea)
    return listOf(
        glow(GLOBE_LIGHT, GLOBE_REACH, GLOBE_STRENGTH),
        disc(PlateArea, paint),
        tube(GlobeArm, paint),
        disc(PlateBoss, paint),
        tube(GlobeCup, paint),
    ) + GlassRings.map { (share, color) -> Polygon(glass.middle.disc(glass.width * share / WHOLE), color) }
}

private fun Piece.linear(paint: Rgb): List<SceneElement> =
    TubeLights.map { glow(it, TUBE_REACH, TUBE_STRENGTH) } +
        tube(TubePlate, paint) +
        Molding(uncut.part(Tube).corners(Edge.LEFT), Edge.LEFT, LitGlass, layer.sheen, RoundedBead) +
        listOf(TubeTop, TubeBottom, TubeClasp).map { tube(it, paint) }

private fun Piece.dome(paint: Rgb): List<SceneElement> {
    val bowl = uncut.at(DomeSide.smoothed().mirroredAcross())
    val bulb = uncut.part(BulbArea)
    return listOf(
        glow(DOME_LIGHT, DOME_REACH, DOME_STRENGTH),
        glow(DOME_SPILL, DOME_REACH, DOME_STRENGTH / 2),
        disc(DomePlate, paint),
        tube(DomeNeck, paint),
        Polygon(bulb.middle.disc(bulb.width / 2, bulb.height / 2), Bulb),
        rounded(uncut.part(DomeArea), bowl, paint),
        Inside(bowl, listOf(Light(uncut.part(DomeArea), DOME_BRIGHTEN, DOME_DARKEN))),
        tube(DomeRim, paint),
    )
}

private fun Piece.glow(
    height: Double,
    reach: Double,
    strength: Float,
) = Glow(uncut.at(Spot(MIDDLE, height)), uncut.height.shareOf(reach), Warmth, strength)

private fun Piece.disc(
    area: Part,
    paint: Rgb,
): Molding = uncut.part(area).let { rounded(it, it.ellipse(), paint) }

private fun Piece.tube(
    area: Part,
    paint: Rgb,
): Molding = uncut.part(area).let { rounded(it, it.corners(Edge.LEFT), paint) }

private data class Part(
    val left: Double,
    val bottom: Double,
    val right: Double,
    val top: Double,
)

private fun Rect.part(area: Part): Rect {
    val from = at(Spot(area.left, area.bottom))
    val to = at(Spot(area.right, area.top))
    return Rect(from.x, from.y, to.x, to.y)
}

private fun List<Spot>.mirroredAcross(): List<Spot> {
    val middle = Spot(MIDDLE, 0.0)
    return map { middle + it } + asReversed().map { middle + it.mirrored }
}

private val PlateArea = Part(left = 0.24, bottom = 0.0, right = 0.76, top = 0.28)
private val PlateBoss = Part(left = 0.4, bottom = 0.09, right = 0.6, top = 0.19)
private val ShadeSide = listOf(Spot(0.5, 0.46), Spot(0.3, 1.0))
private val ShadeArea = Part(left = 0.0, bottom = 0.46, right = 1.0, top = 1.0)
private val ShadeTopHem = Part(left = 0.0, bottom = 0.975, right = 1.0, top = 1.0)
private val ShadeBottomHem = Part(left = 0.0, bottom = 0.46, right = 1.0, top = 0.49)
private val CandleArm = Part(left = 0.45, bottom = 0.14, right = 0.55, top = 0.48)
private val CandleCup = Part(left = 0.34, bottom = 0.3, right = 0.66, top = 0.36)
private val GlobeArea = Part(left = 0.0, bottom = 0.5, right = 1.0, top = 1.0)
private val GlobeArm = Part(left = 0.44, bottom = 0.14, right = 0.56, top = 0.46)
private val GlobeCup = Part(left = 0.3, bottom = 0.43, right = 0.7, top = 0.53)
private val Tube = Part(left = 0.22, bottom = 0.0, right = 0.78, top = 1.0)
private val TubePlate = Part(left = 0.0, bottom = 0.4, right = 1.0, top = 0.6)
private val TubeClasp = Part(left = 0.12, bottom = 0.47, right = 0.88, top = 0.53)
private val TubeTop = Part(left = 0.18, bottom = 0.965, right = 0.82, top = 1.0)
private val TubeBottom = Part(left = 0.18, bottom = 0.0, right = 0.82, top = 0.035)
private val DomePlate = Part(left = 0.34, bottom = 0.68, right = 0.66, top = 1.0)
private val DomeNeck = Part(left = 0.455, bottom = 0.55, right = 0.545, top = 0.86)
private val DomeArea = Part(left = 0.0, bottom = 0.16, right = 1.0, top = 0.62)
private val DomeRim = Part(left = 0.0, bottom = 0.145, right = 1.0, top = 0.175)
private val BulbArea = Part(left = 0.36, bottom = 0.0, right = 0.64, top = 0.3)
private val DomeSide =
    listOf(Spot(0.5, 0.16), Spot(0.44, 0.28), Spot(0.3, 0.4), Spot(0.14, 0.47), Spot(0.09, 0.55), Spot(0.07, 0.62))
private val GlassRings =
    listOf(50 to Rgb(0xE9D6B2), 47 to Rgb(0xF6E8CB), 40 to Rgb(0xFCF2DD), 30 to Rgb(0xFFF9EC), 18 to Rgb(0xFFFDF7))
private val Warmth = Rgb(0xFFE2AE)
private val Bulb = Rgb(0xFFF8E6)
private val LitLinen = Rgb(0xF5E2BD)
private val LitGlass = Rgb(0xFFF6E0)
private val TubeLights = listOf(0.15, 0.5, 0.85)
private const val MIDDLE = 0.5
private const val WHOLE = 100
private const val SHADE_LIGHT = 0.72
private const val SHADE_REACH = 2.0
private const val SHADE_STRENGTH = 0.6f
private const val LINEN_STRENGTH = 0.95f
private const val HEM_DARKEN = 0.25f
private const val GLOBE_LIGHT = 0.75
private const val GLOBE_REACH = 2.2
private const val GLOBE_STRENGTH = 0.6f
private const val TUBE_REACH = 0.75
private const val TUBE_STRENGTH = 0.36f
private const val DOME_LIGHT = 0.05
private const val DOME_REACH = 1.8
private const val DOME_SPILL = -0.7
private const val DOME_STRENGTH = 0.6f
private const val DOME_BRIGHTEN = 0.14f
private const val DOME_DARKEN = 0.2f
