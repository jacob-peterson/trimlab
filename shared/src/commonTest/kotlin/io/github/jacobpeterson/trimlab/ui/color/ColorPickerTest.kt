package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.layers.LayerPanel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class ColorPickerTest : ComposeUiTest() {
    @Test
    fun theWallPickerPaintsTheWall() =
        runComposeUiTest {
            val viewModel = showPickers()

            onNodeWithText("Wall color").assertExists()
            onNodeWithContentDescription("Greige").assertIsSelected()
            onNodeWithContentDescription("Sage").performScrollTo().performClick()
            waitForIdle()

            val state = viewModel.state.value
            assertEquals(Rgb(0xB7C4A8), state.design.wallColor)
            assertEquals(Fill(state.scene.bounds, Rgb(0xB7C4A8)), state.scene.elements.first())
            onNodeWithContentDescription("Sage").assertIsSelected()
            assertTrue(state.canUndo)
        }

    @Test
    fun theWallTakesAFinishAndKeepsItsColor() =
        runComposeUiTest {
            val viewModel = showPickers()

            onNodeWithContentDescription("Paint").assertIsSelected()
            onNodeWithContentDescription("Limewash").performScrollTo().performClick()
            waitForIdle()

            val design = viewModel.state.value.design
            assertEquals(WallFinish.LIMEWASH, design.wallFinish)
            assertEquals(WallDesign.DefaultWallColor, design.wallColor)
            onNodeWithContentDescription("Limewash").assertIsSelected()
        }

    @Test
    fun aWallColorIsOfferedOnlyWhereItShows() =
        runComposeUiTest {
            showPickers()

            onNodeWithContentDescription("Red brick").performScrollTo().performClick()
            waitForIdle()
            onNodeWithContentDescription("Sage").assertDoesNotExist()

            onNodeWithContentDescription("Painted brick").performScrollTo().performClick()
            waitForIdle()
            onNodeWithContentDescription("Sage").assertExists()
        }

    @Test
    fun aSelectedLayerSwitchesBetweenWoodAndPaint() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail))
            setContent {
                val state by viewModel.state.collectAsStateWithLifecycle()
                LayerPanel(state, viewModel::onAction)
            }

            fun finish() =
                viewModel.state.value.design
                    .layer(SampleDesigns.chairRail)
                    ?.finish

            onNodeWithContentDescription("Walnut").performScrollTo().performClick()
            waitForIdle()

            assertEquals(Wood.WALNUT, finish())
            onNodeWithContentDescription("Walnut").assertIsSelected()
            onNodeWithText("Walnut").assertExists()
            onNodeWithContentDescription("Warm white").assertIsNotSelected()
            onNodeWithContentDescription("Custom color").assertIsNotSelected()

            onNodeWithContentDescription("Navy").performScrollTo().performClick()
            waitForIdle()

            assertEquals(Finish.Painted(Rgb(0x2C3A4F)), finish())
            onNodeWithContentDescription("Walnut").assertIsNotSelected()
        }

    @Test
    fun aSelectedLayersSettingsPaintThatLayer() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail))
            setContent {
                val state by viewModel.state.collectAsStateWithLifecycle()
                LayerPanel(state, viewModel::onAction)
            }
            waitForIdle()

            onNodeWithText("Color").assertExists()
            onNodeWithContentDescription("Navy").performScrollTo().performClick()
            waitForIdle()

            val layers = viewModel.state.value.design.layers
            assertEquals(Rgb(0x2C3A4F), layers.single { it.id == SampleDesigns.chairRail }.color)
            assertEquals(TrimLayer.DefaultColor, layers.single { it.id == SampleDesigns.baseboard }.color)
            assertEquals(WallDesign.DefaultWallColor, viewModel.state.value.design.wallColor)
        }

    @Test
    fun withARailTheWallIsPaintedAboveAndBelowItApart() =
        runComposeUiTest {
            val viewModel = showPickers(SampleDesigns.chairRailWall)

            onNodeWithText("Wall color").assertDoesNotExist()
            onNodeWithText("Wall above rail").assertExists()
            onNodeWithText("Wall below rail").assertExists()
            onAllNodesWithContentDescription("Navy")[1].performScrollTo().performClick()
            waitForIdle()

            val design = viewModel.state.value.design
            assertEquals(Rgb(0x2C3A4F), design.lowerWallColor)
            assertEquals(WallDesign.DefaultWallColor, design.wallColor)
            onAllNodesWithContentDescription("Navy")[1].assertIsSelected()
            onAllNodesWithContentDescription("Navy")[0].assertIsNotSelected()
        }

    @Test
    fun aCustomColorIsTypedAsHex() =
        runComposeUiTest {
            val viewModel = showPickers()

            onNodeWithContentDescription("Custom color").assertIsNotSelected().performScrollTo().performClick()
            onNodeWithTag(HEX_FIELD).performTextReplacement("#123456")
            onNodeWithText("Use").performClick()
            waitForIdle()

            assertEquals(Rgb(0x123456), viewModel.state.value.design.wallColor)
            onNodeWithText("Custom color").assertDoesNotExist()
            onNodeWithContentDescription("Custom color").assertIsSelected()
            onNodeWithContentDescription("Greige").assertIsNotSelected()
        }

    @Test
    fun theHueStripTurnsTheHueAndKeepsTheShade() =
        runComposeUiTest {
            val viewModel = showPickers()
            val before = WallDesign.DefaultWallColor.toHsv()

            onNodeWithContentDescription("Custom color").performScrollTo().performClick()
            onNodeWithContentDescription("Hue").performSemanticsAction(SemanticsActions.SetProgress) {
                assertTrue(it(200f))
            }
            onNodeWithTag(HEX_FIELD).assertTextContains(before.copy(hue = 200f).toRgb().hexText)
            onNodeWithText("Use").performClick()
            waitForIdle()

            assertEquals(before.copy(hue = 200f).toRgb(), viewModel.state.value.design.wallColor)
        }

    @Test
    fun cancellingTheDialogKeepsTheColor() =
        runComposeUiTest {
            val viewModel = showPickers()

            onNodeWithContentDescription("Custom color").performScrollTo().performClick()
            onNodeWithTag(HEX_FIELD).performTextReplacement("#123456")
            onNodeWithText("Cancel").performClick()
            waitForIdle()

            assertEquals(WallDesign.DefaultWallColor, viewModel.state.value.design.wallColor)
            assertFalse(viewModel.state.value.canUndo)
        }

    @Test
    fun aHalfTypedHexIsNotUsed() =
        runComposeUiTest {
            val viewModel = showPickers()

            onNodeWithContentDescription("Custom color").performScrollTo().performClick()
            onNodeWithTag(HEX_FIELD).performTextReplacement("#12")
            onNodeWithText("Use").performClick()
            waitForIdle()

            assertEquals(WallDesign.DefaultWallColor, viewModel.state.value.design.wallColor)
        }

    @Test
    fun namingAColorSavesItAndShowsItByName() =
        runComposeUiTest {
            val saved = SavedColors()
            val viewModel = showPickers(saved = saved)

            onNodeWithContentDescription("Custom color").performScrollTo().performClick()
            onNodeWithTag(HEX_FIELD).performTextReplacement("#8A9A7B")
            onNodeWithTag(NAME_FIELD).performTextReplacement("Hallway ")
            onNodeWithText("Save").performClick()
            waitForIdle()

            assertEquals(listOf(Hallway), saved.colors)
            assertEquals(Hallway.rgb, viewModel.state.value.design.wallColor)
            onNodeWithText("Hallway").assertExists()
            onNodeWithContentDescription("Hallway").assertIsSelected()
            onNodeWithContentDescription("Custom color").assertIsNotSelected()
        }

    @Test
    fun theColorInUseIsNamedBesideTheLabel() =
        runComposeUiTest {
            val viewModel = showPickers()
            onNodeWithText("Greige").assertExists()

            viewModel.onAction(EditorAction.SetColor(Surface.Wall, Rgb(0x123456)))
            waitForIdle()

            onNodeWithText("#123456").assertExists()
        }

    @Test
    fun savedColorsShowInEveryPickerAndPaintOnATap() =
        runComposeUiTest {
            val viewModel = showPickers(SampleDesigns.chairRailWall, SavedColors(listOf(Hallway, FrontDoor)))

            onAllNodesWithContentDescription("Front door").assertCountEquals(2)
            onAllNodesWithContentDescription("Front door")[1].performScrollTo().performClick()
            waitForIdle()

            assertEquals(FrontDoor.rgb, viewModel.state.value.design.lowerWallColor)
            assertEquals(WallDesign.DefaultWallColor, viewModel.state.value.design.wallColor)
        }

    @Test
    fun aLongPressRenamesASavedColor() =
        runComposeUiTest {
            val saved = SavedColors(listOf(Hallway, FrontDoor))
            val viewModel = showPickers(saved = saved)

            onNodeWithContentDescription("Hallway").performScrollTo().performTouchInput { longClick() }
            onNodeWithText("Edit color").assertExists()
            onNodeWithTag(NAME_FIELD).assertTextContains("Hallway").performTextReplacement("Landing")
            onNodeWithText("Save").performClick()
            waitForIdle()

            assertEquals(listOf(PaintColor("Landing", Hallway.rgb), FrontDoor), saved.colors)
            onNodeWithContentDescription("Hallway").assertDoesNotExist()
            assertEquals(WallDesign.DefaultWallColor, viewModel.state.value.design.wallColor)
        }

    @Test
    fun editingTheSavedColorInUseRepaintsWithIt() =
        runComposeUiTest {
            val saved = SavedColors(listOf(Hallway))
            val viewModel = showPickers(saved = saved)
            onNodeWithContentDescription("Hallway").performScrollTo().performClick()

            onNodeWithContentDescription("Hallway").performTouchInput { longClick() }
            onNodeWithTag(HEX_FIELD).performTextReplacement("#6B7A5E")
            onNodeWithText("Save").performClick()
            waitForIdle()

            assertEquals(listOf(PaintColor("Hallway", Rgb(0x6B7A5E))), saved.colors)
            assertEquals(Rgb(0x6B7A5E), viewModel.state.value.design.wallColor)
            onNodeWithContentDescription("Hallway").assertIsSelected()
        }

    @Test
    fun aLongPressDeletesASavedColorWithoutRepainting() =
        runComposeUiTest {
            val saved = SavedColors(listOf(Hallway, FrontDoor))
            val viewModel = showPickers(saved = saved)

            onNodeWithContentDescription("Front door").performScrollTo().performTouchInput { longClick() }
            onNodeWithText("Delete").performClick()
            waitForIdle()

            assertEquals(listOf(Hallway), saved.colors)
            onNodeWithContentDescription("Front door").assertDoesNotExist()
            assertFalse(viewModel.state.value.canUndo)
        }

    @Test
    fun usedColorsMoveToTheFrontTheNextTimeThePickerOpens() =
        runComposeUiTest {
            val saved = SavedColors(listOf(Hallway))
            var open by mutableStateOf(true)
            var color by mutableStateOf(WallDesign.DefaultWallColor)
            setContent {
                CompositionLocalProvider(LocalSavedColors provides saved) {
                    if (open) ColorPicker("Wall color", color, onPick = { color = it })
                }
            }
            onNodeWithContentDescription("Navy").performScrollTo().performClick()
            onNodeWithContentDescription("Sage").performScrollTo().performClick()
            waitForIdle()

            assertEquals(listOf("Hallway", "Warm white"), swatches().take(2))

            open = false
            waitForIdle()
            open = true
            waitForIdle()

            assertEquals(listOf("Sage", "Navy", "Hallway", "Warm white"), swatches().take(4))
        }

    @Test
    fun aLongNameLeavesTheSwatchesEvenlySpaced() =
        runComposeUiTest {
            val long = PaintColor("Upstairs hallway and guest room", Rgb(0x8A9A7B))
            showPickers(saved = SavedColors(listOf(long, FrontDoor)))

            val lefts =
                listOf(long.name, FrontDoor.name, "Warm white").map {
                    onNodeWithContentDescription(it).fetchSemanticsNode().positionInRoot.x
                }

            assertEquals(lefts[1] - lefts[0], lefts[2] - lefts[1])
        }

    private fun Ui.swatches(): List<String> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
            .fetchSemanticsNodes()
            .sortedBy { it.positionInRoot.x }
            .map { it.config[SemanticsProperties.ContentDescription].single() }
            .minus("Custom color")

    private fun Ui.showPickers(
        design: WallDesign = SampleDesigns.emptyWall,
        saved: SavedColorStore = SavedColors(),
    ): WallEditorViewModel {
        val viewModel = WallEditorViewModel(design)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalSavedColors provides saved) {
                WallColorPicker(state, viewModel::onAction)
            }
        }
        waitForIdle()
        return viewModel
    }

    private companion object {
        val Hallway = PaintColor("Hallway", Rgb(0x8A9A7B))
        val FrontDoor = PaintColor("Front door", Rgb(0x7A2E2E))
    }
}
