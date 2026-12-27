package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.Mirror
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TrimLayerTest {
    private val white = Rgb(0xFFFFFF)
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    @Test
    fun layersCarryTheirSpecIdAndColor() {
        val spec = Baseboard(height = Length.inches(5, 1, 4), profile = Profile.COLONIAL)
        val layer = TrimLayer(LayerId("base"), spec, white)

        assertIs<Baseboard>(layer.spec)
        assertEquals(Profile.COLONIAL, layer.spec.profile)
        assertEquals(LayerId("base"), layer.id)
        assertEquals(white, layer.color)
    }

    @Test
    fun trimIsPaintedSemiGlossUnlessToldOtherwise() {
        val spec = Baseboard(height = Length.inches(5))

        assertEquals(Sheen.SEMI_GLOSS, TrimLayer(LayerId("base"), spec, white).sheen)
        assertEquals(Sheen.SATIN, TrimLayer(LayerId("base"), spec, white, Sheen.SATIN).sheen)
    }

    @Test
    fun specsAreMatchedExhaustively() {
        val specs: List<TrimSpec> =
            listOf(
                Baseboard(Length.inches(5)),
                ChairRail.forWall(wall, Length.inches(3)),
                Crown.forWall(wall),
                PictureFrame.forWall(wall),
                BoardAndBatten.forWall(wall),
                Shiplap.forWall(wall),
                BeadBoard.forWall(wall),
                Slats.forWall(wall),
                GridPanel.forWall(wall),
                Casing.forWall(wall),
                Mantel.of(MantelStyle.SURROUND),
                Shelves.forWall(wall),
                BuiltIn.forWall(wall),
                Television.forWall(wall),
                Speakers.forWall(wall),
                WallArt.forWall(wall),
                Mirror.forWall(wall),
                Sconces.forWall(wall),
                Vase.forWall(wall),
            )

        val names =
            specs.map {
                when (it) {
                    is Baseboard -> "baseboard"
                    is ChairRail -> "chair rail"
                    is Crown -> "crown"
                    is PictureFrame -> "picture frames"
                    is BoardAndBatten -> "board and batten"
                    is Shiplap -> "shiplap"
                    is BeadBoard -> "bead board"
                    is Slats -> "slats"
                    is GridPanel -> "grid panels"
                    is Casing -> "casing"
                    is Mantel -> "mantel"
                    is Shelves -> "shelves"
                    is BuiltIn -> "built-in"
                    is Television -> "television"
                    is Speakers -> "speakers"
                    is WallArt -> "wall art"
                    is Mirror -> "mirror"
                    is Sconces -> "sconces"
                    is Vase -> "vase"
                }
            }

        assertEquals(
            listOf(
                "baseboard",
                "chair rail",
                "crown",
                "picture frames",
                "board and batten",
                "shiplap",
                "bead board",
                "slats",
                "grid panels",
                "casing",
                "mantel",
                "shelves",
                "built-in",
                "television",
                "speakers",
                "wall art",
                "mirror",
                "sconces",
                "vase",
            ),
            names,
        )
    }

    @Test
    fun designKeepsLayersInOrder() {
        val base = TrimLayer(LayerId("base"), Baseboard(Length.inches(5)), white)
        val rail = TrimLayer(LayerId("rail"), ChairRail.forWall(wall, Length.inches(3)), white)

        val design = WallDesign(wall, listOf(base, rail), UnitSystem.IMPERIAL)

        assertEquals(listOf(LayerId("base"), LayerId("rail")), design.layers.map { it.id })
    }
}
