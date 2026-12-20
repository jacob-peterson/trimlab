package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shadow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShadowSceneTest {
    private val wall = Wall(width = Length.inches(100), height = Length.inches(96))

    private fun shadows(vararg specs: TrimSpec): List<Shadow> =
        SceneBuilder()
            .build(
                WallDesign(
                    wall,
                    specs.mapIndexed {
                        i,
                        spec,
                        ->
                        TrimLayer(LayerId("$i"), spec, Rgb(0xFFFFFF))
                    },
                    UnitSystem.IMPERIAL,
                ),
            ).elements
            .filterIsInstance<Shadow>()

    private fun band(
        bottom: Length,
        top: Length,
        left: Length = Length.Zero,
        right: Length = wall.width,
    ) = Rect(left, bottom, right, top)

    @Test
    fun aBaseboardOnTheFloorHasNoWallBelowToShade() {
        assertEquals(emptyList(), shadows(Baseboard(Length.inches(5))))
    }

    @Test
    fun aChairRailAndACrownEachCastASoftBandBelowThem() {
        val shadows =
            shadows(ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3)), Crown(Length.inches(4)))

        assertEquals(
            listOf(
                Shadow(band(Length.inches(29, 3, 4), Length.inches(30, 1, 2)), SceneBuilder.RUN_SHADOW_OPACITY),
                Shadow(band(Length.inches(91, 1, 4), Length.inches(92)), SceneBuilder.RUN_SHADOW_OPACITY),
            ),
            shadows,
        )
    }

    @Test
    fun aRunJustAboveTheFloorShadesOnlyTheWallLeft() {
        val shadows = shadows(ChairRail(centerHeight = Length.inches(2), railHeight = Length.inches(3)))

        assertEquals(
            listOf(Shadow(band(Length.Zero, Length.inches(0, 1, 2)), SceneBuilder.RUN_SHADOW_OPACITY)),
            shadows,
        )
    }

    @Test
    fun eachBoxIsShadedInsideBelowItsTopMolding() {
        val frames =
            PictureFrame(
                boxCount = 2,
                sideMargin = Length.inches(10),
                gap = Length.inches(10),
                topMargin = Length.inches(10),
                bottomMargin = Length.inches(10),
                moldingWidth = Length.inches(2),
            )

        assertEquals(
            listOf(
                band(Length.inches(83, 1, 2), Length.inches(84), Length.inches(12), Length.inches(43)),
                band(Length.inches(83, 1, 2), Length.inches(84), Length.inches(57), Length.inches(88)),
            ),
            shadows(frames).map { it.rect },
        )
        assertTrue(shadows(frames).all { it.opacity == SceneBuilder.BOX_SHADOW_OPACITY })
    }

    @Test
    fun aBoxWithNoRoomInsideCastsNoShadow() {
        val solid =
            PictureFrame(
                1,
                Length.inches(10),
                Length.inches(10),
                Length.inches(10),
                Length.inches(10),
                moldingWidth = Length.inches(50),
            )

        assertEquals(emptyList(), shadows(solid))
    }

    @Test
    fun boardAndBattenShadesBelowItsCapAndTopRailButNotBesideItsBattens() {
        val panel = BoardAndBatten.forWall(wall)
        val shadows = shadows(panel)

        assertEquals(2, shadows.size)
        assertTrue(shadows.all { it.rect.width == wall.width && it.rect.height == SceneBuilder.RunShadow })
    }

    @Test
    fun shiplapBoardsLieFlatAndCastNone() {
        assertEquals(emptyList(), shadows(Shiplap.forWall(wall)))
    }
}
