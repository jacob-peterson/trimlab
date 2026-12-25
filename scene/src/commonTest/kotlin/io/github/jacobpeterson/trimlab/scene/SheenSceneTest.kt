package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shadow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SheenSceneTest {
    private val wall = Wall(width = Length.inches(100), height = Length.inches(96))
    private val paint = Rgb(0x808080)
    private val glossiest = Sheen.entries.sortedBy { it.shine }

    private val Profile.facesUp: Boolean
        get() = crossSection.zipWithNext().any { (above, below) -> below.depth > above.depth }

    private val Rgb.level: Int get() = (hex shr 16) and 0xFF

    private fun scene(
        profile: Profile,
        sheen: Sheen,
        wallSheen: Sheen = Sheen.EGGSHELL,
    ) = SceneBuilder().build(
        WallDesign(
            wall,
            listOf(TrimLayer(LayerId("rail"), ChairRail(Length.inches(32), Length.inches(4), profile), paint, sheen)),
            UnitSystem.IMPERIAL,
            wallSheen = wallSheen,
        ),
    )

    private fun rail(
        profile: Profile,
        sheen: Sheen,
    ): List<Fill> = scene(profile, sheen).overTheWall.filterIsInstance<Fill>()

    @Test
    fun sheensRunFromFlatToSemiGloss() {
        assertEquals(listOf(Sheen.FLAT, Sheen.EGGSHELL, Sheen.SATIN, Sheen.SEMI_GLOSS), glossiest)
    }

    @Test
    fun everyProfileFacingTheLightShinesMoreTheGlossierItsPaint() {
        Profile.entries.filter { it.facesUp }.forEach { profile ->
            val brightest = glossiest.map { sheen -> rail(profile, sheen).maxOf { it.color.level } }

            assertTrue(brightest.all { it > paint.level }, "$profile catches the light in every sheen: $brightest")
            assertTrue(brightest.zipWithNext().all { (duller, glossier) -> duller <= glossier }, "$profile: $brightest")
            assertTrue(brightest.first() < brightest.last(), "$profile: $brightest")
        }
    }

    @Test
    fun everyProfileFallsIntoTheSameShadowWhateverItsSheen() {
        Profile.entries.forEach { profile ->
            val shadows = Sheen.entries.map { sheen -> rail(profile, sheen).filter { it.color.level < paint.level } }

            assertTrue(shadows.distinct().size == 1, "$profile")
        }
    }

    @Test
    fun aFlatFaceLooksTheSameInEverySheen() {
        assertEquals(
            1,
            Sheen.entries
                .map { rail(Profile.FLAT, it) }
                .distinct()
                .size,
        )
    }

    @Test
    fun theShadowUnderTheRailDoesNotDependOnSheen() {
        val shadows = Sheen.entries.map { sheen -> scene(Profile.COLONIAL, sheen).elements.filterIsInstance<Shadow>() }

        assertEquals(1, shadows.distinct().size)
        assertEquals(
            listOf(
                Shadow(
                    Rect(Length.Zero, Length.inches(29, 1, 4), wall.width, Length.inches(30)),
                    SceneBuilder.RUN_SHADOW_OPACITY,
                ),
            ),
            shadows.first(),
        )
    }

    @Test
    fun aGlossierWallCatchesMoreLightFromAbove() {
        val brighten =
            glossiest.map { sheen ->
                scene(
                    Profile.FLAT,
                    Sheen.SEMI_GLOSS,
                    wallSheen = sheen,
                ).elements.filterIsInstance<Light>().single().brighten
            }

        assertTrue(brighten.zipWithNext().all { (duller, glossier) -> duller < glossier }, "$brighten")
        assertEquals(SceneBuilder.WALL_BRIGHTEN, brighten[glossiest.indexOf(Sheen.EGGSHELL)])
    }
}
