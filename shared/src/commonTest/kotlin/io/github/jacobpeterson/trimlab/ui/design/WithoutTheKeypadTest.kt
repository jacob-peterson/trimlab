package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.allows
import io.github.jacobpeterson.trimlab.model.measurementsOf
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.Lumber
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.format.displayName
import io.github.jacobpeterson.trimlab.ui.format.inInches
import io.github.jacobpeterson.trimlab.ui.layers.LayerPanel
import io.github.jacobpeterson.trimlab.ui.layers.stockSizes
import io.github.jacobpeterson.trimlab.ui.layers.stockSizesTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@OptIn(ExperimentalTestApi::class)
class WithoutTheKeypadTest : ComposeUiTest() {
    private val crown = LayerId("crown")
    private val walls =
        listOf(
            SampleDesigns.chairRailWall to SampleDesigns.baseboard,
            SampleDesigns.chairRailWall to SampleDesigns.chairRail,
            SampleDesigns.chairRailWall.copy(
                layers =
                    SampleDesigns.chairRailWall.layers +
                        TrimLayer(crown, Crown.forWall(SampleDesigns.chairRailWall.wall), TrimLayer.DefaultColor),
            ) to crown,
            SampleDesigns.pictureFrameWall to SampleDesigns.pictureFrames,
            SampleDesigns.boardAndBattenWall to SampleDesigns.boardAndBatten,
            SampleDesigns.boardAndBattenAloneWall to SampleDesigns.boardAndBatten,
            SampleDesigns.shiplapWall to SampleDesigns.shiplap,
            SampleDesigns.beadBoardWall to SampleDesigns.beadBoard,
            SampleDesigns.slatsWall to SampleDesigns.slats,
            SampleDesigns.gridPanelWall to SampleDesigns.gridPanel,
            SampleDesigns.casingWall to SampleDesigns.casing,
            SampleDesigns.fireplaceWall to SampleDesigns.mantel,
            SampleDesigns.shelvesWall to SampleDesigns.shelves,
            SampleDesigns.builtInWall to SampleDesigns.builtIn,
            SampleDesigns.televisionWall to SampleDesigns.television,
            SampleDesigns.televisionWall to SampleDesigns.speakers,
            SampleDesigns.decoratedWall to SampleDesigns.art,
            SampleDesigns.mirrorWall to SampleDesigns.mirror,
            SampleDesigns.decoratedWall to SampleDesigns.sconces,
            SampleDesigns.decoratedWall to SampleDesigns.vase,
        )

    @Test
    fun everyMeasurementOfEveryTrimChangesWithAChipOrAStepper() =
        runComposeUiTest {
            var viewModel by mutableStateOf(WallEditorViewModel(SampleDesigns.emptyWall))
            val keypadOpened = mutableListOf<Pair<LayerId, Measurement>>()
            setContent {
                val state by viewModel.state.collectAsStateWithLifecycle()
                LayerPanel(
                    state,
                    viewModel::onAction,
                    Modifier.verticalScroll(rememberScrollState()),
                    onEditMeasurement = { layer, measurement -> keypadOpened += layer to measurement },
                )
            }
            val covered = mutableSetOf<TrimKind>()

            for ((design, layer) in walls) {
                viewModel = WallEditorViewModel(design).apply { onAction(EditorAction.Select(layer)) }
                waitForIdle()
                val spec = design.layer(layer)!!.spec
                for (measurement in design.measurementsOf(design.layer(layer)!!).keys) {
                    val before = viewModel.measured(layer, measurement)
                    val stock = design.layer(layer)!!.stockSizes.firstOrNull { it.measurement == measurement }
                    if (stock != null) {
                        val design = viewModel.state.value.design
                        val other = stock.sizes.first { it != before && design.allows(layer, measurement, it) }
                        val chip =
                            hasText(chipLabel(measurement, other)) and
                                hasAnyAncestor(hasTestTag(stockSizesTag(measurement)))
                        onNodeWithTag(stockSizesTag(measurement)).performScrollTo()
                        onNode(chip).performScrollTo().performClick()
                    } else {
                        val noun = measurement.displayName.lowercase()
                        val stepper =
                            listOf("Increase", "Decrease")
                                .map { onNode(hasContentDescription("$it $noun")) }
                                .first {
                                    SemanticsProperties.Disabled !in it.performScrollTo().fetchSemanticsNode().config
                                }
                        stepper.assert(isEnabled()).performClick()
                    }
                    waitForIdle()

                    val after = viewModel.measured(layer, measurement)
                    assertNotEquals(before, after, "${spec.kind} $measurement did not change")
                    viewModel.onAction(EditorAction.Undo)
                    waitForIdle()
                }
                covered += spec.kind
            }

            assertEquals(TrimKind.entries.toSet(), covered)
            assertEquals(emptyList(), keypadOpened)
        }

    private fun chipLabel(
        measurement: Measurement,
        size: Length,
    ): String {
        if (measurement == Measurement.SCREEN_SIZE) return size.inInches
        val shown = size.format(MeasurementFormat())
        val sawn =
            setOf(
                Measurement.BATTEN_WIDTH,
                Measurement.TOP_RAIL_HEIGHT,
                Measurement.CAP_HEIGHT,
                Measurement.SLAT_WIDTH,
            )
        val lumber = Lumber.withFace(size)?.takeIf { measurement in sawn }
        return if (lumber == null) shown else "${lumber.nominal} · $shown"
    }

    private fun WallEditorViewModel.measured(
        layer: LayerId,
        measurement: Measurement,
    ): Length? = state.value.design.run { layer(layer)?.let { measurementsOf(it)[measurement] } }
}
