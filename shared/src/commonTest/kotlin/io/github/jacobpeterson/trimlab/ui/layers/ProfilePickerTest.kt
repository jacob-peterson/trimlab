package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class ProfilePickerTest : ComposeUiTest() {
    private val crown = LayerId("crown")
    private val crownWall =
        SampleDesigns.chairRailWall.let {
            it.copy(layers = it.layers + TrimLayer(crown, Crown.forWall(it.wall), TrimLayer.DefaultColor))
        }

    @Test
    fun pickingBeveledReshadesTheBaseboard() =
        runComposeUiTest {
            val viewModel = showSettings(SampleDesigns.baseboard)
            val before = viewModel.state.value.scene
            onNodeWithText("Colonial").assertIsSelected()

            onNodeWithText("Beveled").performClick()
            waitForIdle()

            assertEquals(Profile.BEVELED, viewModel.profileOf(SampleDesigns.baseboard))
            assertNotEquals(before.elements, viewModel.state.value.scene.elements)
            assertTrue(viewModel.state.value.canUndo)
            onNodeWithText("Beveled").assertIsSelected()
            onNodeWithText("Colonial").assertIsNotSelected()
        }

    @Test
    fun pickingTheCurrentProfileChangesNothing() =
        runComposeUiTest {
            val viewModel = showSettings(SampleDesigns.chairRail)

            onNodeWithText("Colonial").assertIsSelected().performClick()
            waitForIdle()

            assertEquals(Profile.COLONIAL, viewModel.profileOf(SampleDesigns.chairRail))
            assertFalse(viewModel.state.value.canUndo)
        }

    @Test
    fun crownTakesEveryProfileAndUndoesBack() =
        runComposeUiTest {
            val viewModel = showSettings(crown, crownWall)

            Profile.entries.forEach { profile ->
                onNodeWithText(profile.displayName).performClick()
                waitForIdle()
                assertEquals(profile, viewModel.profileOf(crown))
            }
            repeat(Profile.entries.size) { viewModel.onAction(EditorAction.Undo) }
            waitForIdle()

            onNodeWithText("Colonial").assertIsSelected()
            assertFalse(viewModel.state.value.canUndo)
        }

    @Test
    fun everyProfileShowsADrawnSample() =
        runComposeUiTest {
            showSettings(SampleDesigns.baseboard)

            Profile.entries.forEach { onNodeWithTag(profileSampleTag(it), useUnmergedTree = true).assertExists() }
        }

    @Test
    fun panelsHaveNoProfilePicker() =
        runComposeUiTest {
            showSettings(SampleDesigns.pictureFrames, SampleDesigns.pictureFrameWall)

            onNodeWithText("Profile").assertDoesNotExist()
            onNodeWithTag(profileSampleTag(Profile.FLAT), useUnmergedTree = true).assertDoesNotExist()
        }

    @Test
    fun aSideProfileRunsFromTheTopOfTheBackDownTheFaceToTheBottomOfTheBack() {
        Profile.entries.forEach { profile ->
            val outline = profile.crossSection.sideOutline(WIDTH, HEIGHT)
            val back = outline.maxOf { it.x }

            assertEquals(Offset(back, 0f), outline.first())
            assertEquals(Offset(back, HEIGHT), outline.last())
            assertEquals(outline.map { it.y }.sorted(), outline.map { it.y })
        }
    }

    @Test
    fun everySideProfileIsCentredAcrossItsButton() {
        Profile.entries.forEach { profile ->
            val outline = profile.crossSection.sideOutline(WIDTH, HEIGHT)

            assertEquals(WIDTH - outline.maxOf { it.x }, outline.minOf { it.x }, 0.001f, "$profile")
        }
    }

    @Test
    fun theDeepestProfileFillsTheWidthAndTheOthersStandNarrower() {
        val widths =
            Profile.entries.associateWith { profile ->
                profile.crossSection.sideOutline(WIDTH, HEIGHT).let { outline ->
                    outline.maxOf { it.x } -
                        outline.minOf { it.x }
                }
            }

        assertEquals(WIDTH, widths.getValue(Profile.ROUNDED), 0.001f)
        assertTrue(widths.getValue(Profile.FLAT) < widths.getValue(Profile.COLONIAL))
        assertTrue(widths.getValue(Profile.COLONIAL) < WIDTH)
    }

    @Test
    fun aColonialProfileHasFlatFilletsWhereARoundedOneCurvesThroughout() {
        fun Profile.fillets() =
            crossSection
                .sideOutline(WIDTH, HEIGHT)
                .drop(1)
                .dropLast(1)
                .zipWithNext()
                .count { (a, b) -> a.x == b.x }

        assertTrue(Profile.COLONIAL.fillets() >= 2)
        assertEquals(0, Profile.ROUNDED.fillets())
    }

    private fun Ui.showSettings(
        selection: LayerId,
        design: WallDesign = SampleDesigns.chairRailWall,
    ): WallEditorViewModel {
        val viewModel = WallEditorViewModel(design)
        viewModel.onAction(EditorAction.Select(selection))
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            ProfilePicker(state.design.layer(selection)!!, viewModel::onAction)
        }
        waitForIdle()
        return viewModel
    }

    private fun WallEditorViewModel.profileOf(layer: LayerId): Profile? =
        state.value.design
            .layer(layer)
            ?.spec
            ?.profile

    private companion object {
        const val WIDTH = 28f
        const val HEIGHT = 48f
    }
}
