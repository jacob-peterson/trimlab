package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.color.toColor
import io.github.jacobpeterson.trimlab.ui.theme.OnWallColors
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class WallCanvasTest : ComposeUiTest() {
    @Test
    fun aCanvasSmallerThanItsPaddingDrawsNothing() =
        runComposeUiTest {
            setContent { WallCanvas(SampleDesigns.chairRailWall, Modifier.size(20.dp).testTag(CANVAS)) }

            onNodeWithTag(CANVAS).assertIsDisplayed()
        }

    @Test
    fun paintsTheWallInTheMiddleOfTheCanvas() =
        runComposeUiTest {
            setContent { WallCanvas(SampleDesigns.emptyWall, Modifier.size(300.dp, 240.dp).testTag(CANVAS)) }

            val pixels = onNodeWithTag(CANVAS).captureToImage().toPixelMap()

            assertEquals(WallDesign.DefaultWallColor.toColor(), pixels[pixels.width / 2, pixels.height / 2])
        }

    @Test
    fun readsTheWallSizeAloud() =
        runComposeUiTest {
            setContent { WallCanvas(SampleDesigns.chairRailWall, Modifier.size(300.dp, 240.dp).testTag(CANVAS)) }

            onNodeWithTag(CANVAS).assertContentDescriptionEquals("Wall 12 feet wide by 8 feet tall")
        }

    @Test
    fun readsAMetricWallInMillimetres() =
        runComposeUiTest {
            val metric = SampleDesigns.emptyWall.copy(units = UnitSystem.METRIC)
            setContent { WallCanvas(metric, Modifier.size(300.dp, 240.dp).testTag(CANVAS)) }

            onNodeWithTag(CANVAS).assertContentDescriptionEquals("Wall 3658 millimetres wide by 2438 millimetres tall")
        }

    @Test
    fun aSelectedPanelIsOutlinedOnlyAroundItsEdge() {
        for (design in listOf(SampleDesigns.shiplapWall, SampleDesigns.beadBoardWall)) {
            runComposeUiTest {
                val scene = SceneBuilder().build(design)
                val panel = design.layers.first { it.spec is PanelSpec }.id
                setContent {
                    WallCanvas(scene, design.units, Modifier.size(300.dp, 240.dp).testTag(CANVAS), selection = panel)
                }

                val pixels = onNodeWithTag(CANVAS).captureToImage().toPixelMap()
                val across =
                    (0 until pixels.width).filter { x ->
                        (0 until pixels.height).count { y -> pixels[x, y] == OnWallColors.accent } > pixels.height / 8
                    }
                val down =
                    (0 until pixels.height).filter { y ->
                        (0 until pixels.width).count { x -> pixels[x, y] == OnWallColors.accent } > pixels.width / 2
                    }

                assertEquals(2, across.runs())
                assertEquals(2, down.runs())
            }
        }
    }

    @Test
    fun aSelectedPanelIsOutlinedOnceAroundAWindow() =
        runComposeUiTest {
            val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(54))
            val design = SampleDesigns.shiplapWall.copy(openings = listOf(window))
            val panel = design.layers.first { it.spec is PanelSpec }.id
            setContent {
                WallCanvas(
                    SceneBuilder().build(design),
                    design.units,
                    Modifier.size(300.dp, 240.dp).testTag(CANVAS),
                    selection = panel,
                )
            }

            val pixels = onNodeWithTag(CANVAS).captureToImage().toPixelMap()
            val down = (0 until pixels.height).filter { y -> pixels[pixels.width / 2, y] == OnWallColors.accent }

            assertEquals(4, down.runs())
        }

    private fun List<Int>.runs(): Int = count { it - 1 !in this }

    private companion object {
        const val CANVAS = "wall"
    }
}
