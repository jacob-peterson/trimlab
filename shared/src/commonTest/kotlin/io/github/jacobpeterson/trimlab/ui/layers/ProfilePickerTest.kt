package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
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

            onNodeWithText("Beveled").performScrollTo().performClick()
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

            onNodeWithText("Colonial").assertIsSelected().performScrollTo().performClick()
            waitForIdle()

            assertEquals(Profile.COLONIAL, viewModel.profileOf(SampleDesigns.chairRail))
            assertFalse(viewModel.state.value.canUndo)
        }

    @Test
    fun crownTakesEveryProfileAndUndoesBack() =
        runComposeUiTest {
            val viewModel = showSettings(crown, crownWall)

            Profile.entries.forEach { profile ->
                onNodeWithText(profile.displayName).performScrollTo().performClick()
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
    fun theChosenProfileIsScrolledIntoViewWhenThePickerOpens() =
        runComposeUiTest {
            val coved = Baseboard.forWall(SampleDesigns.chairRailWall.wall, Profile.COVE)
            setContent {
                ProfilePicker(
                    TrimLayer(LayerId("coved"), coved, TrimLayer.DefaultColor),
                    onAction = {},
                    Modifier.width(300.dp),
                )
            }
            waitForIdle()

            onNodeWithText("Cove").assertIsSelected().assertIsDisplayed()
            onNodeWithText("Colonial").assertIsNotDisplayed()
        }

    @Test
    fun panelsHaveNoProfilePicker() =
        runComposeUiTest {
            showSettings(SampleDesigns.pictureFrames, SampleDesigns.pictureFrameWall)

            onNodeWithText("Profile").assertDoesNotExist()
            onNodeWithTag(profileSampleTag(Profile.FLAT), useUnmergedTree = true).assertDoesNotExist()
        }

    @Test
    fun everyKindOfMoldingHasItsOwnIconForEachProfile() {
        val wall = SampleDesigns.chairRailWall.wall
        val moldings =
            listOf(
                Baseboard.forWall(wall),
                ChairRail.forWall(wall, Length.inches(3)),
                Crown.forWall(wall),
                Casing.forWall(wall),
            )
        val icons = moldings.flatMap { molding -> Profile.entries.map { molding.iconFor(it) } }

        assertEquals(moldings.size * Profile.entries.size, icons.toSet().size)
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
}
